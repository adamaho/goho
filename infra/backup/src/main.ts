import { NodeRuntime, NodeServices } from "@effect/platform-node";
import { Config, Duration, Effect, FileSystem, Path, Stream } from "effect";
import { ChildProcess, ChildProcessSpawner } from "effect/process";

import { BackupError, runCommandToFile } from "./command.ts";
import {
  applyRetentionAndPrune,
  checkRepository,
  createSnapshot,
  recoverInterruptedRun,
} from "./restic.ts";

const DEFAULT_UPLOADS_DIR = "/var/lib/goho/receipt-uploads";
const DEFAULT_POSTGRES_COMPOSE_DIR = "/opt/goho/postgres";
const DEFAULT_WORK_DIR = "/var/cache/goho-backup";
const REPOSITORY_PATTERN = /^rclone:[A-Za-z0-9_][A-Za-z0-9_.+@-]*:Goho Backups$/;

const readConfig = Effect.gen(function* () {
  const path = yield* Path.Path;
  const repositoryError = new BackupError({
    message: "RESTIC_REPOSITORY must be exactly rclone:<remote>:Goho Backups.",
  });
  const repository = yield* Config.String("RESTIC_REPOSITORY").pipe(
    Effect.mapError(() => repositoryError),
  );

  // A named remote cannot carry inline options or credentials (no `,`, `=`, `:` or `/`),
  // so the value is safe to pass in restic arguments and error messages. Never echo a
  // rejected value: it may hold a credential.
  if (!REPOSITORY_PATTERN.test(repository)) {
    return yield* repositoryError;
  }

  const uploadsRaw = yield* Config.String("GOHO_UPLOADS_HOST_DIRECTORY").pipe(
    Config.withDefault(DEFAULT_UPLOADS_DIR),
    Effect.orDie,
  );
  const postgresDirRaw = yield* Config.String("GOHO_POSTGRES_COMPOSE_DIR").pipe(
    Config.withDefault(DEFAULT_POSTGRES_COMPOSE_DIR),
    Effect.orDie,
  );
  const workDirRaw = yield* Config.String("GOHO_BACKUP_WORK_DIR").pipe(
    Config.withDefault(DEFAULT_WORK_DIR),
    Effect.orDie,
  );

  for (const [name, value] of [
    ["GOHO_UPLOADS_HOST_DIRECTORY", uploadsRaw],
    ["GOHO_POSTGRES_COMPOSE_DIR", postgresDirRaw],
    ["GOHO_BACKUP_WORK_DIR", workDirRaw],
  ] as const) {
    if (!path.isAbsolute(value)) {
      return yield* new BackupError({ message: `${name} must be an absolute path: "${value}".` });
    }
  }

  return {
    repository,
    uploadsDir: path.resolve(uploadsRaw),
    postgresComposeDir: path.resolve(postgresDirRaw),
    workDir: path.resolve(workDirRaw),
  };
});

const acquireExclusiveLock = (lockFile: string) =>
  Effect.acquireRelease(
    Effect.gen(function* () {
      const spawner = yield* ChildProcessSpawner.ChildProcessSpawner;

      // Child holds the kernel flock until stdin closes (or the process dies).
      const handle = yield* spawner
        .spawn(
          ChildProcess.make(
            "flock",
            ["--exclusive", "--nonblock", lockFile, "sh", "-c", "printf ready; exec cat"],
            {
              extendEnv: true,
              stdin: "pipe",
              stdout: "pipe",
              stderr: "pipe",
              killSignal: "SIGTERM",
              forceKillAfter: Duration.seconds(5),
            },
          ),
        )
        .pipe(
          Effect.mapError(
            (cause) =>
              new BackupError({
                message: `Failed to spawn flock for ${lockFile}.`,
                cause,
              }),
          ),
        );

      const firstChunk = yield* Stream.runHead(Stream.decodeText(handle.stdout)).pipe(
        Effect.mapError(
          (cause) =>
            new BackupError({
              message: `Failed waiting for lock ${lockFile}.`,
              cause,
            }),
        ),
      );

      if (firstChunk._tag === "None" || !firstChunk.value.includes("ready")) {
        const [stderr, exitCode] = yield* Effect.all(
          [Stream.mkString(Stream.decodeText(handle.stderr)), handle.exitCode],
          { concurrency: "unbounded" },
        ).pipe(
          Effect.mapError(
            (cause) =>
              new BackupError({
                message: `Failed reading flock status for ${lockFile}.`,
                cause,
              }),
          ),
        );
        return yield* new BackupError({
          message:
            Number(exitCode) === 1 && stderr.trim().length === 0
              ? `Another Goho backup is already running (${lockFile}).`
              : `Could not acquire backup lock ${lockFile} (exit ${exitCode}): ${stderr.trim()}`,
        });
      }

      return handle;
    }),
    (handle) => handle.kill({ killSignal: "SIGTERM" }).pipe(Effect.ignore),
  );

const withPrivateDumpFile = (dumpPath: string) =>
  Effect.acquireRelease(
    Effect.gen(function* () {
      const fileSystem = yield* FileSystem.FileSystem;
      yield* fileSystem.remove(dumpPath, { force: true }).pipe(
        Effect.mapError(
          (cause) =>
            new BackupError({
              message: `Failed to clear stale dump file ${dumpPath}.`,
              cause,
            }),
        ),
      );
      return dumpPath;
    }),
    (filePath) =>
      Effect.gen(function* () {
        const fileSystem = yield* FileSystem.FileSystem;
        yield* fileSystem.remove(filePath, { force: true }).pipe(Effect.ignore);
      }),
  );

const program = Effect.scoped(
  Effect.gen(function* () {
    const fileSystem = yield* FileSystem.FileSystem;
    const path = yield* Path.Path;
    const config = yield* readConfig;

    yield* fileSystem.makeDirectory(config.workDir, { recursive: true, mode: 0o700 }).pipe(
      Effect.andThen(fileSystem.chmod(config.workDir, 0o700)),
      Effect.mapError(
        (cause) =>
          new BackupError({
            message: `Failed to prepare private work directory ${config.workDir}.`,
            cause,
          }),
      ),
    );

    const uploadsStat = yield* fileSystem.stat(config.uploadsDir).pipe(
      Effect.mapError(
        (cause) =>
          new BackupError({
            message: `Uploads directory does not exist or is unreadable: ${config.uploadsDir}.`,
            cause,
          }),
      ),
    );
    if (uploadsStat.type !== "Directory") {
      return yield* new BackupError({
        message: `GOHO_UPLOADS_HOST_DIRECTORY is not a directory: ${config.uploadsDir}.`,
      });
    }

    yield* acquireExclusiveLock(path.join(config.workDir, "backup.lock"));

    // Present from before the first restic call until the run succeeds, so any
    // failure or interruption (even SIGKILL or a reboot) triggers recovery next run.
    const unfinishedMarker = path.join(config.workDir, "backup.unfinished");
    const previousRunUnfinished = yield* fileSystem.exists(unfinishedMarker).pipe(
      Effect.tap(() => fileSystem.writeFileString(unfinishedMarker, "", { mode: 0o600 })),
      Effect.mapError(
        (cause) =>
          new BackupError({ message: `Failed to mark run start at ${unfinishedMarker}.`, cause }),
      ),
    );

    yield* checkRepository(config.repository);

    if (previousRunUnfinished) {
      const abandoned = yield* recoverInterruptedRun(config.repository);
      yield* Effect.logInfo(
        `Recovered unfinished previous run: forgot ${abandoned} candidate snapshot(s) and pruned.`,
      );
    }

    const dumpPath = yield* withPrivateDumpFile(path.join(config.workDir, "goho.dump"));

    yield* runCommandToFile(
      "docker",
      [
        "compose",
        "--project-directory",
        config.postgresComposeDir,
        "-f",
        path.join(config.postgresComposeDir, "compose.yml"),
        "exec",
        "-T",
        "postgres",
        "pg_dump",
        "--format=custom",
        "--no-owner",
        "--no-privileges",
        "--username=goho",
        "--dbname=goho",
      ],
      dumpPath,
    );

    const dumpStat = yield* fileSystem.stat(dumpPath).pipe(
      Effect.mapError(
        (cause) =>
          new BackupError({
            message: `Database dump file missing after pg_dump: ${dumpPath}.`,
            cause,
          }),
      ),
    );
    if (dumpStat.size <= 0n) {
      return yield* new BackupError({
        message: `pg_dump produced an empty file at ${dumpPath}.`,
      });
    }

    const snapshotId = yield* createSnapshot(config.repository, [dumpPath, config.uploadsDir]);

    const forgottenCount = yield* applyRetentionAndPrune(config.repository, snapshotId);

    yield* fileSystem.remove(unfinishedMarker).pipe(
      Effect.mapError(
        (cause) =>
          new BackupError({
            message: `Snapshot ${snapshotId} completed but ${unfinishedMarker} could not be removed.`,
            cause,
          }),
      ),
    );

    yield* Effect.logInfo(
      `Goho backup complete: snapshot=${snapshotId} forgotten=${forgottenCount} dump=${dumpPath} uploads=${config.uploadsDir}`,
    );
  }),
).pipe(Effect.provide(NodeServices.layer));

NodeRuntime.runMain(program);
