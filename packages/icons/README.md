# @goho/icons

Goho's icons and the generator that turns them into each app's icon resources. Android is the only
target today: every `ic_*` drawable in `programs/goho-android/app/src/main/res/drawable` except the
launcher ones comes from here.

## Licence

The icons are [Central Icons](https://iconists.co) by iconists, used under the
[Iconists licence](https://iconists.co/license). It allows embedding the icons an app uses in its
public source code, but not publishing the library or offering the icons separately. So `svg/`
holds only icons the app uses, and `icons:check` fails on any SVG the manifest does not list. Never
commit the downloaded archives or other icons from them.

## Style

`svg/outlined/` is the **round outlined, radius 2, stroke 1.5** style, on a 24 × 24 grid. A filled
style may be added per icon later as `svg/filled/` with a `filled` manifest style; mixing styles
caps each at 500 icons under the licence.

## Adding an icon

1. Find the icon in the licensed Central Icons download and copy its SVG unchanged into
   `svg/<style>/`, keeping Central's file name, such as `svg/outlined/IconTrashCan.svg`.
2. Add an entry to `manifest` in `src/manifest.ts`, named by the icon's role in the app in
   snake_case (`external_link`, not `square_arrow`). Set `autoMirrored` for directional icons that
   flip in right-to-left layouts.
3. Run `pnpm --filter @goho/icons icons:generate` and use the new drawable, such as
   `R.drawable.ic_external_link`.

Removing an entry and regenerating deletes its drawable; delete its SVG too.

## Generating and checking

- `icons:generate` converts each manifest SVG and writes `ic_<name>.xml` with a generated header.
  It removes generated drawables the manifest no longer lists and fails on hand-made `ic_*`
  drawables instead of deleting them.
- `icons:check` renders in memory and fails if a drawable differs, is missing or is not in the
  manifest, or an SVG is unused. It runs in `pnpm check` and CI.

The generator reads SVG into a target-neutral model (`src/model.ts`) and writes it per target
(`src/android.ts`). It supports the subset Central uses: paths, circles, ellipses and rects, black
fills and strokes, and full-icon clip paths. Anything else, such as transforms, gradients, masks,
opacity or another colour, fails with the file name rather than being dropped. Drawables are black
so Compose's tint colours them.
