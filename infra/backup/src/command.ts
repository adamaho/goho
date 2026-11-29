import { Duration, Effect, FileSystem, Schema, Stream } from "effect";
import { ChildProcess, ChildProcessSpawner } from "effect/process";

const FORCE_KILL_AFTER = Duration.seconds(5);

/**
 * Failure raised by the backup job or one of its external commands.
 *
 * @category errors
 * @since 0.1.0
 */
export class BackupError extends Schema.TaggedError<BackupError>()("GohoBackup.BackupError", {
  message: Schema.String,
  cause: Schema.optional(Schema.Defect()),
}) {}

interface CommandOutput {
  readonly exitCode: number;
  readonly stdout: string;
  readonly stderr: string;
}

const formatFailure = (command: string, args: ReadonlyArray<string>, detail: string) =>
  `${command} ${args.join(" ")} failed: ${detail}`;

/**
 * Run a child command, collecting stdout/stderr. Fails with `BackupError` on
 * non-zero exit unless `allowNonZero` is true.
 *
 * @category commands
 * @since 0.1.0
 */
export const runCommand = Effect.fn("@goho/Backup.runCommand")(function* (
  command: string,
  args: ReadonlyArray<string>,
  options?: { readonly allowNonZero?: boolean },
) {
  const spawner = yield* ChildProcessSpawner.ChildProcessSpawner;

  const output = yield* Effect.scoped(
    Effect.gen(function* () {
      const handle = yield* spawner.spawn(
        ChildProcess.make(command, args, {
          extendEnv: true,
          stdin: "ignore",
          stdout: "pipe",
          stderr: "pipe",
          killSignal: "SIGTERM",
          forceKillAfter: FORCE_KILL_AFTER,
        }),
      );

      const [stdout, stderr, exitCode] = yield* Effect.all(
        [
          Stream.mkString(Stream.decodeText(handle.stdout)),
          Stream.mkString(Stream.decodeText(handle.stderr)),
          handle.exitCode,
        ],
        { concurrency: "unbounded" },
      );

      return { exitCode: Number(exitCode), stdout, stderr } satisfies CommandOutput;
    }),
  ).pipe(
    Effect.mapError(
      (cause) =>
        new BackupError({
          message: formatFailure(command, args, "spawn or execution error"),
          cause,
        }),
    ),
  );

  if (options?.allowNonZero !== true && output.exitCode !== 0) {
    return yield* new BackupError({
      message: formatFailure(
        command,
        args,
        `exit ${output.exitCode}${output.stderr.trim().length > 0 ? `: ${output.stderr.trim()}` : ""}`,
      ),
    });
  }

  return output;
});

/**
 * Run a child command and stream its stdout directly into a private `0600` file.
 * Fails with `BackupError` on spawn error or non-zero exit.
 *
 * @category commands
 * @since 0.1.0
 */
export const runCommandToFile = Effect.fn("@goho/Backup.runCommandToFile")(function* (
  command: string,
  args: ReadonlyArray<string>,
  outputFilePath: string,
) {
  const spawner = yield* ChildProcessSpawner.ChildProcessSpawner;
  const fileSystem = yield* FileSystem.FileSystem;

  const result = yield* Effect.scoped(
    Effect.gen(function* () {
      const handle = yield* spawner.spawn(
        ChildProcess.make(command, args, {
          extendEnv: true,
          stdin: "ignore",
          stdout: "pipe",
          stderr: "pipe",
          killSignal: "SIGTERM",
          forceKillAfter: FORCE_KILL_AFTER,
        }),
      );

      const [, stderr, exitCode] = yield* Effect.all(
        [
          Stream.run(handle.stdout, fileSystem.sink(outputFilePath, { mode: 0o600 })),
          Stream.mkString(Stream.decodeText(handle.stderr)),
          handle.exitCode,
        ],
        { concurrency: "unbounded" },
      );

      return { exitCode: Number(exitCode), stderr };
    }),
  ).pipe(
    Effect.mapError(
      (cause) =>
        new BackupError({
          message: formatFailure(command, args, "spawn or output stream error"),
          cause,
        }),
    ),
  );

  if (result.exitCode !== 0) {
    return yield* new BackupError({
      message: formatFailure(
        command,
        args,
        `exit ${result.exitCode}${result.stderr.trim().length > 0 ? `: ${result.stderr.trim()}` : ""}`,
      ),
    });
  }
});
