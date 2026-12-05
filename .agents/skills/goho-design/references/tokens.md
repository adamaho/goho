# Goho tokens

All values are dp or sp. Button finishes follow the October 14 glossy/frosted update; layout and illustration tokens retain the approved Bram design.

## Color

Goho follows the system light/dark setting. Both palettes use the same token names; screens never branch on theme except where noted. The photo frame and photo viewer stay dark in both themes so receipts always sit on a dark well.

| Token                                        | Dark                          | Light                         | Use                                                                  |
| -------------------------------------------- | ----------------------------- | ----------------------------- | -------------------------------------------------------------------- |
| `background`                                 | `#15141D`                     | `#F5F4FD`                     | Screen background                                                    |
| `surface`                                    | `#1F1E2A`                     | `#FFFFFF`                     | Cards                                                                |
| `surfaceMuted`                               | `#1F1E2A`                     | `#F0EFF7`                     | Thumbnail placeholder                                                |
| `surfaceMutedPressed`                        | `#2B2A38`                     | `#E4E2EE`                     | Pressed sheet menu item                                              |
| `segmentSelected`                            | `#2B2A38`                     | `#FFFFFF`                     | Selected filter segment                                              |
| `surfacePressed`                             | `#252432`                     | `#F5F4FA`                     | Pressed row                                                          |
| `skeletonBase` / `skeletonShimmer`           | `#2B2A38` / `#3A3948`         | `#EAE8F3` / `#F5F4FD`         | Amount skeleton while processing                                     |
| `photoWellCenter` / `photoWellEdge`          | `#2A2724` / `#0C0B0A`         | `#2A2724` / `#0C0B0A`         | Photo frame gradient, viewer background (edge)                       |
| `photoControl`                               | `#1D1B19` 78%                 | same                          | Legacy photo-control fill; current close uses variant 2/Grey         |
| `textPrimary`                                | `#F1EFF8`                     | `#26233A`                     | Titles, merchants, amounts, values                                   |
| `textSecondary`                              | `#BBB8CC`                     | `#5B5870`                     | Detail labels, merchant on details, filter text and counts           |
| `textTertiary`                               | `#9794AB`                     | `#6E6A83`                     | Dates, section labels, "—", currency codes                           |
| `divider`                                    | white 5%                      | `#26233A` 6%                  | Row separators inside cards                                          |
| `outline`                                    | white 6%                      | `#26233A` 8%                  | Thumbnail border                                                     |
| `accent`                                     | `#A6ABF0`                     | `#8B91D6`                     | Processing and refresh indicators                                    |
| `accentRing`                                 | `#353B70`                     | same                          | Lower edge of glossy primary buttons                                 |
| `accentPressed`                              | `#959AE3`                     | `#7D83CB`                     | Reserved lavender pressed colour                                     |
| `onAccent`                                   | `#17183D`                     | `#1B1C45`                     | Foreground paired with the lighter accent in Material theme mappings |
| `buttonPrimary` / `buttonPrimaryPressed`     | `#5059A6` / `#414A8C`         | same                          | Glossy primary button fill                                           |
| `onButtonPrimary`                            | `#FFFFFF`                     | same                          | Primary labels, icons and loading icons                              |
| `buttonSecondary` / `buttonSecondaryPressed` | `#1F1E27` 94% / `#191820` 98% | `#FAF8FD` 96% / `#F0ECF6` 98% | Frosted secondary fill                                               |
| `statusCard` / `statusCardRing`              | white 2.5% / white 7%         | white 60% / `#26233A` 6%      | Legacy status-card fill and ring; unused by current states           |
| `accentContainer` / `onAccentContainer`      | `#2A2C50` / `#B7BBF6`         | `#E9E9FB` / `#444AA0`         | Processing thumbnail; Purple tags use the same pair                  |
| `accentShimmer`                              | `#E4E5FD`                     | `#9CA1E6`                     | Shimmer highlight on "Reading receipt…"                              |
| `attention` / `attentionContainer`           | `#ED9658` / `#3F2717`         | `#A34D16` / `#FFEADC`         | Attention thumbnail and count badge                                  |
| `danger` / `dangerRing`                      | `#C52B2D` / `#A21F22`         | `#BE2323` / `#9A1A1B`         | Destructive button fill and its edge ring                            |
| `dangerPressed`                              | `#B01E22`                     | `#A21A1B`                     | Destructive button fill while pressed                                |
| `onDanger`                                   | `#FFFFFF`                     | `#FFFFFF`                     | Label and icon on the destructive button                             |
| `dangerContainer` / `onDangerContainer`      | `#4D1C1B` / `#F87E79`         | `#FFE8E7` / `#B7191C`         | Delete row and Delete book icon and label, deletion error text       |
| `sheet`                                      | `#1F1E2A`                     | `#FFFFFF`                     | Bottom sheet surface                                                 |
| `grabber`                                    | `#3A3948`                     | `#D9D6E2`                     | Sheet drag handle                                                    |
| `scrim`                                      | black 55%                     | `#26233A` 38%                 | Behind sheets                                                        |

Light mode uses a pale lavender background (`#F5F4FD`, approximately 247° hue) aligned with dark `#15141D`; muted surfaces, pressed rows and skeletons follow the same violet neutral family. White cards and sheets retain their separation. The accent is lavender in both themes; attention stays orange and destructive actions stay red. Bottom sheets use the same violet neutrals as other surfaces in every menu, confirmation, deleting and error state. Photo wells retain their existing values. Do not infer new OKLCH source coordinates from the previous jade palette.

Contrast measured from the opaque sRGB token pairs (dark / light):

- `textTertiary` on `background`: 6.21:1 / 4.75:1.
- `textTertiary` on `surface`: 5.59:1 / 5.18:1.
- `textTertiary` on `surfaceMuted`: 5.59:1 / 4.54:1.
- `onAccent` on `accent`: 7.86:1 / 5.48:1.
- `onAccentContainer` on `accentContainer`: 7.27:1 / 6.41:1.
- `attention` on `attentionContainer`: 6.01:1 / 4.97:1.

Filter text and counts use `textSecondary`. The primary hue follows Bram’s blue-lavender body (approximately 234° HSV), darkened for white text rather than shifted toward red-violet. Primary and Scan use white `onButtonPrimary` in both themes: 6.32:1 on the base, at least 5.52:1 across the entire unpressed gradient, and at least 6.94:1 when pressed. Black reaches only 3.81:1 even at the brightest gradient point, failing the 4.5:1 normal-text requirement. Edge highlights are outside the content inset. Disabled actions retain the existing 40% opacity and are exempt from active-control contrast requirements.

## Display tag colours

`TagColor` owns these opaque light/dark container/content pairs. Categories use all nine through the server `color` key; `TagCount` uses Grey; upload processing uses Purple and failure uses Orange. These are display metadata colours, independent of `ButtonColor`. A labelled tag’s text and mandatory icon share the foreground; `TagCount` uses the same Grey text colour, and `CategoryIcon` uses the category icon colour. No tag is identified by colour alone.

| Colour | Light container | Light content | Dark container | Dark content | Contrast light / dark |
| ------ | --------------- | ------------- | -------------- | ------------ | --------------------- |
| Red    | `#FDE9EA`       | `#98313E`     | `#42252F`      | `#F2A2AE`    | 6.34 / 6.87           |
| Orange | `#FFF0E1`       | `#92501E`     | `#442E21`      | `#F0B17D`    | 5.55 / 6.81           |
| Yellow | `#F8F1CE`       | `#705711`     | `#3D3521`      | `#E9CF76`    | 6.03 / 7.89           |
| Green  | `#E4F2E9`       | `#2F6846`     | `#23382F`      | `#91CFAB`    | 5.70 / 6.98           |
| Blue   | `#E5EFFD`       | `#2E5F98`     | `#24334B`      | `#9EBFF1`    | 5.64 / 6.77           |
| Purple | `#E9E9FB`       | `#444AA0`     | `#2A2C50`      | `#B7BBF6`    | 6.41 / 7.27           |
| Pink   | `#F9E8F2`       | `#8B3964`     | `#42283B`      | `#E7A2C7`    | 6.23 / 6.50           |
| Grey   | `#EDEBF2`       | `#615C73`     | `#31303E`      | `#C3BFD3`    | 5.41 / 7.22           |
| Brown  | `#F1E8E0`       | `#75503A`     | `#3D2F2A`      | `#D8B49C`    | 5.85 / 6.67           |

Ratios use the sRGB relative-luminance formula. Every base pair exceeds 4.5:1. Processing text uses the shared motion-aware shimmer with a subtle 4% blend toward its container; reduced motion uses the base content colour. Icons do not animate.

## Typography

Font: **Geist** (Google Fonts, OFL), weights 400, 500 and 600 only. Geist Mono Medium (`geist_mono_medium.ttf`) stays bundled but styles no text since November 14, 2026. Bundle the TTFs in `res/font` rather than using downloadable fonts, so the first frame renders correctly offline; `assets/fonts/Geist-source.txt` records each file's source and hash. Use `fontFeatureSettings = "'tnum' 0, 'pnum' 1"` throughout the app. Amounts, dates, counts and times use proportional figures. Metadata and labels use zero tracking. This approved preference takes precedence over tabular examples in the supplied mockups.

Weights: Geist gets heavy quickly, so nothing in the app uses 700. Titles and big amounts are SemiBold (600), names, prices, filters, section labels, tags and secondary buttons are Medium (500), and dates, detail labels and body text are Regular (400). Primary, Scan and danger buttons use SemiBold (600), as in the token table.

| Style           | Size / line height | Weight | Tracking | Use                                                                                          |
| --------------- | ------------------ | ------ | -------- | -------------------------------------------------------------------------------------------- |
| `display`       | 44 / 48            | 600    | −0.035em | Receipt amount on details                                                                    |
| `title`         | 22 / 28            | 600    | −0.025em | Screen title ("New receipt")                                                                 |
| `wordmark`      | 32 / 36            | 600    | −0.035em | Legacy wordmark; the app uses `screenTitle` “Receipts”                                       |
| `rowTitle`      | 16 / 22            | 500    | −0.01em  | Merchant and amount in list rows; merchant on details (in `textSecondary`); sheet menu items |
| `button`        | 16 / 20            | 600    | 0        | Scan, primary and danger button labels (secondary buttons use 500)                           |
| `buttonSmall`   | 15 / 20            | 600    | 0        | Small `ActionButton` labels (variant 2 uses `buttonSecondarySmall`, 500)                     |
| `listRow`       | 15 / 20            | 400    | 0        | Detail list and item names (values use 500)                                                  |
| `body`          | 15 / 22            | 400    | 0        | Error line above the confirmation buttons                                                    |
| `feedbackTitle` | 15 / 20            | 500    | 0        | Snackbar headline                                                                            |
| `meta`          | 13 / 18            | 400    | 0        | Dates, sub-lines                                                                             |
| `section`       | 13 / 18            | 500    | 0        | "Today", "Details", "Items" section labels                                                   |
| `label`         | 12 / 16            | 500    | 0        | Tags, count badges                                                                           |
| `input`         | 16 / 22            | 400    | 0        | Search field and author field text and placeholder                                           |

Recipe details styles (approved November 4, 2026; see [Recipes](#recipes)) are listed with the other recipe tokens.

Sheet headers reuse their list row's typography and spacing, with a 12dp thumbnail-to-text gap on receipts (14dp `flatRowGap` on books) and 5dp line gap. Receipt headers use the 40×48dp thumbnail, merchant and amount `rowTitle` 16/22 Medium, currency code 12/16, date `meta` 13/18 Regular and upload tag `label` 12/16 Medium. Book headers use the 52×58dp cover slot (photo covers fitted uncropped at their natural aspect ratio), wrapping title `rowTitle` 16/22 Medium and author with optional reading level `meta` 13/18 Regular, with no category tag; scan headers add the upload tag `label` 12/16 Medium at the bottom end, 16dp past the text. There are no separate sheet-summary typography, thumbnail or cover tokens.

Currency codes follow the symbol and amount, baseline aligned in `textTertiary`: `heroCurrencyCode` is 20/26sp SemiBold, zero tracking, beside the 44sp display amount; `currencyCode` is 12/16sp Medium, zero tracking, beside receipt-list and shared sheet-header totals. All other amounts keep the symbol without repeating the code. Example: “$46.78 CAD”.

## Shape

| Token         | Radius | Use                                                                  |
| ------------- | ------ | -------------------------------------------------------------------- |
| `thumb`       | 8      | Receipt thumbnails and book covers in rows                           |
| `cover`       | 8      | Book cover and generated cover in the book overlay                   |
| `button`      | 20     | Primary and secondary buttons (not fully round)                      |
| `buttonSmall` | 16     | Small `ActionButton` (not fully round)                               |
| `card`        | 20     | Grouped list cards, detail card, photo frame                         |
| `fab`         | 24     | Historical Scan button (Add button is `pill`)                        |
| `tag`         | 4      | Display-only category and upload-state tags                          |
| `pill`        | 50%    | Add button/actions, count badge, filter segments, round icon buttons |
| `statusCard`  | 32     | Legacy status-card shape; unused by current states                   |
| `sheet`       | 28     | Floating bottom sheet (all four corners)                             |
| `navBar`      | 50%    | Section navigation pill and its selected-tab highlight               |
| `heldRow`     | 14     | The inset pressed list-row fill                                      |
| `field`       | 14     | The Add author name field                                            |
| `recipeSheet` | 24 top | Recipe details page sheet over the hero photo (top corners only)     |

Plain `RoundedCornerShape` is fine. If the project already has a smooth-corner (squircle) shape, prefer it for `card`, `fab` and `button`.

## Spacing and layout

- 4dp grid.
- `screenMargin` = 16: edges of cards and the filter. The navigation row (pill and Add) uses its own 16dp side margin (`navBarMargin`).
- `textInset` = 20: text that sits directly on the background (screen title, section labels, detail hero). It is inset 4dp further than surfaces so it lines up optically with card content.
- `cardPadding` = 16 horizontal; cards have 4dp vertical padding and rows supply their own.
- List row: min height 72, vertical padding 12, thumbnail 40×48, thumbnail-to-text gap 12. Dividers start at 68dp (16 + 40 + 12) and run to the card edge. Flat Books and Recipes rows (the shared `FlatListRow`) sit directly on `background` with `textInset` = 20 horizontal padding, `flatRowVertical` = 9 vertical padding, their leading picture, `flatRowGap` = 14 gap, and quiet inset dividers (`FlatListDivider(leadingWidth)`) from `textInset` + leading width + `flatRowGap` to `textInset` = 20 at the end. Books uses a 52×58 cover slot (`coverWidth` × `coverHeight`, with real cover photos fitted uncropped to their natural aspect ratio inside it), so its dividers start at 86 (20 + 52 + 14); Recipes uses a 58 square (`recipeRowPhoto`), so its start at 92 (20 + 58 + 14); saved book rows have no tag, and a 16dp gap (`textToTag`) separates a scan's text from its bottom-end upload tag. A pressed receipt card row draws its `surfacePressed` fill inset 6dp (`rowPressInset`) on every side with the 14dp `heldRow` shape (the card’s 4dp vertical padding leaves 10dp above the first highlight and below the last, keeping the card surface visible around it); flat Books and Recipes rows draw the same inset shape interpolating `background` → `surfaceMutedPressed`. The inset is drawn only: row layout, content alignment and tap area are unchanged.
- Detail list row: min height 47, label left, value right.
- Category icon: `categoryIcon` = 24 square with the 14dp `tagIcon`; `categoryIconGap` = 12 before the item or category name. In item rows, vertically center the tag, name and amount with no top offset. The native tokens are mirrored in `assets/compose/Spacing.kt`. The planned `TagCount` uses `tagCountHorizontal` = 6 and the 4dp gap `tagGap` after the category tag.
- Category breakdown (mirrored in native `Spacing.kt`): `breakdownRowVertical` = 12, `breakdownBarHeight` = 3, `breakdownBarGap` = 8. Rows reuse `cardPadding` = 16 horizontally; the bar uses `divider` for its track and the category `TagColor` content colour for its fill.
- Tag: `tagHeight` = 24 minimum, `tagHorizontal` = 8, `tagVertical` = 4, `tagIcon` = 14, `tagIconGap` = 5. Standard rows use `tagMaxWidth` = 160; stacked layouts allow the available width and wrap long labels. All sizes remain theme tokens.
- Section spacing: 24 above a section label, 8 below it.
- Header: text-only title row is at least 44 tall at status bar inset + 4dp. The Receipts title uses the 20dp text inset in every state; no Bram header mark.
- Status illustrations: no receipts, no books, empty Needs attention, load error and search with no matches use the existing 220×190 slot and 4dp title gap. Fit each transparent asset unchanged in both themes.
- Book search: `searchIcon` = 20 (search button glyph), `searchCloseGap` = 8 (Close search to the field), `searchFieldStart` = 14, `searchFieldIcon` = 18, `searchFieldIconGap` = 10, `searchFocusRing` = 2 (`hairline` at rest), `searchClear` = 28 in a 44dp (`headerHeight`) target, `searchClearIcon` = 14, and the count line’s `searchCountBottom` = 8 at the 20dp text inset, below the list’s header-fade spacer. Motion (shared axis, screens.md section 10; snaps with Remove animations): `searchAxisShift` = 40; `SEARCH_EXIT_MILLIS` = 120; header in after `SEARCH_HEADER_OPEN_DELAY_MILLIS` = 100 over `SEARCH_HEADER_OPEN_MILLIS` = 240, or after `SEARCH_HEADER_CLOSE_DELAY_MILLIS` = 120 over `SEARCH_HEADER_CLOSE_MILLIS` = 200; filter tabs fold away over `SEARCH_FILTERS_OUT_MILLIS` = 140 (standard) and return after `SEARCH_FILTERS_IN_DELAY_MILLIS` = 100 over `SEARCH_FILTERS_IN_MILLIS` = 300 (emphasized decelerate); filtered rows use the list's `SHEET_CONTENT_MILLIS` = 280 fade and slide; Add out over `SEARCH_ADD_OUT_MILLIS` = 180 to `SEARCH_ADD_SCALE` = 0.8 and back after `SEARCH_ADD_IN_DELAY_MILLIS` = 260 over `SEARCH_ADD_IN_MILLIS` = 200; easings `emphasizedAccelerate`, `emphasizedDecelerate` and `standard`; `SEARCH_ANNOUNCE_DELAY_MILLIS` = 500 before announcing the count.
- Add author and snackbar: `TextAction` uses `textActionHorizontal` = 12 and `textActionIconGap` = 6 in a 44dp (`headerHeight`) pill. The author field uses `fieldHorizontal` = 16 and the 52dp `buttonHeight` minimum; the Add recipe link field shares them, with `fieldLabelGap` = 8 below its “Link” label and `fieldErrorTop` = 6 above its reason, and its sheet puts the body `statusBodyTop` = 6 below the `statusTitle` headline. The snackbar uses `snackbarStart` = 12, `snackbarEnd` = 4, `snackbarVertical` = 12, `snackbarIconSlot` = 36 around the 18dp `buttonIcon`, `snackbarElevation` = 8 and `snackbarDismissDistance` = 96; `SNACKBAR_SWIPE_MILLIS` = 180. See components.md for colours.
- Loading: `loadingIcon` = 24dp for initial receipt loading; retry reuses `buttonIcon` = 18dp. Both draw `ic_loader`.
- Icons: Central Icons from `packages/icons`, drawn on a 24-unit grid with a 1.5-unit stroke that scales with the icon's size (1.125dp at 18dp). There is no separate icon stroke token.
- Bottom: the navigation pill and Add button form one row 12dp (`navBarBottom`) above the navigation bar inset, 16dp (`navBarMargin`) from each side. `listBottom` = 100 lets lists clear the row by 24dp. Footers keep `fabBottom` = 28.

## Elevation and shadow

Shadows are soft and wide rather than tight. Dark mode relies on a 1dp top highlight on cards; light mode on a faint ring plus a soft shadow.

**Button treatment** (numbered finish × independent colour): shared native `ButtonSurface.kt`, with 20dp action corners, and round 44dp icon-only controls. The Add button is frosted glass instead (Navigation and add menu). Colour chooses the base/pressed pair and content independently of the finish: Purple uses deep-periwinkle and white, Red uses red and white, Grey uses the theme’s neutral face and `textPrimary`. Variant 1 applies the glossy finish; variant 2 applies the frosted/rimmed finish. Existing primary, destructive and secondary actions use 1/Purple, 1/Red and 2/Grey respectively. The variant 1 face runs from white 6% over the fill at the top, through the fill at 45%, to the palette shade over the fill at the bottom: Purple uses violet `buttonPrimaryShade` (`#30266F` at 28%); Red and Grey retain black 14%. The lower inset reflection uses the same palette shade. Pressed colours use the same finish. No bright shine crosses the label.

For variant 1 and light variant 2, the 1dp outer rim runs from white 85% (light) / 62% (dark) at the top to the variant's edge colour at 45%. A second 1dp inset reflection at 1.5dp fades from white 32% (primary), 14%/16% (danger light/dark), or the secondary rim to transparent halfway down, then the lower shade. Primary lower rim is `#353B70`; danger retains its red edge.

Variant 2 / Grey in light mode uses a brighter, nearly opaque pale-violet face (`#FAF8FD` at 96%, pressed `#F0ECF6` at 98%) to resist shadow bleed from neighbouring buttons, white 6% sheen, violet `#5059A6` 2.5% lower shade, bright white rim and inset reflection. Dark variant 2 / Grey follows the later charcoal reference: `#1F1E27` at 94%, pressed `#191820` at 98%, with just white 1% at the top and black 2.5% at the bottom. It should read almost flat, with no purple glow. A continuous 1.5dp outer rim runs from `#44434D` at the top to `#35343E` at 45%, meeting the face directly without a separate inset ring. Keep its existing soft shadow and light `textPrimary` label. The rim and soft shadow provide depth without a bright top reflection or a dark gap inside the border.

This is a frosted **surface treatment**, not a live backdrop blur: current secondary actions sit on uniform screen/sheet backgrounds. Text is never blurred. If placed over images or moving content in a future feature, add a real background capture/blur rather than blurring the button's content.

Shadows use two layers. Light variant 1 uses 0/1/2dp near + 0/4/16dp wide (−8dp spread), tightened to avoid muddying a secondary action 10dp below. Primary light uses `#343C75` at 12%/18%; danger light uses `#6E0F0F` at the same alphas. Dark variant 1 and both variant 2 themes retain 0/1/2dp near + 0/10/24dp wide (−8dp spread filled, −10dp secondary). Filled dark uses black 40%/60%. Secondary light uses `#26233A` at 5%/18%; dark uses black 12%/20%.

Pressed: darken the fill, fade both shadows, scale to 97% and move down 1dp. Add holds this state while its menu is open and springs back on dismissal; reduced motion snaps the held state. No ripple. Preserve spring release, disabled 40% opacity and reduced-motion handling.

| Element                 | Dark                                           | Light                                    |
| ----------------------- | ---------------------------------------------- | ---------------------------------------- |
| Cards                   | No shadow, 1dp top highlight white 3%          | 1dp ring `#26233A` 5% + soft shadow      |
| Legacy status card      | 1dp ring white 7% on white 2.5%                | 1dp ring `#26233A` 6% on white 60%       |
| Selected filter segment | 1dp black shadow, white 6% top highlight       | 1dp shadow `#26233A`                     |
| Round icon button       | Variant 2/Grey shared rim, fill and shadow     | Variant 2/Grey light finish              |
| Bottom sheet            | White 5% ring and highlight; soft black shadow | `#26233A` 4% ring; soft `#26233A` shadow |

The `statusCard` color and shape tokens and legacy elevation treatment are retained for reference only. Current no-receipts, needs-attention and load-error content renders directly on the screen background without a card surface, ring or rounded clipping. Existing status padding tokens still define their shared content spacing.

## Motion

- **Press:** progress `p` goes 0→1 with `tween(90ms)` on press and back with `spring(dampingRatio = 0.55f, stiffness = 700f)` on release (the overshoot gives the friendly bounce). Scale = 1 − 0.03·p, translationY = 1dp·p, shadow and fill interpolate with p clamped to 0..1.
- **Filter switch:** selected tab fill expands from 86% width and 90% height with `spring(dampingRatio = 0.6f, stiffness = 240f)`. Only the fill grows and gently overshoots; label geometry and touch targets stay fixed. Clamp selection progress for colors and elevation, keep the surface opaque, and switch immediately with reduced motion.
- **Processing shimmer:** a highlight sweeps across the "Reading receipt…" text and the amount skeleton every 1.8s, linear, infinite. Shimmer colors: text `onAccentContainer` → `accentShimmer` → `onAccentContainer`; skeleton `skeletonBase` → `skeletonShimmer` → `skeletonBase`.
- **Row → detail (nice to have):** shared-element transition from the row thumbnail to the detail photo frame.
- **Status entrance:** 200ms fade and 6dp upward settle, once on appearance.
- **Loading:** `LOADING_DELAY_MILLIS` = 200ms before revealing skeleton masks for initial receipt loading or an icon for retry. Cancel on completion/failure/disposal and restart for each attempt. `LOADING_SPIN_MILLIS` = 1000ms for one linear rotation. Do not show loading for already loaded background refreshes.
- **Retry recovery:** 200ms crossfade of the error screen into the loaded state. Suppress the incoming status-content entrance so recovery animates only once.
- **Reduced motion:** when the animator duration scale is 0, shimmer and the loader are static and entrance, recovery, and press transformations are disabled. The loading visibility delay remains 200ms.

## Receipt header and timestamps

- List title: “Receipts”, using `screenTitle` (24sp / 30sp, weight 600, −0.015em tracking).
- Separate filter tabs remain below the title, without an enclosing track: 13sp / 18sp, 10dp horizontal padding, 5dp count gaps, 36dp visible selected pill within at least 44dp tap targets. No scroll transition. Use weight 500 and retain one light haptic per completed filter click.
- `timestamp`: Geist 400, 13sp / 18sp, zero tracking, proportional digit widths.
- Receipt placeholders: 20dp (`coverIcon`) `ic_receipt`, `ic_processing` or `ic_warning`, centred in the existing 40×48dp thumbnail.
- Book cover placeholders: saved books without a cover use the small generated cloth cover (`BookCover` in components.md). Scans use 20dp (`coverIcon`) book or scan icons centered in the 52×58dp cover slot. Failed scans add an 8dp (`coverDot`) `attention` dot inset 6dp (`coverDotInset`) from the bottom end.

## Receipt item card

- Item rows: 14dp vertical padding, fixed 24dp category icon, 12dp before the name, 16dp before the amount. Vertically center the tag, name and amount without a top inset. Name and amount use 15sp / 20sp; amount weight 500. Names stay on one line with ellipsis at every font size; icons retain their size.
- Total: 15sp / 20sp weight 600 label and 17sp / 22sp weight 600 amount, −0.01em tracking.
- Exactly two decimal places for every money amount, half-even rounding, locale grouping, proportional figures.

- Show the trailing currency code only beside the details hero and receipt-list totals; omit it from other amounts.

## Skeletons

Use existing `skeletonBase`/`skeletonShimmer` colours and the 1.8s shimmer. Text masks retain their typography line height and draw at 60% height with 4dp corners. Minimum widths while loading: compact value/heading 52dp, title 144dp, date 196dp, hero 208dp. These are constrained by the existing parent; loaded elements keep their natural measurements. Full-block masks retain thumbnail and photo-frame shapes.

## Pull-to-refresh

`refreshThreshold` is 80dp and `refreshIndicator` is 44dp. The indicator uses the existing `pill` shape, `surface` fill, `buttonShadowRadius` (2dp) and a `loadingIcon` (24dp) `ic_loader` in `accent`. The loader turns 360° and fades from 40% to full opacity as drag distance reaches the threshold, then spins using `LOADING_SPIN_MILLIS` (1000ms). `REFRESH_MORPH_MILLIS` (240ms) controls the cross-fade to `ic_warning` and `REFRESH_FAILURE_MILLIS` (3000ms) holds the attention-coloured failure cue. `REFRESH_MIN_VISIBLE_MILLIS` (200ms) keeps the spinner open from refresh start before success dismissal or failure presentation. Use monotonic elapsed time and delay only the remaining interval; longer requests add no wait and receipt data updates immediately. `refreshEnter` scales 0 → 1.08 → 1 over 180ms (overshoot at 110ms). `refreshExit` scales 1 → 1.08 → 0 over 220ms (anticipation at 70ms), with alpha following the shrinking scale. Both use `REFRESH_BOUNCE_SCALE` (1.08). Dismiss in place before closing the reserved space; never allow a negative scale or a reappearance after zero. Remove animations disables turning and spin and snaps the cross-fade and dismissal; background refreshes never activate this indicator.

Receipt pages use native HorizontalPager distance/velocity settling with no custom drag threshold. Preserve the existing filter selection animation and SegmentTick haptic. Tab navigation snaps when animations are disabled; dragging still tracks the finger.

## Navigation and add menu

Approved October 22, 2026; navigation updated November 28, 2026 (`screens.md` section 7).

| Token                  | Value                                                                 | Use                                           |
| ---------------------- | --------------------------------------------------------------------- | --------------------------------------------- |
| `navBarHeight`         | 64dp, `navBar` shape, frosted glass                                   | Section navigation pill, as tall as Add       |
| `navBarPadding`        | 6dp                                                                   | Inside the pill; leaves 52dp tall tabs        |
| `navBarMargin`         | 16dp                                                                  | Bottom row to each side of the safe area      |
| `navBarBottom`         | 12dp                                                                  | Bottom row above the bottom safe area         |
| `navBarIcon`           | 24dp                                                                  | Tab icons                                     |
| `navBarAddGap`         | 12dp                                                                  | Pill to Add on the bottom row                 |
| `glassBlur`            | 20dp                                                                  | Backdrop blur radius behind the pill and Add  |
| `glass`                | `#15141D` 55% / white 60% (dark / light)                              | Frosted tint over the blurred backdrop        |
| `glassRing`            | white 10% / `#26233A` 6%                                              | Glass hairline                                |
| `glassSelected`        | white 12% / `#26233A` 7%                                              | Selected navigation tab highlight             |
| `addButton`            | 64dp circle (`pill`), frosted glass                                   | Shared Add button                             |
| `addIcon`              | 36dp `ic_plus`, a 20dp plus with a 2.25dp stroke                      | Plus / close mark                             |
| `addMenuAction`        | 52dp tall, `pill`, 16dp start / 20dp end padding, 20dp icon, 10dp gap | Add menu actions                              |
| `addMenuGap`           | 10dp between actions, 16dp above the button                           | Add menu stack                                |
| `addMenuShadowRadius`  | 16dp                                                                  | Bounded blur for Add actions                  |
| `addMenuShadowY`       | 4dp                                                                   | Downward shadow offset                        |
| `addMenuShadowPadding` | 32dp                                                                  | Scroll padding and per-action drawing outsets |

Motion: the navigation highlight slides and tab tints cross over `SHEET_CONTENT_MILLIS` = 280 with `emphasizedDecelerate`; `ADD_MENU_ENTER_MILLIS` = 180 and `ADD_MENU_EXIT_MILLIS` = 140 for the 45° icon rotation. The overlay uses independent `ADD_MENU_SCRIM_ENTER_MILLIS` = 240 / `ADD_MENU_SCRIM_EXIT_MILLIS` = 180 with linear opacity, read in the drawing phase. Interrupted fades continue from their current opacity. Each action rises 8dp, fades and scales from 0.92 with a spring (`dampingRatio = 0.6f`, `stiffness = 450f`); `ADD_MENU_STAGGER_MILLIS` = 45, nearest the button first, starting 45ms after the initial press. Add uses ContextClick feedback and each entry uses SegmentTick; dismissal cancels pending ticks. Exit fades and shrinks over 140ms per action, staggered top to bottom. Reduced motion skips the stagger and entry ticks and snaps the menu and icon; initial press feedback remains. Reduced motion snaps the navigation highlight and tints. The native menu reserves 32dp (`addMenuShadowPadding`) around the stack for shadows, compensating its outer inset to preserve the 16dp visible gap above Add. Each action uses a fixed 16dp blur (`addMenuShadowRadius`), 4dp downward offset (`addMenuShadowY`) and `shadow` with `secondaryWideShadowAlpha` (18% light / 20% dark), fading to zero while pressed. This bounded drop shadow replaces platform elevation so it finishes within the scroll padding. Offscreen compositing with the same 32dp outsets fades the face and shadow together. `sheetRing` is white 5% in dark mode and `#26233A` 4% in light mode. Colours otherwise reuse existing tokens: `sheet`, `scrim`, `accentContainer` / `onAccentContainer` (action icons), `textPrimary`, `textSecondary`, `textTertiary`. The selected tab uses `glassSelected` with a `textPrimary` icon, and Add is frosted glass with a `textPrimary` plus.

## Book overlay

Approved October 22, 2026 (`screens.md` section 9). `bookCover` = photo covers fit a 260×292dp box at their own aspect ratio (never cropped); generated covers are 200×292dp (about 2:3), shape `cover` 8dp, 1dp `outline` ring, shadow 0/16/34dp with −12dp spread (black 45% in dark, `shadow` 30% in light). `bookTitle` = 26/32sp, weight 600, −0.02em, centered, unlimited lines. Author uses `bookAuthor` (16/22sp Regular) in `textSecondary`. Spacing: the cover starts 76 below the top inset (`bookOverlayCoverTop`); text 24 below the cover, author line 6 below the title, tag 14 below the author line. The fixed footer reuses the scan-preview footer spacing: `screenMargin` 16 sides, 16 above (`previewFooterTop`) and 28 above the navigation bar inset (`fabBottom`). Delete book is variant 2/Grey with an 18dp `ic_trash` and label in `onDangerContainer`; its confirmation is variant 1/Red Delete book and variant 2/Grey Cancel with the 10dp `buttonGap`, and an unsuccessful handoff can use `body` in `onDangerContainer` 18 above the buttons (`sheetButtonsTop`). Later network failures use the app-level `FeedbackSnackbar` (components.md). The swap reuses the sheet content timing (`SHEET_CONTENT_FADE_OUT_MILLIS` 90, `SHEET_CONTENT_FADE_IN_MILLIS` 180, `SHEET_CONTENT_MILLIS` 280); accepted deletion fades the overlay over `BOOK_OVERLAY_CLOSE_MILLIS` (220) with no cover flight, and the row folds over `SHEET_CONTENT_MILLIS`. Frost: `background` at 86% with a 14dp blur (94%, no blur, as fallback). Motion: open 290ms emphasized decelerate, close 220ms, frost 170ms, Close rises 8dp; details (title, author, tag) start at 260ms, 260ms each, 70ms stagger, settling 8dp down; swipe-to-close threshold 96dp or 1,000dp/s. Book list covers sit in a 52×58dp slot (`coverWidth` × `coverHeight`, with real cover photos fitted uncropped at their own aspect ratio and `thumb` 8dp corners on the actual image). Generated cover (no image, “cloth”): cloth = category `TagColor` content (light) or dark container mixed 24% toward dark content (dark); 14dp spine in the cloth mixed 28% toward black plus a 2dp white highlight (22% light / 10% dark); text = `TagColor` container (light) or dark content mixed 40% toward white (dark), at least 5.2:1 on the cloth; `bookCoverTitle` = 22/28sp SemiBold −0.01em (max 5 lines) at 26 top / 34 start / 20 end; author `bookCoverAuthor` 16/20sp Medium (1 line), 20 from the bottom. List thumbnails use the 52×58dp version with a 3dp spine and bar marks instead of text.

## Recipes

Approved November 4–8, 2026 (`screens.md` section 12, including its November 11 clarifications); native tokens in `theme/Type.kt`, `Shape.kt` and `Spacing.kt`, mirrored in `assets/compose/GohoTheme.kt` and `Spacing.kt`. The flat list, details and Add recipe sheet use them (`RecipeOverview.kt`, `RecipeDetailScreen.kt`, `AddRecipeForm.kt`); `recipeStatGap` waits for a second stat column, since the stat row shows Total only.

| Style             | Size / line height | Weight | Tracking | Use                                                          |
| ----------------- | ------------------ | ------ | -------- | ------------------------------------------------------------ |
| `recipeTitle`     | 28 / 32            | 600    | −0.035em | Recipe title on details, wrapping                            |
| `recipeSection`   | 17 / 22            | 600    | −0.02em  | “Ingredients”, “Steps” and “Details” headings                |
| `recipeStat`      | 13.5 / 18          | 500    | 0        | Total time value                                             |
| `recipeStatLabel` | 11 / 14            | 400    | 0        | “Total” label in `textTertiary`                              |
| `ingredient`      | 15 / 24            | 400    | 0        | Ingredient lines; the amount is set in 600                   |
| `step`            | 15 / 24            | 400    | 0        | Step paragraphs                                              |
| `stepNumber`      | 11 / 14            | 600    | 0        | Number in the 20dp step circle                               |
| `ingredientMark`  | inherits `step`    | 600    | 0        | Span for ingredient marks, inside `step`; it wraps with text |

On November 14, 2026, `ingredient` (from 13.5 / 20) and `step` (from 13 / 20) were raised to 15 / 22 for easier reading; the headings, `stepNumber` and row spacing are unchanged. Later that day, at the user's request, both line heights went from 22 to 24, and `ingredientMark` moved from Geist Mono to Geist, keeping its weight, size and fill. On November 16, 2026, at the user's request, `ingredientMark` became SemiBold at the step's full size and `textPrimary` colour, with no fill, superseding the 0.9em Medium lavender-pill marks; `markHorizontal`, `markVertical` and `markRadius` were removed.

Every style uses Geist with proportional figures. `ingredientMark` is a `SpanStyle` that sets only `FontWeight.SemiBold`, so it inherits the step's Geist family, size, tracking, proportional figures and `textPrimary` colour at any font scale, matching the SemiBold amounts in `ingredient`. It has no background, padding or corners.

- Details status bar: no token; the status bar stays fully transparent over the hero (November 12, 2026, superseding `RECIPE_STATUS_BAR_ALPHA` = 0.8).
- Details: `recipeHeroHeight` = 300 (edge-to-edge photo or the no-photo `surfaceMuted` block with a `recipeHeroIcon` = 48 `ic_meals` mark in `accent`), `recipeSheetOverlap` = 24 under the `recipeSheet` shape, `recipeTitleTop` = 22 at the 16dp `screenMargin`, `recipeStatTop` = 18, `recipeStatGap` = 14 after a stat divider.
- Headings at the 20dp `textInset`: `sectionTop` = 24 above Ingredients, `recipeSectionTop` = 28 above Steps and Details, `recipeSectionBottom` = 12 below each.
- Ingredients: `ingredientDot` = 5 round `accent` dot, `ingredientDotGap` = 11, `ingredientGap` = 8 between lines.
- Steps: `stepNumber` = 20 round number (`accentContainer` / `onAccentContainer`), `stepNumberGap` = 10, `stepGap` = 14. Section titles (two or more sections only) reuse `section` in `textTertiary`, with `sectionTop` = 24 above each but the first and `sectionLabelBottom` = 8 below.
- Source row: `sourceIcon` = 14 for `ic_external_link` in `onAccentContainer`.
- Recipe Index rows (December 2026, superseding the two-column gallery and its `recipeGallery*` and `recipeFailed*` tokens): the shared flat row (`flatRowVertical` = 9, `flatRowGap` = 14, `rowMinHeight` = 72, `lineGap` = 5 between lines) with a `recipeRowPhoto` = 58 square (`thumb` shape, 1dp `outline` ring): the photo cropped to fill, or `surfaceMuted` with the 20dp `coverIcon` `ic_meals` in `textSecondary`; `attentionContainer` with `ic_link` in `attention` for failed imports; the shared `skeletonBase` / `skeletonShimmer` shimmer, with no icon, for reading rows. Dividers start at 92 (20 + 58 + 14). Photos decode to cover `recipePhotoBox` (twice `recipeRowPhoto`, for the details hero preview), never enlarged, with the long side capped at twice the square's side.
- Options-sheet header: `recipeThumb` = 40 square photo or placeholder (`thumb` shape) with the 20dp `coverIcon`: `ic_meals` (fork and knife) for saved recipes without a photo and `ic_link` for reading or failed links.
