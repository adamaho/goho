import { NodeFileSystem, NodePath, NodeRuntime } from "@effect/platform-node";
import { Effect, Layer, Path } from "effect";

import { checkAndroid, generateAndroid } from "#src/generate.ts";
import { manifest } from "#src/manifest.ts";

const program = Effect.gen(function* () {
  const path = yield* Path.Path;
  const directories = {
    svg: yield* path.fromFileUrl(new URL("../svg", import.meta.url)),
    androidDrawable: yield* path.fromFileUrl(
      new URL("../../../programs/goho-android/app/src/main/res/drawable", import.meta.url),
    ),
  };
  if (process.argv[2] === "--check") yield* checkAndroid(manifest, directories);
  else yield* generateAndroid(manifest, directories);
});

program.pipe(
  Effect.provide(Layer.merge(NodeFileSystem.layer, NodePath.layer)),
  NodeRuntime.runMain,
);
