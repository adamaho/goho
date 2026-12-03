# Goho components

Name UI components by their role, never with a `Goho` prefix: `Tag`, `ActionButton`, `IconButton`, `SectionTitle`, `SectionNavBar`, `SectionScreen`, `AddButton`, `AddMenu`, `FilterPager`, `ListFilter`, `ListCard`, `StatusContent`, `SearchField`, `Sheet`, `OptionsSheet`, `FeedbackSnackbar`, `TextAction`, `SkeletonScope` and `PullToRefresh`. Components shared by Receipts and Books are named for their list role rather than for receipts. Use the same convention for component-specific types (`TagColor`, `ButtonColor`) and matching filenames. Keep call sites, examples and Compose references aligned.

Deletion keeps the approved confirmation and accepts the request immediately, with optimistic list removal and app-level failure feedback. The October 26 behavior in `screens.md` section 5 supersedes older server-wait and inline network-error references. There is no Undo or new fetching library.

Reference implementations live in `assets/compose/Components.kt`. Every pressable uses the Goho press (`Modifier.pressTransform`) with `indication = null`. Only the components below are needed; don't add others without a design.

## ScanFab (historical)

Replaced in the native app by `AddButton` and `AddMenu` (below). This section and the old combined `Components.kt` Scan example are historical.

- 56 tall, shape `fab` 24, padding 18 left / 22 right.
- Fill: glossy `buttonPrimary`; pressed `buttonPrimaryPressed`. Edge and shadow: the shared `ButtonSurface.kt` treatment in `tokens.md` (bright upper rim, inset reflection, darker lower edge, soft wide shadow).
- Content: scan icon 22dp, 9dp gap, "Scan" in `button` style, color `onButtonPrimary`. Content description "Scan receipt".
- Placed bottom right over the list, 24dp from the end edge and 28dp above the navigation bar inset, without a bottom gradient. Keep enough list padding for the final row to scroll clear of the button.

## ActionButton

Use one shared component for standard actions. The finish is `variant: Int = 1`, restricted to 1 or 2 by annotation and a runtime check. Colour is independent: `color: ButtonColor = ButtonColor.Purple`, with `Purple`, `Red`, and `Grey`. All six combinations are supported. The round Add button is frosted glass instead (see AddButton and AddMenu). Icon-only actions use `IconButton` with the same surface and palette; they keep a compact round layout.

```kotlin
ActionButton("Upload receipt", onUpload, variant = 1, color = ButtonColor.Purple)
ActionButton("Cancel", onCancel, variant = 2, color = ButtonColor.Grey)
ActionButton("Delete receipt", onDelete, variant = 1, color = ButtonColor.Red)
ActionButton(
    "Delete book",
    onDeleteClick,
    variant = 2,
    color = ButtonColor.Grey,
    contentColor = GohoTheme.colors.onDangerContainer,
    icon = { Icon(painterResource(R.drawable.ic_trash), null, Modifier.size(GohoSpacing.buttonIcon)) },
)
ActionButton("Clear search", onClear, variant = 2, color = ButtonColor.Grey, size = ButtonSize.Small)
```

- Variant 1: glossy face, bright upper rim, inset reflection, soft wide shadow; weight 600 label.
- Variant 2: frosted finish in light mode, almost flat face with a dim grey outer rim meeting the face directly in dark mode; quieter shadows and weight 500 label. The base colour is still selected independently.
- Purple uses `buttonPrimary` / `buttonPrimaryPressed` and white `onButtonPrimary`; red uses `danger` / `dangerPressed` and white `onDanger`; grey uses `buttonSecondary` / `buttonSecondaryPressed` with `textPrimary`. Red remains reserved for destructive actions in product flows.
- Full width inside the screen margin, at least 52dp tall, shape `button` 20 (not a pill), horizontal padding 20.
- `size = ButtonSize.Small` (approved October 25, 2026) is the compact action for secondary, in-content actions such as Clear search: it hugs its label instead of filling the width, at least 44dp tall, shape `buttonSmall` 16, horizontal padding 18, and `buttonSmall` / `buttonSecondarySmall` labels (15/20sp). Finish, colour, icon slot, loading and reserved labels work as on the regular size. Centre it in its parent; large text grows its height and wraps the label. Keep regular, full-width buttons for primary flow actions (Upload, Delete, Try again).
- Optional decorative icon slot: the button supplies `LocalContentColor` from the chosen palette. An `Icon` with an icon drawable (`ic_upload`, `ic_trash`) inherits it. Use 18dp icons and an 8dp gap.
- Optional `contentColor` overrides the palette's label and icon colour without changing the finish. Its only use is the book overlay's initial Delete book: variant 2/Grey with `onDangerContainer`, matching the receipt menu's Delete receipt row.
- The shared `ButtonColor.kt` palette resolver owns fill, pressed fill, content tint, shadow colour and glossy lower shade. Purple uses a violet lower shade for both the face and inner edge. `ButtonSurface.kt` applies the numbered finish; screens do not implement their own styling.
- Existing primary actions map to 1 / Purple, secondary actions to 2 / Grey, and destructive confirmation to 1 / Red. Stack actions with a 10dp gap.
- Disabled: whole button at 40% alpha, no press, not clickable.
- Loading: replace the label with an 18dp loading icon in the chosen colour palette's content colour. The receipts retry action does this after the shared 200ms delay. Keep both labels measured so the button bounds remain stable, expose “Trying again…” and indeterminate progress, and keep the icon itself decorative. Callers disable immediately while work is pending.

## Status content (empty and error states)

- Full width inside the screen margin, padding 28 top / 24 sides / 32 bottom (24 bottom when it has a button). Content centered directly on the screen background. No enclosing card fill, border or rounded clipping in any list status state.
- Use the shared `StatusContent` for no receipts, no books, needs attention and load error. `LoadErrorState` takes the section's description (“We couldn’t load your receipts…” or “…your books…”); `NoNeedsAttentionState` is shared as is. Preserve the shared padding, spacing, entrance and centered placement; the Add button stays separate when present.
- No receipts, no books, empty Needs attention and load error each show an illustration (220×190dp), followed by a 4dp gap before the title. No books uses the approved [book-holding Bram](../assets/illustrations/status-no-books.png) with “No books yet” and “Saved books will appear here.”; it adds no scan instruction. Title is 20/26 SemiBold −0.02em `textPrimary`, followed by a 6dp gap before body text in `body` `textSecondary` (max width 290dp), then an optional full-width button 22dp below.
- Illustration assets live in `assets/illustrations/`. No receipts uses `status-no-receipts.png`; no books uses `status-no-books.png`; empty Needs attention uses the calm thumbs-up `status-needs-attention.png`; load error uses the gentle shrug `status-load-error.png`. Book search with no matches uses the magnifying-glass `status-no-search-results.png`. All five PNGs are 1350×1165 RGBA, with each state using the same transparent asset in both themes. Preserve the artwork unchanged and render with `ContentScale.Fit` in the existing slot up to 220dp wide with a 220:190 aspect ratio. These five poses are the only production Bram artwork. The neutral stance and former header mark are design identity references only; other dedicated artwork is deferred until its feature is implemented. The older SVGs in `legacy/` are not sources for these Bram images.
- Book search with no matches: the [magnifying-glass Bram](../assets/illustrations/status-no-search-results.png), distinct from “No books yet”, in the same illustration slot, title gap and theme treatment, with a small variant 2/Grey `ActionButton` “Clear search” 22dp below the text instead of the full-width button. It replaces the filtered All list, starting at the top of the content rather than centring, so it clears the keyboard, and enters once when the matches first become empty. See [screens.md section 10](screens.md#10-book-search).
- The illustration is decorative (`contentDescription = null`); the title is a heading and the title/body group carries the meaning. Only the load-error content is a polite live region.
- Entrance: one 200ms fade with a 6dp upward settle; no looping character animation. Successful retry crossfades the whole error screen to the loaded state in 200ms without replaying the incoming status entrance. With reduced motion, render the final state immediately.
- The retry button reserves space for both “Try again” and “Trying again…” at the current font scale, including 2× text. Hidden measurement labels have no semantics. Disable immediately, retain “Try again” for 200ms, then replace it with a centered loading icon while the request is actually pending. Failure restores “Try again” in place. Keep actual loading separate from the disabled outgoing recovery screen.

## SkeletonScope and Modifier.skeleton

Reference: `assets/compose/Skeleton.kt`; production: `ui/components/Skeleton.kt`.

- Use one scope around the existing loading content. The scope shares a reduced-motion-aware shimmer and the 200ms visibility delay. Nested scopes inherit the active parent so photo loading does not restart the whole screen's shimmer. `Modifier.skeletonContainer()` on a loading container (the Books loading card) draws it only once the same scope's masks show, so no empty card appears during the delay; it uses the scope's timer rather than a second one, and leaves layout and semantics unchanged. Receipts' loading card doesn't use it yet.
- Add the modifier to existing Text and clipped image elements. Preserve their measurement; minimum-width tokens only apply while loading. Draw text masks at 60% of line height, with logical start/end alignment and 4dp corners. Images fill their existing bounds.
- Clear placeholder semantics and put a single polite indeterminate progress description on the enclosing loading region. Keep navigation outside it and disable content actions until data exists.
- Null row/item data reserves the same normal layout; never construct fake receipt objects. Keep already loaded content visible during background refreshes.

## LoadingIcon (retry actions)

- The `ic_loader` icon, 18dp in `onButtonPrimary` inside the retry button. Rotate once every 1000ms; keep it still with reduced motion.
- Reveal only after 200ms of uninterrupted actual loading. Cancel on completion, failure or disposal and restart the delay for each attempt.
- Retry exposes “Trying again…” and progress on the button; the nested icon is decorative. Initial list and detail loading use skeletons.

## Sheet (floating bottom sheet)

- Floats inset from the screen: 8dp from the left, right and bottom edges (plus the navigation bar inset), shape `sheet` 28 on all corners, fill `sheet`, shadow per tokens. Scrim `scrim` behind it.
- Grabber: 36×4, fully round, `grabber`, 8dp from the top, centered.
- Drag down, tap the scrim or use Back to dismiss before confirming. Once deletion is accepted, block duplicate input only for handoff and the sheet’s exit; the network request continues outside the sheet.
- Keep the receipt header mounted across states. Confirmation has no title, large icon or description; buttons appear together directly below the shared header without stagger or bounce.
- Content changes inside the same sheet animate their height (`animateContentSize`, about 280ms) instead of opening a second sheet. The shared `OptionsSheet` for receipt, book and recipe options, its header and states are specified in `screens.md` section 5.
- `Sheet(state, paneTitle, onDismissRequest, locked, content)` in `OptionsSheet.kt` is this shared chrome: the inset, clipped `sheet` surface with its shadow, the grabber, keyboard and navigation-bar padding, scrolling and the pane title. `locked` turns off drag, Back and scrim dismissal during a handoff and exit; callers hide its state before leaving. `OptionsSheet` adds the item header and panes; the Add recipe sheet (`AddRecipeSheet` in `AddRecipeForm.kt`, [screens.md section 12](screens.md#12-recipes-list-add-from-a-link-details)) puts its form straight below the grabber, with no header, menu or delete row. Don't build a second `ModalBottomSheet`.
- `OptionsSheet` shows one pane at a time: the menu, the delete confirmation or an optional `OptionsForm`. A form adds its menu item above delete and swaps in place like the confirmation; `openForm` opens the sheet directly at it. Book options use this for Add author (`addAuthorForm` in `AuthorForm.kt`, screens.md section 11). The sheet pads for the navigation bar or the keyboard, whichever is taller, and scrolls when short.
- Implementation hint: M3 `ModalBottomSheet` with `containerColor = Color.Transparent`, `dragHandle = null`, `tonalElevation = 0.dp`, `scrimColor = scrim`, and the content wrapped in a padded, clipped, `sheet`-colored Box.

## SheetMenuItem

- A traditional list item inside a sheet: 56dp tall, 20dp side padding, 16dp gap, 22dp leading icon, label 16sp Medium. Pressed: `surfacePressed` (light) / `surfaceMutedPressed` (dark), no ripple.
- Tones: destructive (Delete) icon and label in `onDangerContainer`; neutral (Add author, with the 22dp `ic_plus`) in `textPrimary`.
- Items sit in a list under a `divider` inset 20dp, with 6dp top and 8dp bottom padding.

## IconButton (round)

- Shared icon-only API: required `contentDescription`, `onClick` and decorative `icon` slot; optional `modifier`, `variant` (1 or 2, default 2), `color` (Purple, Red or Grey, default Grey), `enabled` and visual `opacity` lambda.
- 44dp circle using `GohoShapes.pill` and the exact `ButtonSurface` finish used by labelled action buttons. Back and overflow use variant 2/Grey, with 20dp icons inheriting `LocalContentColor`. Preserve RTL mirroring for Back.
- Shares the 97% press scale, 1dp drop, reduced-motion support, no ripple and 40% disabled appearance. Disabled controls cannot be activated. The outer button owns its accessible label and role; icon descendants are decorative.
- Visual opacity fades only the drawing, retaining the touch target and TalkBack node for photo controls. Reference: `assets/compose/IconButton.kt`.

## SearchField

- `SearchField(state, placeholder, clearLabel, onClear, focusRequester, modifier)`: a single-line `BasicTextField` over a `TextFieldState`, used by book search ([screens.md section 10](screens.md#10-book-search)).
- At least 44dp tall (grows with large text), shape `pill`, fill `surface`, a 1dp `outline` ring at rest and a 2dp `accent` ring while focused. 14dp start padding, an 18dp `ic_search` in `textTertiary`, a 10dp gap, then the query in `input` (16/22sp Regular) `textPrimary` with the placeholder in `textTertiary` and an `accent` cursor.
- Once there is a query, a 28dp `surfaceMuted` clear face with a 14dp `ic_close` in `textSecondary` sits centred in a 44dp touch target at the end, 8dp from the edge, with the Goho press and the clear label as its description. This `ClearButton` is shared with the Add recipe link field. `onClear` empties the query; book search also refocuses the field and explicitly shows the keyboard, since the field can stay focused after Back hides it.
- The IME action is Search, which clears focus: the keyboard hides and the ring returns to rest, keeping the query.
- `ic_search` is the 20dp search button glyph and the 18dp field glyph. Reference: `assets/compose/SearchField.kt`.

## ListFilter

Shared by Receipts, Books and Recipes through `FilterPager` (below); copy is section-neutral.

- Separate tabs below the title, with a 6dp gap and no enclosing track. The selected tab has a subtle pill surface; unselected tabs blend into the header background.
- Show filters when entries exist or Needs attention is selected, even after deleting the last failed receipt. Hide them for a load error and for the unfiltered empty list. Let “Needs attention” wrap at larger font sizes instead of truncating it.
- Tab: 36dp visible pill within a minimum 44dp tap target, 10dp horizontal padding, fully round, text 13sp weight 500.
- Selected: fill `segmentSelected`, 1dp shadow (plus a 6% top highlight in dark only), text `textPrimary`. Unselected: visually blends into `background`, text `textSecondary`. Animate an opaque surface between `background` and `segmentSelected`; never fade a shadowed surface through transparency. Use a gentle spring for the fill reveal while keeping label geometry and touch targets fixed. Synchronize elevation, highlight and label color with the same selection progress, clamped to 0–1; only the fill scale may overshoot.
- "All" shows its count in `textSecondary` after a 5dp gap. "Needs attention" shows a count badge: min 20×20, fully round, `attentionContainer` fill, `attention` text, `label` style. Hide the badge when the count is 0.
- `attentionBadge = false` (Recipes only, approved November 3, 2026) shows the Needs attention count as plain text like All's, `segment` in `textSecondary` after the same 5dp gap, and leaves it out at 0. It defaults to `true`, so Receipts and Books keep the badge; `FilterPager` passes it through.

## ReceiptThumbnail

- 40×48, shape `thumb` 8, image cropped center, 1dp border in `outline`.
- Processing: overlay the top 45% with `accent` at 18% and draw a 1.5dp `accent` line at its bottom edge (a static "scan line").
- Missing photo (including manually created receipts): `surfaceMuted` with a centred 20dp `ic_receipt` in `textSecondary`.
- Processing without a photo: `accentContainer` with `ic_processing` in `onAccentContainer`.
- Failed upload: `attentionContainer` with `ic_warning` in `attention`.
- Placeholder icons are decorative; the row and status tag provide the accessible description.
- Rows load their photo through the shared `ThumbnailCache` once on screen and keep it while off screen. A photo already in the cache shows from the row's first frame, and only a photo still to load watches whether the row is on screen (`ui/main/ThumbnailCache.kt`). Each cache decodes a photo to the smallest size that covers its row's thumbnail box in screen pixels (recipes twice the box, for the details hero preview; never over 384px on its longest side) and holds up to 1/16 of the app's heap limit, so a whole list's thumbnails normally stay loaded across scrolling and section switches.

## Tag

Canonical references: `assets/compose/Tag.kt`, `TagColor.kt`, `UploadTags.kt` and `CenteredPillLabel.kt` mirror the existing native tag and upload-state implementation. The older combined `Components.kt` delegates receipt tags to those components. The shared `Tag` also has an icon-only overload with required `icon`, `color` and `contentDescription`, plus optional `modifier`. Both forms use the same surface, palette and corners. `CategoryIcon.kt` maps server metadata into that overload, and `ReceiptItemsCard.kt` shows the native details layout. `CategoryBreakdown.kt` and `ReceiptCategorySummary.kt` mirror the native Categories card and exact-decimal aggregation. List/sheet category ranking and `TagCount` remain approved specifications below, not implemented snapshots.

```kotlin
Tag(
    label = "Groceries",
    icon = painterResource(R.drawable.ic_groceries), // required Painter; no default
    color = TagColor.Green,
)
ReceiptUploadTag(processing = true)
```

- API: `label: String`, required `icon: Painter`, `color: TagColor`, optional `modifier` and `shimmer: Boolean = false`. No click handler or selection state. The only other tag shapes are `TagCount` and `CategoryIcon` under “Category tags” below. A tag is display metadata; the surrounding receipt retains its tap and hold actions.
- Rectangular `GohoShapes.tag` with 4dp corners, minimum height 24dp, 8dp horizontal / 4dp vertical padding, 14dp leading outline icon, 5dp gap. No border, shadow, gloss or ripple. `label` typography is 12/16sp Medium with proportional figures; optically centre the glyphs and icon together.
- Label and icon use the palette content colour. The icon is decorative for accessibility; the visible label conveys the category or state, including without colour. Merge tag semantics, and retain the parent row's merged receipt announcement.
- Tags grow for font scaling and wrap long names. On standard receipt rows cap the tag at 160dp so the date has room. At narrow widths or font scale ≥1.3, stack merchant, right-aligned amount/tag, then date. Do not truncate category names or create another tap target.
- Category display (approved October 21, 2026) is specified under “Category tags” below. Copy the server name into the list model, trim surrounding whitespace and capitalise its first character for display (“personal care” → “Personal care”).
- Receipt options reuse `ReceiptSummary`, the same presentation as the list row: merchant/date on the left, amount and category or upload tags on the right, and the same 40×48dp thumbnail. It stays in the shared header during delete confirmation, whether opened from the list or Details. Long labels wrap as they do in the list.
- `ReceiptUploadTag` uses Purple + `ic_processing` for “Reading receipt…” and Orange + `ic_warning` for “Not processed”. `BookUploadTag` is identical with “Reading cover…”. Keep the existing reduced-motion-aware text shimmer while processing; its highlight blends 4% toward the container so every palette remains readable. Icons remain still. The failed-upload sheet uses the same tag. Scan preview's uploading/submitted copy for its `ScanKind` and shared failure copy use `Tag` with the corresponding scan or warning icon; Ready has no tag.
- Skeleton loading masks the same tag element, clearing placeholder semantics. The tag still has an icon parameter while loading; no separate skeleton layout.
- Nine theme-aware colour pairs live in `TagColor`, separate from the three action-button colours. See `tokens.md`. Icons come from `packages/icons`; the tag and category mapping is in `assets/icons/tags/README.md`.

## ReceiptRow

`ReceiptSummary` owns the shared content, date formatting, amount and tags for list rows and the bottom-sheet header. The list wrapper owns tap/hold feedback and card padding; the sheet keeps the same content display-only and mounted above its changing actions. Canonical references: `assets/compose/ReceiptSummary.kt`, `ReceiptOptions.kt` and `OptionsSheet.kt`. `OptionsSheet` takes the item's header and copy (pane title, delete, pending, failure and cancel labels). Its `onDelete: suspend () -> Boolean` returns whether the operation was accepted, not whether the server finished. It owns the menu, confirmation, brief handoff/exit lock and fallback for rejected handoff; `ReceiptOptions`, `BookOptions` and `RecipeOptions` supply the item-specific content. An optional `OptionsForm` (Add author) swaps the menu for its own pane; optional `actions: List<OptionsAction>` of `OptionsAction(label, busyLabel, icon, run)` (Share recipe, then Copy recipe) are one-shot rows above them, in order: `run` is a suspend call in the sheet's own scope that reports its own failures; only one runs at a time, its row reads `busyLabel` as a polite live region while it runs and the menu, other actions included, takes no other taps, and the sheet closes once it returns. Any other close (Back, scrim, drag-down past its threshold) cancels it at once, so its result is never applied late; a drag that springs back re-enables it. The sheet isn't locked while it runs. Accepted deletion closes the sheet and triggers `onDeleted`; requests and later network failures belong to the activity.

Row inside a card: `thumbnail | column(line 1, line 2)`.

- Line 1: merchant (`rowTitle`, `textPrimary`, single line, ellipsis) … trailing amount (`rowTitle`, proportional figures).
- Line 2 (5dp below): date (`meta`, `textTertiary`) … right-aligned tags beneath the price: the upload-state tag, or for processed receipts the top-spend category `Tag` and optional `TagCount` (see Category tags).
- States:
  - **Processed:** amount in `textPrimary`. The symbol and number use `textPrimary`; the trailing currency code is smaller (12sp) in `textTertiary`. Top-spend category `Tag`, plus `TagCount` when there are more categories. Tappable; opens details.
  - **Processing:** merchant "New receipt", date "Just now", trailing amount replaced by a 52×12 fully round shimmering skeleton, Purple scan-icon tag "Reading receipt…". Not tappable.
  - **Not processed:** merchant "Unknown receipt", amount "—" in `textTertiary`, Orange warning-icon tag "Not processed". Tappable; opens the receipt options sheet (it has no details screen).
- Pressed Processed and Not processed rows show the same feedback as saved Books rows, from the shared `Modifier.listRowPressFeedback` (see ListCard below): the `surfacePressed` fill inset 6dp (`rowPressInset`) with the 14dp `heldRow` shape, no ripple. It is drawn only; row layout, padding and the tap area are unchanged. Cards clip their rows to the card's corners.
- Press and hold (Processed and Not processed rows; Processing rows ignore it): once it's clear the press is a hold (after about 150ms), ease to scale 0.98 while the pressed fill stays. When the long-press fires (the system long-press timeout, about 400–500ms): `HapticFeedbackType.LongPress`, the row springs back to scale 1, and the receipt options sheet opens. Releasing before the timeout is a normal tap. Implement with `Modifier.combinedClickable(onClick, onLongClick, onLongClickLabel = "Receipt options")` so TalkBack offers the action; Not processed rows without a saved receipt use “Scan options”, as failed book scans do.
- Each row has merged semantics, for example "Cedar Hardware, US$23.21, Thursday September 24" or "Unknown receipt, not processed, today 8:14 AM".

## FeedbackSnackbar

Approved October 31, 2026 (design B), replacing `DeletionFeedback`. `FeedbackSnackbar(feedback, onAction, modifier)` is the single app-root snackbar host for every background failure: receipt, scan, book, recipe and import deletion, Add author, Add recipe, a recipe photo, Share recipe and Copy recipe. Activity-owned `Feedback` queues one `FeedbackMessage` per failure after server reconciliation, so messages survive the sheet, overlay or details that started them. Each message waits for the app window to have focus. While another sheet, scanner or app has focus, the host is removed so a message can't expire unseen, and it shows again with a fresh timer when focus returns. Messages use the Material `SnackbarHostState` long duration with `actionLabel` always set (every snackbar has at least its X), so accessibility-aware timeouts allow for controls; the host's polite live region announces it and its dismiss action is exposed. Copy is resolved when drawn, and the collector is keyed only on the queue, host and window, so a queued message is never dropped by a recomposition.

- Card: full width inside `screenMargin`, fill `surface`, shape `card` (20dp), 1dp `outline` ring and an 8dp `shadow` (`snackbarElevation`). Padding 12dp start (`snackbarStart`), 4dp end (`snackbarEnd`, the X's 44dp target supplies the rest) and 12dp vertically (`snackbarVertical`).
- Leading status icon: an 18dp glyph centred in a 36dp round slot (`snackbarIconSlot`), 12dp (`contentGap`) before the text. Deletion: `ic_trash` in `onDangerContainer` on `dangerContainer`. Author, Add recipe, recipe photo, Share recipe and Copy recipe failures: the orange warning triangle (`ic_warning`) in `attention` on `attentionContainer`, or the crossed-out cloud (`ic_offline`) only when the request got no response and the device reports no network with internet capability. A server that doesn't answer is not reported as offline.
- Text: headline in `feedbackTitle` (15/20 Medium) `textPrimary`, detail in `meta` (13/18) `textTertiary`. Both wrap.
- Action (optional): a `TextAction` (below), “Edit” or “Try again”, before the X. At font scale ≥1.3 or narrow widths it moves under the detail, aligned with the text.
- X: an 18dp `ic_close` in `textTertiary` centred in a 44dp target, content description “Dismiss”, Goho press and no ripple.
- Swipe sideways past 96dp (`snackbarDismissDistance`) or flung at 1,000dp/s to dismiss: the card follows the finger and fades with distance, leaves over 180ms (`SNACKBAR_SWIPE_MILLIS`) or springs back (`GohoPhotoMotion.settle`). Swipe state belongs to each message. Remove animations snaps. There is no progress line.
- Placement: `screenMargin` horizontal padding. On section roots the bottom clearance is `navBarBottom + addButton + contentGap`, above Add, or the open book overlay's fixed actions plus `contentGap` when they are taller (Add is hidden under the overlay). Other destinations use `screenMargin`. Respect navigation-bar and keyboard insets.
- Copy:

| Message                           | Icon           | Headline                                      | Detail                                                      | Action                                          |
| --------------------------------- | -------------- | --------------------------------------------- | ----------------------------------------------------------- | ----------------------------------------------- |
| Book, scan or receipt not deleted | Red trash      | We couldn’t delete that book / scan / receipt | Pull to refresh, then give it another go.                   | none                                            |
| Author conflict (409)             | Orange warning | That book’s already here                      | Another book has this title and author.                     | Edit: reopens the form with the rejected name   |
| Author not saved, offline         | Orange offline | We couldn’t save the author                   | Looks like you’re offline. Let’s try again.                 | Try again: resends the same name                |
| Author not saved, other           | Orange warning | We couldn’t save the author                   | A little hiccup on our end. Let’s try again.                | Try again                                       |
| Recipe or import not deleted      | Red trash      | We couldn’t delete that recipe / import       | Pull to refresh, then give it another go.                   | none                                            |
| Recipe link not accepted, offline | Orange offline | We couldn’t add that recipe                   | Looks like you’re offline. Let’s try again.                 | Try again: sends the link again as a new import |
| Recipe link not accepted, other   | Orange warning | We couldn’t add that recipe                   | A little hiccup on our end. Let’s try again.                | Try again                                       |
| Recipe photo not accepted         | Orange warning | We couldn’t add that photo                    | Choose a JPEG, PNG or WebP photo under 20 MB.               | none                                            |
| Recipe photo not sent, offline    | Orange offline | We couldn’t add that photo                    | Looks like you’re offline. Add it again once you’re back.   | none                                            |
| Recipe photo not sent, other      | Orange warning | We couldn’t add that photo                    | A little hiccup on our end. Give it another go.             | none                                            |
| Recipe not shared, gone (404)     | Orange warning | We couldn’t share that recipe                 | It’s no longer saved.                                       | none                                            |
| Recipe not shared, offline        | Orange offline | We couldn’t share that recipe                 | Looks like you’re offline. Share it again once you’re back. | none                                            |
| Recipe not shared, other          | Orange warning | We couldn’t share that recipe                 | A little hiccup on our end. Give it another go.             | none                                            |
| Recipe not copied, gone (404)     | Orange warning | We couldn’t copy that recipe                  | It’s no longer saved.                                       | none                                            |
| Recipe not copied, offline        | Orange offline | We couldn’t copy that recipe                  | Looks like you’re offline. Copy it again once you’re back.  | none                                            |
| Recipe not copied, other          | Orange warning | We couldn’t copy that recipe                  | A little hiccup on our end. Give it another go.             | none                                            |

Failed book scans and receipt uploads share the scan copy. Edit and Try again only act on a book that is still listed without an author and isn't being deleted. A recipe link's Try again sends it again and shows Recipes All at the top. There is no Bram, Undo, success message or automatic retry. Native captures: [conflict, retry and deletion snackbars](../assets/mockups/README.md#add-author-books-rows-and-feedback-snackbar-native-implementation). The native mirror is `assets/compose/FeedbackSnackbar.kt`; `Feedback` is app state rather than a UI component.

## TextAction

A lavender text action: label in `onAccentContainer`, optional leading icon 6dp before it (`textActionIconGap`), 12dp horizontal padding (`textActionHorizontal`) in a 44dp `pill`. Pressed, the pill fills with `accentContainer` and takes the Goho press; no ripple. The overlay's “+ Add author” uses `rowTitle` with an 18dp `ic_plus`; the snackbar's Edit and Try again use the default `buttonSecondarySmall` (15/20 Medium). Mirror: `assets/compose/TextAction.kt`.

## Author field

The Add author form's name field (`AuthorForm.kt`): a single-line `BasicTextField` at least 52dp tall (`buttonHeight`, grows with large text), shape `field` (14dp), fill `background`, a 1dp `outline` ring at rest and a 2dp `accent` ring while focused, 16dp horizontal padding (`fieldHorizontal`), text and placeholder in `input` (16/22). The placeholder “Author’s name” is also the field's accessible label. There is no hint below the field. The keyboard capitalises words, has no autocorrect, and its Done action saves like Save author, which always looks enabled and does nothing while the name is blank.

## Link field

The Add recipe sheet's field (`AddRecipeForm.kt`, [screens.md section 12](screens.md#12-recipes-list-add-from-a-link-details)): the author field's shape, height, padding, `input` text and rings, on `surfaceMuted`, under a visible “Link” label (`meta`, `textSecondary`, 8dp above, `fieldLabelGap`; hidden from accessibility because the field carries the name). Once it has text, the shared `ClearButton` (“Clear link”) ends it. URL keyboard with Done. A link that can't be sent rings it in 2dp `attention` and shows the reason 6dp below (`fieldErrorTop`) in `meta` / `attention`, as a polite live region and the field's semantic error, until the text changes. `recipeLink` in `RecipeText.kt` checks the text.

## ListCard (section) and ListDivider

`ListCard` and `ListCardSegment` are shared by receipt lists, receipt details cards and the Recipes list (Books uses flat uncarded rows directly on `background`).

- Section label above: `section` style, `textTertiary`, inset 4dp inside the screen margin (20dp from the edge), 8dp below.
- Card: `surface`, shape `card` 20, 4dp vertical padding. Edge treatment per theme (see Elevation in `tokens.md`). Rows separated by `divider` lines: `ListDivider(start = dividerStart, end = 0.dp)` defaults to 68dp start to the card edge; flat Books rows pass `bookDividerStart` (86dp) and `textInset` (20dp) so the hairline aligns with the text column on both ends.
- `ListCardSegment(first, last)` is one row's segment of the same card for lazy card lists (Receipts and Recipes), so only visible rows compose: the first segment has the top corners, top padding and dark-mode top highlight, the last the bottom corners and padding, and each later row puts its `ListDivider` at its top, so each row decides its own divider. In light mode each segment casts the whole card's shadow and ring, cut to its own outer edges, so stacked segments show no seams or doubled hairlines. Each row is one `LazyColumn` item keyed by its entry key with a content type; skeleton loading keeps one whole `ListCard`.
- `Modifier.listRowPressFeedback(interaction, held, base = surface, pressed = surfacePressed)` is the shared tap/hold feedback for tappable receipt, recipe and book rows. Pair it with `combinedClickable(interactionSource = interaction, indication = null, …)` and apply it after the clickable and before the row padding. It draws `lerp(base, pressed, press)` inset `rowPressInset` with `heldRow` corners (none under Remove animations, like other Goho presses) and eases to `HOLD_SCALE` while `held`, snapping when animations are disabled. Card rows keep the defaults (`surface` → `surfacePressed`); flat Books rows pass `base = background` and `pressed = surfaceMutedPressed`. Each row keeps its own actions, the 150ms hold timer and the reset when the long press fires.

## Category tags

Categories belong to receipt items. Each `Receipt` from the server has `categories` (each distinct item category once, in order of first appearance) and `items`, each with `amount` and a required `category` of `{ id, name, icon, color }`. Use those keys; do not guess categories from names.

- **Icon:** map the server `icon` key (`Category.iconRes`) to the icon drawable of the same name, `ic_<key>`: `groceries`, `meals`, `shopping`, `home`, `personal_care`, `health`, `transport`, `entertainment` and `other`. Unknown keys use `ic_other`.
- **Colour:** map the server `color` key (`green`, `orange`, `purple`, `brown`, `pink`, `red`, `blue`, `yellow`, `grey`) to the matching `TagColor`. Unknown keys use Grey.
- **Ranking:** sum item amounts per category id using exact decimal arithmetic (`BigDecimal`), including negative adjustments. The top category has the largest sum; break ties by order in `categories`. The current API requires item amounts; if a partial view cannot determine totals, retain `categories` order. Do not show categories for Processing or Not processed rows.

**List row and sheet header** (`ReceiptSummary`): beneath the right-aligned amount, show the top category as a labelled `Tag`. If the receipt has N > 1 categories, follow it 4dp later with `TagCount(count = N - 1)`. The pair keeps the existing 160dp maximum and right alignment in standard rows; stacked layouts use the available width. Reserve room for the count and let the category label wrap. With no categories, omit both tags. The row’s merged description names every category in rank order, for example “Costco Wholesale, $124.24, Sunday October 18, Groceries and Household”.

**`TagCount`:** a label-only neutral chip, “+N”. Grey `TagColor` container and content, `GohoShapes.tag` 4dp corners, minimum height 24dp, 6dp horizontal / 4dp vertical padding, `label` 12/16sp Medium, proportional figures, centred visible glyph bounds. Not tappable and hidden from accessibility, because the row description already lists the categories.

**`CategoryTag`:** the labelled `Tag` for a category, using the same icon and colour mapping and the trimmed, capitalised display name. Book rows use it today; receipt list ranking above remains an approved design.

**`CategoryIcon`:** the category wrapper around the shared icon-only `Tag`, for receipt-details item rows and `CategoryBreakdown` rows. 24×24dp, `GohoShapes.tag` 4dp corners, category `TagColor` container, 14dp icon in its content colour, centred. The size stays fixed at larger font scales. Its content description is the category display name. The item row combines name, category and formatted amount into one localized accessibility announcement, such as “Organic Spinach, Groceries, $4.99”, without duplicate child announcements. Not tappable. Loading uses the same icon tag under the shared block skeleton mask, with placeholder semantics cleared.

**`CategoryBreakdown`:** the Categories card on receipt details, shown whenever the receipt has items. Card treatment like ItemsCard (`surface`, shape `card` 20, theme edge treatment, 4dp vertical padding). One row per category in ranking order; rows have 12dp vertical / 16dp horizontal padding and no dividers.

- Row: `CategoryIcon` (24dp, identical to the item rows), 12dp gap, then a column: name (`listRow` 15/20 weight 500, `textPrimary`) and amount (same style, proportional figures, symbol without code) on one baseline with a 16dp minimum gap; 8dp below, a 3dp share bar with fully rounded ends. Track `divider`; fill the category `TagColor` content colour. For non-negative category sums and a positive item total, width = category sum ÷ sum of all item amounts, excluding receipt-level tax. Use the exact decimal sums from the ranking rule.
- The API requires valid decimal item amounts. Preserve their precision while summing by category ID; round only for display. The card reuses the shared delayed skeleton scope while the receipt loads, with two null rows in the same layout and no placeholder announcements.
- Single category: one row with a full bar when its known total is positive. Keep the card; it names the category for the item icons.
- Accessibility: each row is one merged, non-interactive node, “Groceries, $69.41, 59 percent”. The icon and bar are decorative.
- Static: no bar animation for now. Larger text wraps the name above the amount; the bar stays full width beneath.

Refund and zero-total behaviour: if any category sum is negative or the item total is zero/negative, omit all share bars and percentage announcements in the card. Keep every category and its exact signed amount, sorted by spend. Negative line-item adjustments within a category still contribute to its net amount; shares remain valid when every resulting category sum is non-negative and the item total is positive.

**Details items:** keep receipt order. Each item row becomes `CategoryIcon`, 12dp gap, name, 16dp gap, amount. Keep the name on one line, including at larger font sizes, and ellipsize overflow; its accessibility description retains the full name. Vertically center the category tag, item name and amount within the row at every font size; do not offset the icon from the top. The Total row keeps its existing layout without an icon. Do not group items by category.

## DetailList

- Card like above with 16dp horizontal padding. Rows 47 tall: label (`listRow`, `textSecondary`) left, value (`listRow` weight 500, `textPrimary`, proportional figures) right, dividers between rows. Read-only.
- A value that wasn't read shows "—" in `textTertiary`. Allow rows to grow for wrapped values; stack labels above values on narrow screens or with larger text.

## ItemsCard

The receipt's line items, given the same card treatment as Details so they read as primary content.

- Card like ListCard: `surface`, shape `card` 20, theme edge treatment, 16dp horizontal padding, 2dp top padding.
- Item row: padding 14 top and bottom. Leading 24dp `CategoryIcon`, 12dp gap, then name, 16dp gap, then amount. Name (`listRow` at weight 400, `textPrimary`, one line with ellipsis at every font size). Vertically center the tag, name and amount. Line total on the right (`listValue`, `textPrimary`, proportional figures, no wrapping, currency symbol without a trailing code, always two decimals). Hairline `divider` between item rows, spanning the card's inner width.
- Total row last: separated by a stronger 1dp rule (`textPrimary` at 10% in dark, 12% in light), padding 14 top / 16 bottom. "Total" in 15sp weight 600; amount in 17/22 weight 600, tracking −0.01em, proportional figures, with the currency symbol (no trailing code).
- Each item amount and the card Total use the receipt currency symbol without repeating the code; the code appears once in the details hero.
- If an item has no amount, show "—" in `textTertiary`.

## Money formatting

One formatter for every amount in the app (list rows, hero, items, total):

- Exactly two fraction digits: `minimumFractionDigits = 2`, `maximumFractionDigits = 2`, half-even rounding, grouping separators on ("1,204.50").
- Symbol and amount followed by the smaller subdued currency code: “$46.78 CAD” or “$23.21 USD”. Show this trailing code only in the details hero and receipt-list totals. Other amounts retain the symbol without the code. Unknown codes omit the symbol, and missing amounts show only “—”.
- Item lines: symbol and number ("$3.50"), without a trailing currency code.
- Missing: "—", never "0.00".

## PhotoFrame

- Full width inside the screen margin, shape `card` 20, radial gradient `photoWellCenter` → `photoWellEdge` behind the photo (drawn with `ContentScale.Fit`).
- The loaded photo area is the viewer tap target, with a “View receipt photo” accessibility action and Goho press feedback. Do not draw an expand button. Loading and missing photos have no click action.

## PhotoControlButton

- The close button in the shared `PhotoViewer` (receipt photos and book covers). Its X is the 20dp `ic_close`, also used by the book overlay’s Close.
- Delegates to `IconButton` with variant 2/Grey under the dark Goho theme in both app themes, because it sits on the dark photo well. Uses the shared 44dp circle, charcoal face, grey rim, shadow and 20dp close icon.
- Preserve visual fade, close semantics and the Goho press; no separate photo-button surface.

## Icons

Updated November 28, 2026: every app icon is a [Central Icons](https://iconists.co) SVG in `packages/icons` (round outlined, radius 2, stroke 1.5), generated into `ic_<role>` VectorDrawables. Draw them with `Icon(painterResource(R.drawable.ic_<role>), contentDescription = null, …)`, sized by the caller and tinted by `LocalContentColor` or an explicit `tint`. Don't draw icons with `Canvas` or add hand-made icon drawables; `icons:check` fails on any `ic_*` drawable the manifest doesn't own. To add one, follow `packages/icons/README.md`. Earlier Material Symbols, Lucide and hand-drawn glyphs are historical.

| Role                                                                                                       | Used for                                                                         |
| ---------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------- |
| `back`, `chevron_left`                                                                                     | Receipt details back; closing search. Both mirror in right-to-left layouts.      |
| `close`                                                                                                    | Photo, overlay, snackbar and search-clear X.                                     |
| `more`                                                                                                     | Receipt details overflow.                                                        |
| `search`, `plus`, `trash`, `upload`                                                                        | Search, add (rotating 45° into the Add menu's close), delete and upload actions. |
| `loader`, `warning`                                                                                        | Loading and pull-to-refresh; failures and Not processed.                         |
| `processing`, `offline`                                                                                    | Reading uploads; offline snackbar.                                               |
| `receipt`, `book`, `meals`, `link`, `external_link`, `copy`, `share`                                       | Navigation tabs, Add menu, placeholders and recipe actions.                      |
| `groceries`, `meals`, `shopping`, `home`, `personal_care`, `health`, `transport`, `entertainment`, `other` | Category tags; `home` is also the Home navigation tab.                           |

Natively, delete actions share `ic_trash`: 22dp in the receipt menu's Delete receipt row and 18dp in the book overlay's Delete book button. It takes the current `LocalContentColor`; the receipt row passes `onDangerContainer`.

## PullToRefresh

Keep the loader rotating continuously through the 200ms minimum and the entire bounce-to-zero exit. Stop only when it is invisible or changes to the warning; honour Remove animations.

Use the production `ui/components/PullToRefresh.kt` and the matching `assets/compose/PullToRefresh.kt` reference. Each section supplies its `refreshLabel` and `progressLabel` (“Refresh receipts” / “Refreshing receipts…”, “Refresh books” / “Refreshing books…”); the pull, release and failure cues are shared. The container uses Material 3's `pullToRefresh` nested-scroll modifier for gesture arbitration and draws a Goho indicator. Wrap existing scrollable content; do not introduce a second list layout. Keep the fixed header and floating Add button outside the container. `refreshing` identifies user-initiated work independently of the ordinary loading flag; `failed` supplies its outcome. While pulling, the `ic_loader` icon in `accent` turns one revolution and fades from 40% to full opacity as the pull reaches the threshold, with one threshold haptic (still under Remove animations). It pins and spins during work for a minimum of 200ms, and cross-fades over 240ms to `ic_warning` in `attention` for three seconds on failure. Bounce into view from zero through 108% to 100%. On completion, bounce to 108% then shrink to zero with a fade in place; keep the content gap open until invisible. It reserves space above the content and leaves the header and footer anchored. Background failures do not activate this indicator; disable new pulls while a request is pending. Supply the section's refresh accessibility action for users who cannot perform the gesture.

## SectionScreen, FilterPager and persistent Add button

The same bottom safe-area position is retained during cold starts, loading, empty and error states and across section switches; the scrim covers the window while content and controls respect system bars and display cutouts.

- `SectionScreen(section, onSectionChange, isOpeningScanner, onAddRecipe, onScanBook, onScanReceipt, modifier, titleCount, addAlpha, search, canSearch, content)` in production `ui/main/SectionScreen.kt` (mirrored in `assets/compose/`) is the section root. It owns the background, safe-area insets, `SectionTitle`, the `SectionNavBar`, the Add-menu-open flag, one `AddMenu` and `AddButton`. `Section` is an ordered enum (Home, Receipts, Books, then Recipes) with each title and icon. `titleCount` passes an optional live count to `SectionTitle` (Books passes `bookState.books.size` once loaded without error). The content slot receives `menuOpen` (the Add menu) so the section can pause paging and pull-to-refresh; the shell hides its semantics, the pill's and blocks focus while the menu is open.
- `addAlpha: () -> Float = { 1f }` lets a modal overlay that owns the screen fade the navigation pill and Add without unmounting them. The shell knows nothing about the overlay: `BookOverlayHost` passes the value from its presentation transition through its content slot, and the activity hands it on. The pill and Add each fade as one offscreen layer, so their blur, tint and hairline stay together. At 0, both are also disabled, unfocusable and hidden from accessibility. The Add menu never hides them. Books search fades and shrinks both with the same layer.
- The shell wraps the current section in a `SaveableStateHolder` keyed by section, so each section keeps its scroll positions (and filter page on Receipts/Recipes) while another is shown. Only the visible section is composed; anything that must outlive a switch, such as the thumbnail caches of loaded images, is held by the activity.
- `FilterPager` in `ui/main/FilterPager.kt` (mirrored) is the shared All / Needs attention presentation used by Receipts and Recipes: `ListFilter` tabs, `PullToRefresh` and a two-page `HorizontalPager` with the recovery crossfade and inactive-page semantics. `searching` folds the tabs away (fade and shrink, `SEARCH_FILTERS_*`; none with Remove animations) if a tabbed section ever adds in-place search. `rememberFilterPagerState()` saves the page and tracks which page already gave its settle haptic; `select(page, animate)` moves without a second haptic, as used by the upload reveal. Each section supplies counts, enabling rules, refresh copy and its own page content; there is no universal list.
- `HomeOverview` (`ui/main/HomeOverview.kt`, mirrored) is the Home body: a centred `StatusContent` placeholder clearing `listBottom`, with no data, paging or refresh. `ReceiptOverview`, `BookOverview` and `RecipeOverview` are the other section bodies. Receipts keeps its date sections, row taps and holds, options sheet and upload reveal. `BookOverview` wraps its single flat A–Z list directly in `PullToRefresh` (with `contentGap` top padding) and the error-recovery `AnimatedContent`, without `FilterPager` or cards; it keeps saved-row taps for the book overlay, saved-row holds and Not processed scan taps or holds for `BookOptions`, `deleteEntry`, `addAuthor`, in-place `search`, and `uploadToReveal` scrolling to the top until the accepted scan or its saved book is listed. Keep the screen inset by system bars and display cutouts only: sections have no text input, so they must not reserve IME space left by the launcher during cold start. Do not create per-page or per-section Add buttons or reset a page’s scroll position when changing tabs or sections.

## SectionTitle and SectionNavBar

Native implementation, updated November 28, 2026 (live `count` added for Books); behaviour in `screens.md` sections 7 and 8. `assets/compose/SectionTitle.kt`, `SectionNavBar.kt` and `SectionScreen.kt` mirror the app.

- `SectionTitle(title, modifier, count = null)`: the section name in `screenTitle` as a plain heading, in a row at least `headerHeight` tall. No click action or chevron. When `count` is non-null, it appends a space and the locale-formatted count in `textSecondary` in the same `AnnotatedString` (exact same font size, weight, proportional figures and baseline, one semantic heading).
- `SectionNavItem(label, icon)`: string and drawable resources for one tab. `SectionScreen` supplies one per `Section`, in order.
- `Backdrop`, `rememberBackdrop()`, `Modifier.backdropSource(backdrop)` and `Modifier.frostedGlass(backdrop, shape, colors)` in `ui/components/FrostedGlass.kt` (mirrored): `backdropSource` draws its content as usual while recording it into the backdrop's `GraphicsLayer`. `frostedGlass` draws that layer behind its own content, mapped into its coordinates (including any scale it is drawn with), blurred by a `BlurEffect` of `glassBlur` and clipped to `shape`, then the `glass` tint and a `glassRing` hairline. The backdrop must not contain the glass surface. `SectionScreen` records only the section content, painting `background` inside the recorded layer (after `backdropSource`) so uncarded content blurs opaquely without transparent holes letting sharp pixels beneath bleed through.
- `SectionNavBar(items, selected, onSelect, backdrop, modifier, enabled)`: the floating pill. `navBarHeight` tall, `frostedGlass` in the `navBar` shape, `navBarPadding` inside, icon-only tabs that share the width the caller sets, with `navBarIcon` glyphs. A `navBar`-shaped `glassSelected` highlight sits behind the selected tab and slides with `SHEET_CONTENT_MILLIS` and `emphasizedDecelerate`, snapping with Remove animations; icon tints (`textPrimary` selected, `textSecondary` otherwise) cross the same way. Tabs are `selectable` with `Role.Tab` inside a `selectableGroup`, described by their label, with Goho press feedback and no ripple. Choosing another tab gives a `SegmentTick` and calls `onSelect`; the selected tab does nothing. `enabled = false` drops the tabs' pointer input, so they are unfocusable and touches reach content beneath.
- `SectionScreen` lays out the pill, `navBarAddGap` and Add as one row `navBarBottom` above the system-bar and cutout insets (ignoring the keyboard), `navBarMargin` from each side; the pill fills the width up to the gap before Add. It applies the same reveal layer as Add and, while the Add menu is open, search is open or `addAlpha` is 0, disables the pill and clears its semantics. Section changes go straight to `onSectionChange`.

## AddButton and AddMenu

Native implementation of the October 22 design. `assets/compose/AddButton.kt` and `AddMenu.kt` mirror the app; `SectionScreen.kt` shows the integration.

- `AddButton(open, onClick, backdrop, modifier, enabled)`: one persistent `addButton` (64dp) circle in `frostedGlass` with the shared press feedback, at 40% while disabled. The 36dp `ic_plus` (a 20dp plus) in `textPrimary` rotates 45° when open; its description changes from “Add” to “Close add menu”. It holds the shared 97% scale and 1dp lowering while open.
- `AddMenu(open, actions, onDismiss, modifier)`: a full-window scrim with a right-aligned stack, ending at Add's end edge (`navBarMargin`), of `AddMenuAction(label, icon, onClick)` entries. Labels and drawable icons use resource IDs. Each action uses the sheet fill/ring, a bounded 16dp blur shadow with a 4dp downward offset and the secondary shadow opacity, a 20dp icon, wrapping `rowTitle` text and a minimum 52dp height. Actions are supplied top to bottom.
- `SectionScreen` supplies Add recipe (utensils), Scan book, then Scan receipt, on every section. Each dismisses the menu first. Add recipe calls `onAddRecipe`, and the activity opens the Add recipe sheet without changing the section; the scans open the same scanner with their `ScanKind`; the activity keeps that kind for the result and its upload. A successful receipt upload selects Receipts and reveals the new row at the top of All; a successful cover upload selects Books and reveals the accepted scan at the top of All. See `ScanPreviewScreen.kt` and [screens.md section 4](screens.md#4-scan-preview).
- Back, the scrim and the close button dismiss. Focus enters the first action and returns to Add. Underlying section semantics are hidden while open; paging and pull-to-refresh are disabled. Outgoing actions lose their semantics and clicks immediately.
- Actions rise 8dp, fade and spring from 0.92 scale (damping 0.6, stiffness 450), staggered 45ms from the button upwards. Closing fades and shrinks each action over 140ms, staggered 45ms from top to bottom. The screen overlay fades linearly over 240ms in / 180ms out, with opacity read during drawing so the fade does not recompose the action stack. The icon keeps 180ms in / 140ms out. Opening Add gives a ContextClick haptic; each action starts with a lighter SegmentTick at 45ms and 90ms after opening. Closing cancels pending entry ticks; restoring an already-open menu does not replay them. The button stays mounted. Remove animations skips entry ticks and snaps the menu and icon with no rise or rotation. Each action composites its face and shadow together in an offscreen layer with 32dp outsets. The bounded drop shadow fades out inside the scroll viewport padding, avoiding the hard rectangular edge below the menu produced by position-dependent elevation shadows. Extra drawing space preserves the 16dp gap above Add.
- Insets use system bars and display cutouts, never the outgoing keyboard. The button remains 16dp (`navBarMargin`) from the end and 12dp (`navBarBottom`) above the bottom safe area. Labels can wrap at large text sizes, and the menu can scroll on short screens.
- Icons are `ic_receipt`, `ic_book` and `ic_meals` from `packages/icons`. The native theme exposes `sheetRing` (white 5% dark / `#26233A` 4% light); other dimensions and durations are in the matching `Spacing.kt` and `Motion.kt` snapshots.

## BookRow and BookCover

Books rows in `ui/main/BookRow.kt` around the display-only `BookSummary` in `ui/main/BookSummary.kt` (both mirrored, with the generated cover in `ui/components/GeneratedBookCover.kt`), rendered directly on the page `background` (no card surface or edges): each row is a `LazyColumn` item in a `Column` with a `ListDivider(bookDividerStart, textInset)` at the top of every row after the first. `BookListEntry` is either `Saved(book)` or `Scan(uploadId, failed, uploadedAt)`; `bookListEntries` lists queued, processing and failed scans first in server order (newest first), then saved books A–Z by title: a `java.text.Collator` for the app locale at `SECONDARY` strength, so case is ignored but accents still order. The stable sort keeps server order (newest first) for equal titles. `BookOverview` passes its configuration locale and includes it in the `remember` keys. There is no sort control or saved preference. Succeeded scans are represented by their book, which several scans can share. Saved rows key by book ID and scans by upload ID.

- Row: `BookCover` | 14dp (`bookCoverToText`) | column(title, metadata), plus for scans | 16dp (`textToTag`) | upload tag, with `20dp` (`textInset`) horizontal padding, `9dp` (`bookRowVertical`) vertical padding, `72dp` minimum height and merged semantics. Saved rows open the book overlay on tap, with flat-row press feedback (`listRowPressFeedback(interaction, held, base = background, pressed = surfaceMutedPressed)`, no ripple) and a click action. The fill is drawn inset 6dp (`rowPressInset`) from each row edge with the 14dp `heldRow` shape; it doesn't change the row's layout or tap area. Press and hold opens `BookOptions`, as receipt rows do: after about 150ms the row eases to scale 0.98 while the pressed fill stays; when the long press fires, `combinedClickable` gives its single LongPress haptic, the row springs back and the sheet opens. TalkBack offers the “Book options” long-click action. Focus returns to the row when the overlay or sheet closes, unless the row is leaving. Not processed scan rows open `BookOptions` with Delete scan on a tap or hold, with the same pressed fill and a “Scan options” long-click action. Queued, processing and skeleton rows have no tap, hold or options.
- `BookSummary` owns the cover, title, metadata and scan tag for rows and the options-sheet header, which is display-only; `BookRow` owns tap/hold feedback, focus and row padding. Only rows lift their cover into the book overlay; the sheet header draws the same cover without a shared-transition key.
- Removal begins on accepted deletion, before its network response. Each Books row is its own lazy item, and a removed row fades out in place while the rows below slide up through `listRowMotion` (`RemovingEntries.kt`: `animateItem` with no fade-in by default, `SHEET_CONTENT_MILLIS` placement and fade-out; none with Remove animations). Rows that move or arrive above others slide too; new rows appear in place. Its `fadeIn` option fades rows in over the same 280ms; Books uses it for rows its search filter brings back and for the count line. A fading row has no click or hold action (its `leaving` check reads the current entries) and doesn't take back focus, and a book deleted from the overlay keeps its cover slot empty, so nothing flies back into it. `rememberEmptyShown` holds the empty state until the last row has faded. Books starts with a header-fade-high spacer item rather than top content padding, so a row arriving first while the list is at the top shows instead of landing above it.
- Title: `rowTitle`, wrapping freely (`Int.MAX_VALUE` lines) for saved books so long titles stay readable; one line with ellipsis for scan labels (“New book”, “Unknown book”) and skeleton rows; `textPrimary` for saved books, `textSecondary` for scans.
- Metadata (`meta`, `textTertiary`): author, or “author · reading level” when one is set. Rows show the author alone, without the reading level (`showReadingLevel = false`), or a display-only “—” in the same style for a saved book without an author, on one line with an ellipsis at every font size and width (accessibility still reads the full author); the sheet header shows the author or the same “—”, followed by “· reading level” when one is set (“— · Ages 3–5”), staying on one line unless `expanded`. A processing scan shows a shimmering 12dp pill in the metadata line. A failed scan shows its upload time like receipt rows (“Today, 8:14 AM”, otherwise “Yesterday” or a short weekday date), wrapping only when `expanded`.
- Tag: none for saved books or skeleton rows (category tags removed October 31, 2026; the overlay keeps `CategoryTag`); `BookUploadTag` for scans. Standard rows cap it at 160dp and anchor it to the bottom end of the row, aligned with the cover’s bottom edge, while the cover and text stay vertically centred; the wider 16dp gap makes the metadata truncate before it. At font scale ≥1.3 or narrow widths the tag moves under the metadata, end-aligned, and metadata may wrap.
- `BookCover`: 52×58dp (`coverWidth` × `coverHeight`) slot centred for art, with quiet inset dividers starting at 86dp (`bookDividerStart` = `textInset` + `coverWidth` + `bookCoverToText`) and ending at 20dp (`textInset`). Receipt thumbnails keep 40×48dp and the 68dp divider. Covers load through the shared `ThumbnailCache` only when the book `hasImage` and the cover is on screen. Real photo covers compute their own exact aspect-ratio dimensions inside the 52×58dp slot (`width = minOf(coverWidth, coverHeight * ratio)`, `height = width / ratio`), containing the whole image uncropped (portrait, square and landscape alike), with `thumb` (8dp) corners and a 1dp `outline` border directly on the actual image rather than on a letterboxed frame; `LiftableBookCover` attaches `sharedBounds` to that actual image so the cover lifts from its real geometry into `BookOverlay`. Saved books without a cover, or whose cover fails to load, show the small generated cover (`GeneratedBookCover` with `BookCoverSize.Small`, 52×58dp) and failed loads are requested again when the row next needs them; until the first load finishes, the row shows the neutral book placeholder so a photo doesn't flash the generated cover. The cache keeps only loaded images, so they survive section switches. Generated cover (approved October 22, 2026, the small version of the book details cloth cover in section 9): the same cloth colour and 8dp corners with a 1dp inset ring, a 3dp spine in the cloth mixed 28% toward black, and the title and author as marks in the cover text colour: two 3dp rounded bars 8dp from the start (8dp from the top to 6dp from the end, and 14dp from the top to 12dp from the end), plus a 14×2dp bar 7dp from the bottom at 85%. No readable text at this size; it is decorative and the row announces the book. Scan placeholders fill the 52×58dp slot with decorative 20dp icons: a lavender scan mark on `accentContainer` while processing, and an orange book on `attentionContainer` with an 8dp attention dot inset 6dp from the bottom end for failures.
- Loading: four null rows inside `SkeletonScope` directly on the background with inset dividers gated by `skeletonContainer` and one “Loading books…” polite progress description.

## RecipeRow and recipe details

Recipes ([screens.md section 12](screens.md#12-recipes-list-add-from-a-link-details)), implemented November 2026 in `ui/main/RecipeOverview.kt`, `RecipeDetailScreen.kt`, `RecipeOptions.kt` and `AddRecipeForm.kt` (all mirrored), with data in `RecipeListController` and `RecipeListModel.kt`, and wording and link checks from `RecipeText.kt`.

- `RecipeListEntry` is `Saved(recipe)`, `Import(uploadId, url, failed, failure)` or `Adding(attempt, url)`, a link still being sent, keyed by a local attempt number rather than a server ID. `RecipeOverview` puts `RecipeListController.adding` (newest first) above `recipeListEntries`, which lists queued, processing and failed imports first in server order (newest first), then saved recipes in server order, which is already A–Z by title ignoring case, newest first among equal titles. Succeeded imports are shown only as their recipe.
- `RecipeRow` wraps `RecipeEntrySummary`, which is also the display-only `RecipeOptions` header: rows drawn as one card of `ListCardSegment`s, `ListDivider` at the standard 68dp. A 40dp square `recipeThumb` (`thumb` shape, 1dp `outline`), 12dp gap, then the one-line title in `rowTitle` / `textPrimary` and either the meta line (`meta`, `textTertiary`, one line: the total time only, “25 min”, or no line when it's unknown) or the import's tag. Saved recipes show their photo once visible (the shared `ThumbnailCache`, fetched only when `hasImage`; a photo already in the cache shows from the row's first frame, and only a photo still to load watches whether the row is on screen, as receipt thumbnails do), the plain `surfaceMuted` fill while it loads, and a 20dp `ic_meals` in `textSecondary` without one or when it fails. Imports and links being sent show the domain as the title and a 20dp `ic_link`: `onAccentContainer` on `accentContainer` while reading, `attention` on `attentionContainer` when failed. Saved rows open details on a tap and `RecipeOptions` on a hold (“Recipe options” long-click action); failed imports open it on a tap or hold (“Import options”), with `listRowPressFeedback`, the 150ms hold scale and one long-press haptic, and focus returns to the row when the sheet closes. Unfinished imports and links being sent have no click, hold, press feedback or button semantics. A null entry keeps the layout for the skeleton.
- `RecipeOverview(…, adding, deleteEntry, reveal, onRevealed)` holds a snapshot of the held entry until its sheet closes and disables paging and pull-to-refresh meanwhile. Removed rows fade out while the rows below slide up (`listRowMotion`), except a link being sent, which leaves at once as its import replaces it in place. `reveal` selects All and scrolls it to the top once, as after Add recipe, and is consumed.
- `RecipeOptions(entry, thumbnails, onDelete, onDismiss, onDeleted, onShare, onCopy)` supplies the recipe or import copy to `OptionsSheet`; details pass the loaded recipe as a `Saved` entry and leave in `onDeleted`. A non-null `onShare` adds Share recipe (22dp `ic_share`) and a non-null `onCopy` Copy recipe as the sheet's `OptionsAction`s, in that order, for saved recipes only. `RecipeOverview` and `RecipeDetailScreen` both take `shareRecipe: suspend (recipeId, title) -> Unit`, which reaches the activity's `shareRecipe`: `RecipeListController.loadPdf` streams `GET /recipes/{recipeId}` with `Accept: application/pdf` (the hand-written `RecipePdfApi` in `RecipePdf.kt`; the generated client asks for JSON only) into its own folder in the cache's `recipe-pdfs/`, emptied first, under the `Content-Disposition` file name (`recipePdfFileName`, falling back to the title), and the activity sends it through `FileProvider` (`${applicationId}.files`, `res/xml/file_paths.xml`) in an `ACTION_SEND` chooser, with the file's URI also as the intent's `ClipData` so the chooser can preview it. `RecipeOverview` takes `copyRecipe: suspend (recipeId) -> Unit`, and `RecipeDetailScreen` `copyRecipe: suspend (Recipe) -> Unit` with the recipe it has loaded; both reach the activity's one `copyRecipe(recipeId, loaded)`, which fetches through `RecipeListController.load` only without a loaded recipe and writes `recipePlainText(recipe, resources)` (`RecipeText.kt`) through `ClipboardManager`.
- `RecipeUploadTag(processing, failed)`: the shared upload tag, Purple shimmering “Reading recipe…” or Orange with the failure's short label (`recipeFailureLabel`).
- `NoRecipesState`: `StatusContent` without an illustration.
- `StepText`: one `Text` per step in `step` / `textPrimary`, so the paragraph reads, wraps and scales as written. Each ingredient mark is an `ingredientMark` (SemiBold) span with no fill, padding or placeholder, like the amounts in `IngredientRow`. The November 14, 2026 lavender-pill marks (narrow no-break-space pads and a per-line `accentContainer` fill drawn from the `TextLayoutResult`) were superseded on November 16, 2026 at the user's request.
