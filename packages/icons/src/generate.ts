import { Effect, FileSystem, Path, Schema } from "effect";

import {
  androidDrawableFile,
  generatedMarker,
  isAndroidIconFile,
  writeAndroidVector,
} from "#src/android.ts";
import { Manifest } from "#src/manifest.ts";
import { parseSvg } from "#src/svg.ts";

/**
 * Generated outputs disagree with the manifest and its SVGs.
 *
 * @category errors
 * @since 0.1.0
 */
export class IconsOutOfDateError extends Schema.TaggedError<IconsOutOfDateError>()(
  "GohoIcons.IconsOutOfDateError",
  { problems: Schema.Array(Schema.String) },
) {
  override get message() {
    return [
      "Icons are out of date. Run pnpm --filter @goho/icons icons:generate.",
      ...this.problems.map((problem) => `- ${problem}`),
    ].join("\n");
  }
}

/**
 * Where icon sources are read and outputs written.
 *
 * @category models
 * @since 0.1.0
 */
export interface IconDirectories {
  /** Holds `<style>/<Central name>.svg`. */
  readonly svg: string;
  /** The Android app's `res/drawable`. */
  readonly androidDrawable: string;
}

/**
 * Renders every manifest icon for Android, keyed by drawable file name, with the SVGs it used.
 *
 * @category android
 * @since 0.1.0
 */
export const renderAndroid = Effect.fn("@goho/Icons.renderAndroid")(function* (
  manifest: typeof Manifest.Encoded,
  directories: IconDirectories,
) {
  const fileSystem = yield* FileSystem.FileSystem;
  const path = yield* Path.Path;
  // A record drops keys its key schema rejects; fail on them instead so no icon goes missing.
  const decoded = yield* Schema.decodeEffect(Manifest)(manifest, { onExcessProperty: "error" });
  const entries = Object.entries(decoded).sort(([a], [b]) => a.localeCompare(b));
  const outputs = new Map<string, string>();
  for (const [name, entry] of entries) {
    const source = `${entry.style}/${entry.central}.svg`;
    const svg = yield* fileSystem.readFileString(path.join(directories.svg, source));
    const icon = yield* parseSvg({
      name,
      source,
      autoMirrored: entry.autoMirrored ?? false,
      svg,
    });
    outputs.set(androidDrawableFile(name), writeAndroidVector(icon));
  }
  const used = new Set(entries.map(([, entry]) => `${entry.style}/${entry.central}.svg`));
  return { outputs, used };
});

const androidIconFiles = Effect.fnUntraced(function* (directory: string) {
  const fileSystem = yield* FileSystem.FileSystem;
  const path = yield* Path.Path;
  const files = (yield* fileSystem.readDirectory(directory)).filter(isAndroidIconFile).sort();
  return yield* Effect.forEach(files, (file) =>
    fileSystem
      .readFileString(path.join(directory, file))
      .pipe(Effect.map((contents) => ({ file, contents }))),
  );
});

/** Only icons the app uses may be committed, per the Central Icons licence. */
const unusedSvgs = Effect.fnUntraced(function* (directory: string, used: ReadonlySet<string>) {
  const fileSystem = yield* FileSystem.FileSystem;
  const files = yield* fileSystem.readDirectory(directory, { recursive: true });
  return files
    .map((file) => file.replaceAll("\\", "/"))
    .filter((file) => file.endsWith(".svg") && !used.has(file))
    .sort();
});

/**
 * Fails with every difference between the checked-in Android icons and a fresh render: changed,
 * missing or extra `ic_*` drawables, and SVGs no manifest entry uses.
 *
 * @category android
 * @since 0.1.0
 */
export const checkAndroid = Effect.fn("@goho/Icons.checkAndroid")(function* (
  manifest: typeof Manifest.Encoded,
  directories: IconDirectories,
) {
  const { outputs, used } = yield* renderAndroid(manifest, directories);
  const existing = new Map(
    (yield* androidIconFiles(directories.androidDrawable)).map(({ file, contents }) => [
      file,
      contents,
    ]),
  );
  const problems = [
    ...[...outputs].flatMap(([file, contents]) => {
      const current = existing.get(file);
      if (current === undefined) return [`${file} is missing`];
      return current === contents ? [] : [`${file} differs from its SVG`];
    }),
    ...[...existing.keys()]
      .filter((file) => !outputs.has(file))
      .map((file) => `${file} is not in the manifest`),
    ...(yield* unusedSvgs(directories.svg, used)).map(
      (file) => `svg/${file} is not in the manifest`,
    ),
  ];
  if (problems.length > 0) return yield* new IconsOutOfDateError({ problems });
});

/**
 * Writes every manifest icon and removes generated drawables the manifest no longer lists.
 * Hand-made `ic_*` drawables fail instead of being deleted: add them to the manifest or remove them.
 *
 * @category android
 * @since 0.1.0
 */
export const generateAndroid = Effect.fn("@goho/Icons.generateAndroid")(function* (
  manifest: typeof Manifest.Encoded,
  directories: IconDirectories,
) {
  const fileSystem = yield* FileSystem.FileSystem;
  const path = yield* Path.Path;
  const { outputs, used } = yield* renderAndroid(manifest, directories);
  const existing = yield* androidIconFiles(directories.androidDrawable);
  const unowned = existing.filter(
    ({ file, contents }) => !outputs.has(file) && !contents.includes(generatedMarker),
  );
  const unused = yield* unusedSvgs(directories.svg, used);
  if (unowned.length > 0 || unused.length > 0)
    return yield* new IconsOutOfDateError({
      problems: [
        ...unowned.map(({ file }) => `${file} is hand-made; add it to the manifest or remove it`),
        ...unused.map((file) => `svg/${file} is not in the manifest; remove it`),
      ],
    });
  for (const { file } of existing)
    if (!outputs.has(file)) yield* fileSystem.remove(path.join(directories.androidDrawable, file));
  for (const [file, contents] of outputs)
    yield* fileSystem.writeFileString(path.join(directories.androidDrawable, file), contents);
});
