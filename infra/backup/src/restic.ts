import { Clock, Effect, Schema } from "effect";

import { BackupError, runCommand } from "./command.ts";

const COMPLETED_TAG = "goho-backup";
const CANDIDATE_TAG = "goho-backup-candidate";
const RETENTION_DAYS = 7;

const BackupSummaryLine = Schema.Struct({
  message_type: Schema.Literal("summary"),
  snapshot_id: Schema.NonEmptyString,
});

const TagChangedLine = Schema.Struct({
  message_type: Schema.Literal("changed"),
  new_snapshot_id: Schema.NonEmptyString,
});

const SnapshotEntry = Schema.Struct({
  id: Schema.NonEmptyString,
  time: Schema.NonEmptyString,
  tags: Schema.optional(Schema.Array(Schema.String)),
});

const SnapshotList = Schema.Array(SnapshotEntry);

const decodeJson = <S extends Schema.Codec<unknown, unknown, never, never>>(
  schema: S,
  raw: string,
  label: string,
) =>
  Schema.decodeEffect(Schema.fromJsonString(schema))(raw).pipe(
    Effect.mapError(
      (cause) =>
        new BackupError({
          message: `Failed to decode restic ${label} JSON output.`,
          cause,
        }),
    ),
  );

// Repository is validated as rclone:<remote>:Goho Backups; deletions must skip Drive trash.
const resticArgs = (repository: string, args: ReadonlyArray<string>): ReadonlyArray<string> => [
  "-r",
  repository,
  "-o",
  "rclone.args=serve restic --stdio --drive-use-trash=false",
  ...args,
];

const formatLocalDate = (date: Date): string =>
  `${String(date.getFullYear()).padStart(4, "0")}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;

const localWindowDates = (now: Date): ReadonlySet<string> => {
  const allowed = new Set<string>();
  for (let offset = 0; offset < RETENTION_DAYS; offset += 1) {
    // Local noon avoids DST midnight boundary shifts.
    allowed.add(
      formatLocalDate(new Date(now.getFullYear(), now.getMonth(), now.getDate() - offset, 12)),
    );
  }
  return allowed;
};

const parseTaggedJsonLine = <S extends Schema.Codec<unknown, unknown, never, never>>(
  stdout: string,
  marker: string,
  schema: S,
  label: string,
) =>
  Effect.gen(function* () {
    const lines = stdout
      .split(/\r?\n/)
      .map((line) => line.trim())
      .filter((line) => line.length > 0);

    for (let index = lines.length - 1; index >= 0; index -= 1) {
      const line = lines[index];
      if (line === undefined || !line.includes(marker)) {
        continue;
      }

      return yield* decodeJson(schema, line, label);
    }

    return yield* new BackupError({
      message: `Restic ${label} exited 0 but did not emit expected JSON line (${marker}).`,
    });
  });

/**
 * Verify repository connectivity, credentials, and initialization before running `pg_dump`.
 * Read-only and lock-free, so a stale exclusive lock from a killed run cannot block
 * the recovery that removes it.
 *
 * @category restic
 * @since 0.1.0
 */
export const checkRepository = (repository: string) =>
  runCommand("restic", resticArgs(repository, ["--no-lock", "cat", "config"])).pipe(Effect.asVoid);

const listSnapshots = Effect.fnUntraced(function* (repository: string) {
  const listed = yield* runCommand("restic", resticArgs(repository, ["snapshots", "--json"]));
  const raw = listed.stdout.trim();
  return raw.length === 0 || raw === "null"
    ? []
    : yield* decodeJson(SnapshotList, raw, "snapshots");
});

const isAbandonedCandidate = (tags: ReadonlyArray<string>) =>
  tags.includes(CANDIDATE_TAG) && !tags.includes(COMPLETED_TAG);

const forgetAndPrune = Effect.fnUntraced(function* (
  repository: string,
  forgetIds: ReadonlyArray<string>,
) {
  if (forgetIds.length > 0) {
    yield* runCommand("restic", resticArgs(repository, ["forget", ...forgetIds]));
  }
  yield* runCommand("restic", resticArgs(repository, ["prune", "--max-unused", "0"]));
});

/**
 * Recover from a previous run that did not finish (failure, partial, timeout,
 * kill or reboot). Removes stale locks only (restic keeps live ones), forgets
 * candidate-only snapshots, and prunes data they or an interrupted upload left
 * behind. Completed and untagged snapshots are never touched.
 *
 * @category restic
 * @since 0.1.0
 */
export const recoverInterruptedRun = Effect.fn("@goho/Backup.recoverInterruptedRun")(function* (
  repository: string,
) {
  yield* runCommand("restic", resticArgs(repository, ["unlock"]));
  const snapshots = yield* listSnapshots(repository);
  const candidateIds = snapshots
    .filter((snapshot) => isAbandonedCandidate(snapshot.tags ?? []))
    .map((snapshot) => snapshot.id);
  yield* forgetAndPrune(repository, candidateIds);
  return candidateIds.length;
});

/**
 * Back up the given host paths as a candidate snapshot, then promote to the
 * completed tag only after `restic backup` exits 0. Partial snapshots (exit 3)
 * and errors remain unpromoted so retention/prune never run.
 *
 * @category restic
 * @since 0.1.0
 */
export const createSnapshot = Effect.fn("@goho/Backup.createSnapshot")(function* (
  repository: string,
  paths: ReadonlyArray<string>,
) {
  const result = yield* runCommand(
    "restic",
    resticArgs(repository, ["backup", "--json", "--tag", CANDIDATE_TAG, ...paths]),
    { allowNonZero: true },
  );

  if (result.exitCode === 3) {
    return yield* new BackupError({
      message: `Restic reported a partial/incomplete snapshot (exit 3); candidate left unpromoted and retention skipped.${result.stderr.trim().length > 0 ? ` ${result.stderr.trim()}` : ""}`,
    });
  }

  if (result.exitCode !== 0) {
    return yield* new BackupError({
      message: `Restic backup failed (exit ${result.exitCode})${result.stderr.trim().length > 0 ? `: ${result.stderr.trim()}` : ""}`,
    });
  }

  const summary = yield* parseTaggedJsonLine(
    result.stdout,
    '"summary"',
    BackupSummaryLine,
    "backup summary",
  );

  const promoted = yield* runCommand(
    "restic",
    resticArgs(repository, [
      "tag",
      "--json",
      "--remove",
      CANDIDATE_TAG,
      "--add",
      COMPLETED_TAG,
      summary.snapshot_id,
    ]),
  );

  const changed = yield* parseTaggedJsonLine(
    promoted.stdout,
    '"changed"',
    TagChangedLine,
    "tag promotion",
  );

  return changed.new_snapshot_id;
});

/**
 * Enforce exact 7 host-local calendar days (at most one newest completed
 * snapshot per local date), remove stale candidate snapshots from prior failed
 * runs, and permanently prune unreferenced data. Must be called only after a
 * new snapshot has been promoted.
 *
 * @category restic
 * @since 0.1.0
 */
export const applyRetentionAndPrune = Effect.fn("@goho/Backup.applyRetentionAndPrune")(function* (
  repository: string,
  protectedSnapshotId: string,
) {
  const snapshots = yield* listSnapshots(repository);

  const now = new Date(yield* Clock.currentTimeMillis);
  const today = formatLocalDate(now);
  const allowedDates = localWindowDates(now);

  const newestByDate = new Map<string, { readonly id: string; readonly timeMs: number }>();
  const forgetIds: Array<string> = [];

  for (const snapshot of snapshots) {
    const tags = snapshot.tags ?? [];

    if (isAbandonedCandidate(tags)) {
      forgetIds.push(snapshot.id);
      continue;
    }

    if (!tags.includes(COMPLETED_TAG)) {
      continue;
    }

    const timeMs = Date.parse(snapshot.time);
    if (Number.isNaN(timeMs)) {
      return yield* new BackupError({
        message: `Refusing to apply retention: snapshot ${snapshot.id} has unparseable timestamp "${snapshot.time}".`,
      });
    }

    const localDate = formatLocalDate(new Date(timeMs));
    if (localDate > today) {
      // Preserve future-dated snapshots non-destructively in case of host clock skew.
      continue;
    }

    if (!allowedDates.has(localDate)) {
      forgetIds.push(snapshot.id);
      continue;
    }

    const current = newestByDate.get(localDate);
    if (current === undefined) {
      newestByDate.set(localDate, { id: snapshot.id, timeMs });
      continue;
    }

    const isNewer =
      timeMs > current.timeMs || (timeMs === current.timeMs && snapshot.id > current.id);
    if (isNewer) {
      forgetIds.push(current.id);
      newestByDate.set(localDate, { id: snapshot.id, timeMs });
    } else {
      forgetIds.push(snapshot.id);
    }
  }

  const safeForgetIds = forgetIds.filter((id) => id !== protectedSnapshotId);

  yield* forgetAndPrune(repository, safeForgetIds);

  return safeForgetIds.length;
});
