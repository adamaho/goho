# Mockups

## Receipt search (native implementation)

December 2026: Receipts search filters the flat Receipts list in place by saved store name, exactly as Books and Recipes search do, keeping the day and week headings over the matches ([screens.md section 1](../../references/screens.md#1-receipts-list)). Goho Dev on a Pixel 9 API 36 emulator, 720×1600px, dark mode, using disposable sample receipts.

- [Results](receipt-search-native/results-dark.png): “North Star” matches two saved store names under “2 receipts”, newest first under their Today and November headings, with the field focused, the keyboard open and the navigation pill and Add hidden.
- [No matches](receipt-search-native/no-matches-dark.png): the magnifying-glass Bram with “No receipts match “Harborview””, “Search looks at store names.” and Clear search.

## Flat Receipts list (native implementation)

December 2026, at the user's request: Receipts uses the same `FlatList`, `FlatListRow` and `FlatListDivider` as Books and Recipes, directly on the page background, with the saved-receipt count beside the title and no All / Needs attention tabs, pager or day cards. Failed scans lead, then queued and processing scans, both newest first with no heading; saved receipts follow newest first under the existing day and week headings ([screens.md section 1](../../references/screens.md#1-receipts-list)). It supersedes the receipt pager, card-row and Needs attention captures below, which remain historical.

Goho Dev on a Pixel 9 API 36 emulator, 720×1600px at 280dpi, en-US (weeks start on Sunday), Saturday, December 5, 2026, using ten disposable sample receipts and fictional scans on a throwaway local server.

- [Light](flat-receipts-native/light.png) and [dark](flat-receipts-native/dark.png): “Receipts 9” after one saved receipt was deleted, a failed scan and a processing scan with no heading, then Today, Yesterday, Earlier this week and Last week.
- [Large text, dark](flat-receipts-native/large-text-dark.png): 1.5× font scale; amounts and tags stack on the right without squeezing the date.
- [Initial loading](flat-receipts-native/loading-light.png): the masked heading and four skeleton rows with dividers; the title has no count yet.
- [Upload reveal](flat-receipts-native/upload-reveal.png): with fourteen failed scans above it, the new “Just now” processing row shows just below the header instead of the very top. A temporary, uncommitted debug hook started the reveal, because the document scanner can't run on the emulator.

## Recipe step sections (native implementation)

Pixel 9 API 36 emulator, light mode. Both captures show the Steps area of the same seeded recipe, _Chickpea Salad with Lemon Vinaigrette_.

| [Before](recipe-step-sections/before.png): one list numbered 1–3 | [After](recipe-step-sections/after.png): Vinaigrette and Salad each start at 1 |
| ---------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| ![Three numbered steps](recipe-step-sections/before.png)         | ![One vinaigrette step and two salad steps](recipe-step-sections/after.png)    |

## Recipe Index (native implementation)

December 2026, approved from the revised “Recipe Index” mockup (no title wrapping): Recipes is one single-column flat list directly on the page background, built from the same `FlatList`, `FlatListRow` and `FlatListDivider` as Books, with the saved-recipe count beside the title, failed imports first with no heading, reading rows with a neutral shimmering square, then saved recipes A–Z with a 58dp rounded square photo on the left and a one-line ellipsized title on the right, the total time below only when known ([screens.md section 12](../../references/screens.md#12-recipes-list-add-from-a-link-details)). It supersedes the gallery captures below and the All / Needs attention tabs and card rows in `recipes-list-light.png` and `recipes-reading-light.png`.

- [Light](recipe-list-native/light.png) and [dark](recipe-list-native/dark.png): native Pixel 9 emulator captures with a failed import, a reading row, and seven sample recipes. The single-line names are centered beside the photos when no total time is available.

## Recipe search (native implementation)

December 2026: Recipes search filters the Recipe Index in place by saved-recipe title, exactly as Books search does ([screens.md section 12](../../references/screens.md#12-recipes-list-add-from-a-link-details)). Goho Dev on a Pixel 9 API 36 emulator, 720×1600px, dark mode, using sample recipes.

- [Results](recipe-search-native/results-dark.png): “PANCAKE” matches two saved titles regardless of case, in A–Z order under “2 recipes”, with the field focused and the navigation pill and Add hidden.
- [No matches](recipe-search-native/no-matches-dark.png): the magnifying-glass Bram with “No recipes match “saffron””, “Search looks at recipe titles.” and Clear search.

## Recipe gallery (native implementation, historical)

Superseded by the [Recipe Index](#recipe-index-native-implementation) the same month. December 2026: Recipes was briefly one two-column gallery directly on the page background, with the saved-recipe count beside the title, compact failed-import rows first, reading tiles leading the gallery, then saved recipes A–Z.

- [Light](recipe-gallery-native/light.png) and [dark](recipe-gallery-native/dark.png) (historical): native Pixel 9 emulator captures with seven sample recipes, one failed import above the gallery and one reading tile beside the first saved recipe.

## Flat Books list (native implementation)

Goho Dev on a Pixel 9 API 36 emulator, 720×1600px at 280dpi, using ten disposable sample books. Earlier captures on this page show the previous Books card and filter tabs.

- [Light](flat-books-native/light.png) and [dark](flat-books-native/dark.png): the saved-book count sits beside the title; rounded portrait and landscape covers, a generated cover and a wrapped long title appear in the same list.
- [After pulling to refresh](flat-books-native/scans.png): one failed scan and one processing scan appear before the ten saved books. The heading still reads “Books 10”.

## Recipes (November 8, 2026, approved design)

Design renders from the Goho art-boards canvas (“Recipes”) at 296dp width and 2×, light unless named dark. They are design references, not native captures (Recipes, including Add recipe and deletion, is now built natively); recipes, sites and times are sample data, and the food photo is a placeholder (the board's review photo isn't committed). The [section 12 spec](../../references/screens.md#12-recipes-list-add-from-a-link-details) wins where they differ.

- `recipes-list-light.png` (historical, superseded by the [Recipe Index](#recipe-index-native-implementation)): Recipes All, rows with photo placeholders, title and “time · site”, A–Z.
- `recipes-add-menu-light.png`: the shared Add menu with Add recipe above Scan book and Scan receipt.
- `recipes-add-link-sheet-light.png`: the paste-a-link sheet.
- `recipes-reading-light.png` (historical, superseded by the [Recipe Index](#recipe-index-native-implementation)): a link reading inline at the top of All, a failed “No recipe found” row, and the plain-text Needs attention count.
- `recipe-details-light.png`, `recipe-details-dark.png`: details with the photo hero, sheet, stat row, Ingredients, Steps with inline ingredient marks (historical mono pill marks; since November 16, 2026 marks are SemiBold `textPrimary` text with no fill), and Details.
- `recipe-details-no-photo-light.png`: the no-photo hero, with only the stats the page gives.

Recipes is now implemented natively: the Recipe Index list (December 2026) and details, Add recipe with its link sheet and optimistic “Reading recipe…” row, Delete recipe and Delete import, Copy recipe (November 15, 2026) and Share recipe (November 17, 2026; no render or capture shows either, so the renders' Recipe options menus are historical), and Add recipe photo (November 12, 2026), whose round plus replaces the utensils mark in `recipe-details-no-photo-light.png`, which is kept unchanged as a historical reference. Native captures cover the [Recipe Index](#recipe-index-native-implementation) and the [Steps area of recipe details](#recipe-step-sections-native-implementation); captures of the rest of details, Add recipe and the options sheets are pending. The add-link sheet render also differs from the native sheet: the native field shows a reason below it when a link can't be sent, which the render doesn't show. The renders' “No recipe found” tag is superseded by the two-word failure labels in [screens.md section 12](../../references/screens.md#12-recipes-list-add-from-a-link-details) (“No recipe” for a page without one), and their tinted list placeholders by the neutral utensils; the list itself is now the Recipe Index.

Updated renders are pending for the [accepted November 11, 2026 clarifications](../../references/screens.md#12-recipes-list-add-from-a-link-details); these renders are kept unchanged and the spec wins. Where they differ: the stat row shows Total only, ingredient names keep their full wording with no tertiary prep note (“2 cloves garlic, minced”), amounts in words read “salt (to taste)”, and empty Recipes is text-only.

## Add author, Books rows and feedback snackbar (native implementation)

October 31, 2026: unedited Goho Dev captures from the Pixel 9 API 36 emulator at 280dpi, using an isolated disposable real backend and database with sample books only; no production or family records. Captures are 720×1600px at standard text size unless noted. They were taken from three candidate builds of the same change; each later build left the parts shown in earlier captures unchanged, so all of them show the current behavior.

Current build (`4cc12f6`):

- [Books list, light](add-author-native/list-light.png): saved rows show the author alone or a display-only “—”, with no reading level or category tag; the generated covers keep the category colour.
- [Hold menu, light](add-author-native/hold-menu-light.png): a book without an author; the header shows “— · Ages 3–5” with no category tag, and the menu lists Add author above Delete book.
- [Add author form, light](add-author-native/author-form-light.png): the same sheet swapped in place to the form: “Author’s name” unfocused with the keyboard closed, no hint, an enabled Save author and Cancel.
- [Books loading, light](add-author-native/books-loading-light.png): the four loading rows mask the real cover, title and author line, with no tag mask; captured while a local proxy delayed each real list response by 4s.
- [Books loading first frames](add-author-native/books-loading-first-frames.png): a cropped, scaled filmstrip from a 30fps screen recording of the same delayed cold start. Labels are video times, not request-relative: no card at frames 139 and 141 (4.600s, 4.667s), then the card, dividers and masks appear together in frame 142 (4.700s) and shimmer in 145 (4.800s).

`9f42df4` (book overlay, Add author form and deletion feedback unchanged since):

- [Overlay Add author, light](add-author-native/overlay-add-author-light.png): “+ Add author · Ages 3–5” with equal 12dp gaps around the dot, and the category tag kept in the overlay.
- [Add author form, large dark](add-author-native/author-form-large-dark.png): 2× text; the header title ellipsizes and the actions stay full width.
- [Add author form, compact with keyboard](add-author-native/author-form-compact-keyboard-dark.png): 560×1120px at 2× text, after tapping the field: the sheet sits above the keyboard and scrolls so Save author and Cancel stay reachable.
- [Scan deletion failure, light](add-author-native/delete-scan-failure-light.png): a controlled storage failure rolls back a failed scan's deletion and shows the red-trash snackbar with only the X.

`a46cfdb` (snackbar and Books rows unchanged since):

- [Conflict snackbar, light](add-author-native/conflict-snackbar-light.png): a real 409 rolls the author back and offers Edit, which reopened the form with the rejected name and the keyboard closed.
- [Retry snackbar, dark](add-author-native/retry-snackbar-dark.png): an unreachable local server gives the generic “A little hiccup on our end. Let’s try again.” with Try again, not the offline copy, because the device still had a network.

Manual checks on the emulator covered: both entry points opening the form without autofocus, tapping the field to show the keyboard, Cancel, a blank Save that keeps the sheet open, the optimistic author and generated cover while a 15-second database lock held the save (which then timed out and rolled back), a real 409 with Edit, a saved author found by search, Try again succeeding after the server was reachable again, the scan deletion failure followed by a successful retry, light and dark, 2× text and a compact 320×640dp screen. Not checked manually: TalkBack speech, haptics, the offline message on a device without a network, and receipt deletion; an independent code review covered the shared routing. Pending saves aren't kept across a process restart.

## Book search motion (October 25, 2026, approved design)

Filmstrips of the approved shared-axis motion for opening and closing book search ([section 10](../../references/screens.md#10-book-search)), captured from the canvas prototype (option C) at 2×, cropped to the header and the top of the list. They are design references, not native captures, and the spec's timings win (the prototype staggers Close search and the field by 30ms; natively they move together). `book-search-motion-open-light.png` and `-dark.png` show 0, 100, 200, 300 and 450ms after tapping Search; `book-search-motion-close-light.png` and `-dark.png` show 0, 100, 200 and 400ms after Close search.

## Book search (October 25, 2026, approved design)

Design renders from the Goho brand canvas (“Book search”) at 360dp width and 2× (720×1480px), in light and dark. They are design references, not native captures; books and covers are sample data and the keyboard is a schematic stand-in. The [section 10 spec](../../references/screens.md#10-book-search) wins where they differ. Book search is implemented natively; these renders remain the design reference.

- `book-search-idle-*.png`: Books with the round search button at the end of the title row.
- `book-search-open-*.png`: search entered, the focused field with every saved book A–Z and the keyboard up; filters and Add stepped aside.
- `book-search-typing-*.png`, `book-search-results-*.png`: results narrowing for “dav” (author matches, no highlighting), with the keyboard up and then dismissed.
- `book-search-no-matches-*.png`: the magnifying-glass Bram, “No books match “octo”” and the small variant 2/Grey Clear search button.

## Book search (native implementation)

See [native captures and provenance](book-search-native/README.md) for the actual light/dark search header, saved-book results, no-matches Bram and compact 2×-text state. These use synthetic data in the ordinary development app.

## Shared list press feedback (October 24, 2026)

[Receipt press, light](shared-row-feedback-native/receipt-pressed-light.png) and [Receipt press, dark](shared-row-feedback-native/receipt-pressed-dark.png) are unedited Goho Dev captures on the Pixel 9 API 36 emulator at 720×1600px and 280dpi, using the existing synthetic development receipts over Tailscale. Both show the inset rounded fill with card surface visible around the row. The existing [book press capture](book-list-options-native/pressed-light.png) remains current: its drawing and hold animation moved unchanged into `Modifier.listRowPressFeedback`, now used by both lists.

Manual checks confirmed receipt taps open details, holds open the options sheet, and Back dismisses the sheet without changing data. Android build, lint and Kotlin formatting passed; an independent Claude Opus 5.5 source review found no blockers. Physical haptics and TalkBack execution were not exercised. No Android tests or harnesses were added.

## Launcher icons

The current family icon sources and Android resources are documented in the [launcher guide](../../references/launcher-icons.md). Its generator writes a colour and themed review sheet to ignored `.data/launcher-preview/launcher-icons.png`. Launcher preview sheets, exports, and unused candidates are not committed. The [character guide](../../references/characters.md) links the preserved individual and family PNG masters.

## Book scanning (native preview)

October 24, 2026: unedited captures from the Goho Dev APK's existing Compose preview tooling on the Pixel 9 API 36 emulator, at 720×1600px and 280dpi. They render the production shared `ScanPreviewScreen` with a synthetic cover; they are preview-layout evidence, not captures of a completed scanner or network upload. The ready book action is **Upload**, as requested.

- [Ready, light](book-scanning-native/preview-light.png) and [Ready, dark](book-scanning-native/preview-dark.png): New book, the cover photo, Upload and Cancel.
- [Ready, large dark](book-scanning-native/preview-large-dark.png): the same controls at 1.5× system text size.
- [Uploading, light](book-scanning-native/uploading-light.png): Uploading cover… with the shared tag, disabled Uploading… and Cancel actions; Back stays on the preview. This state was selected through the existing preview's local callback.

The ordinary app's Scan book action reached Google's document-scanner activity, but this emulator could not download its scanner module (Play Store/Phonesky unavailable). Full native capture/result delivery, upload retry and accepted-upload navigation remain unverified on a compatible device. Separately, two disposable JPEG covers sent to an isolated real backend returned 202, completed processing and matched one saved book. That checks the existing server contract, not the Android upload path. Android build, lint and Kotlin formatting passed; no automated Android tests or harnesses were added or run.

`assets/compose/ScanPreviewScreen.kt`, `BookOverview.kt` and `SectionScreen.kt` mirror the native sources. See [Scan preview](../../references/screens.md#4-scan-preview) for the implemented flow and copy.

## Book overlay, lifted book (October 22, 2026, approved design)

Design renders from the Goho brand canvas (“Book overlay (lifted book)”) at 360dp width and 2× (720×1480px). The [section 9 spec](../../references/screens.md#9-book-overlay-lifted-book) wins where they differ. Books and covers are illustrative sample data. `assets/compose/BookOverlay.kt`, `BookOverlayFooter.kt` and `GeneratedBookCover.kt` mirror the native implementation, including the Delete book states. These renders are design references, not native captures.

- `book-overlay-pressed-light.png`, `book-overlay-flight-light.png`, `book-overlay-light.png`: tap, the cover mid-flight from the row over the frosting list, and the lifted book with a generated cloth cover (also in `book-overlay-delete-error-dark.png`).
- `book-overlay-dark.png`, `book-overlay-flight-dark.png`: a photo cover lifted and mid-flight on the dark palette.
- `book-overlay-dismiss-dark.png`: swipe down to close, with the cover shrinking and the text fading.
- `book-overlay-confirm-light.png`: Delete book confirmation in place. `book-overlay-delete-error-dark.png` is historical: network failures now use app-level feedback after the overlay has closed (October 26 optimistic deletion).
- `books-generated-covers-light.png`, `books-generated-covers-dark.png`: the Books list with the small generated cover for books without a cover image, in each category colour, beside an illustrative real cover.

## Book deletion (native implementation)

October 24, 2026: unedited captures from the built Goho Dev APK on the Pixel 9 API 36 emulator. The app used an isolated disposable backend and database with sample books; no production or shared development records were changed. Standard captures are 1080×2424px at 420dpi; the compact capture is 840×1680px (320×640dp) at 2× font scale. These record the October 24 deletion flow and replace the design renders above as evidence of the native controls at that time. The pending-request lock and inline network-failure states are historical: October 26 optimistic deletion closes the overlay on acceptance and reports later failures at the app root. Current behavior and its manual verification are documented in [Optimistic deletion](#optimistic-deletion-native-implementation) below; these older captures do not establish that validation.

- [Delete, light](book-deletion-native/delete-light.png) and [Delete, dark](book-deletion-native/delete-dark.png): generated and photo covers with the shared variant 2/Grey action. Add and its shadow fade away beneath the overlay, removing the purple patch behind the footer without changing the shared button shadow.
- [Confirmation, dark](book-deletion-native/confirmation-dark.png): variant 1/Red Delete book and variant 2/Grey Cancel, with no extra heading.
- [Failure, dark](book-deletion-native/failure-dark.png), historical: inline retry message after a controlled storage failure; the book remains present.
- [Deleting, light](book-deletion-native/deleting-light.png), historical: the pending label and disabled actions while the real delete request waits for a temporary database lock.
- [Last book deleted, light](book-deletion-native/last-book-deleted-light.png): All 0 and the existing book-holding Bram after the last saved row leaves.
- [Confirmation, compact dark](book-deletion-native/confirmation-large-dark.png): 2× text on a 320×640dp screen. Close and the confirmation actions remain fixed while the cover, title, author and tag can scroll above the footer.

The October 24 manual checks covered generated and photo covers, both themes, photo viewing, cancellation, failure and successful retry. In that historical behavior, while deletion was pending, Back, Close, frost taps, swipe-down, Cancel and repeated Delete taps could not dismiss or duplicate the action. Success removed only the selected book and its linked scan and cover; deleting the last book showed Bram. Captured motion frames confirmed that the cover fades in place without a return flight, and Add returns after the footer leaves. Android build, lint and Kotlin formatting passed; an independent Claude Opus 5.5 source review approved the implementation. No automated Android tests or harnesses were added or run.

Native source mirrors: `BookOverlay.kt`, `BookOverlayFooter.kt`, `BookOverview.kt`, `SectionScreen.kt`, `ActionButton.kt` and `Spacing.kt` in `assets/compose/`. The [overlay spec](../../references/screens.md#9-book-overlay-lifted-book) remains the behavior reference.

## Optimistic deletion (native implementation)

October 26, 2026: unedited Goho Dev captures from the Pixel 9 API 36 emulator at 720×1600px. Text is at the standard size except the receipt failure capture, which uses 1.5× font scale. The app used an isolated disposable real backend and database with sample books, receipts and scans. These supersede the historical network-wait and inline network-error states above; confirmation remains unchanged.

- [Book pending, light](native-optimistic-deletion/book-pending-light.png): the overlay has closed and the book and its count are removed while a 15-second database lock delays DELETE.
- [Book failure, light](native-optimistic-deletion/book-failure-light.png): the row and cover return after failure, with the historical `DeletionFeedback` (one sentence and a Dismiss button) above Add.
- [Book failure, dark](native-optimistic-deletion/book-failure-dark.png): the same feedback remains available after another options sheet has hidden the app window for more than ten seconds.
- [Receipt pending, dark](native-optimistic-deletion/receipt-pending-dark.png): confirmation from receipt details has returned to the updated list while an eight-second database lock delays DELETE.
- [Receipt failure, large dark](native-optimistic-deletion/receipt-failure-large-dark.png): a real storage 500 rolls deletion back; the receipt returns and the feedback and Dismiss action remain readable at 1.5× text.

Manual checks also covered successful retry through a book’s hold-options sheet and deleting a failed receipt scan, which updated both All and Needs attention counts. After restoring the receipt fixture’s file, retry through its hold-options sheet succeeded and showed All 0 and “No receipts yet” at 1.5× text. A pending refresh was attempted, but the delayed-response proxy exceeded the client timeout, so this session did not establish the stale-GET race behavior. No animation recording was captured. Android assembly, lint and formatting passed; no automated Android tests or harnesses were added or run.

The feedback in these captures is historical: on October 31, 2026 the icon-led `FeedbackSnackbar` replaced `DeletionFeedback` with new copy; the rollback and reconciliation shown are unchanged. Current behavior: [shared deletion flow](../../references/screens.md#5-receipt-and-book-options-sheet-and-delete-confirmation) and [FeedbackSnackbar](../../references/components.md#feedbacksnackbar). Native mirrors: `OptionsSheet.kt`, `BookOverlay.kt` and `FeedbackSnackbar.kt` in `assets/compose/`.

## Section navigation and add button (October 22, 2026, approved design)

Source: [October 22 design handoff](https://drive.google.com/file/d/1qV_D8jy56kDQ-hD3nW1luifS23GXKKEJ/view), `goho-design-2026-10-22.zip`. Design renders from the Goho brand canvas (“Goho navigation and add button”) at 360dp width and 2× (720×1480px), light and dark. They are approved design references, not emulator captures. The [section 7 spec](../../references/screens.md#7-section-navigation-and-add-button) wins where they differ. List rows are sample data; book rows follow the receipt row patterns and covers are illustrative. The generic Grey category tags in these navigation renders do not replace the server-provided category icons and colours. The Books list with the lifted-book overlay and book scanning are implemented. Since November 28, 2026 the floating navigation pill (`SectionNavBar`) replaces the title menu and planned title swipe, so the title chevron, menu and swipe renders are historical; see [Home and floating navigation](#home-and-floating-navigation-native-implementation) for the current pill. Older captures with Scan are historical for that control.

- `nav-title-light.png`, `nav-title-dark.png`: Receipts with the `SectionTitle` chevron and the round Add button.
- `nav-menu-receipts-light.png`, `nav-menu-receipts-dark.png`, `nav-menu-books-light.png`, `nav-menu-books-dark.png`: the section menu open from each section, current section tinted, with counts.
- `nav-swipe-halfway-light.png`, `nav-swipe-halfway-dark.png`: halfway through an upward title swipe from Receipts to Books; the title rolls and the content crossfades.
- `nav-add-closed-light.png`, `nav-add-closed-dark.png`: Books with the Add button at rest.
- `nav-add-menu-books-light.png`, `nav-add-menu-books-dark.png`, `nav-add-menu-receipts-light.png`, `nav-add-menu-receipts-dark.png`: the Add menu open (Scan book, Scan receipt) with the close mark and scrim.

## Title menu (native implementation, historical)

Superseded November 28, 2026 by the floating navigation pill. Unedited Goho Dev captures from the Pixel 9 API 36 emulator using existing receipts from the local development server. Standard images are 1080×2424px at 420dpi. These show only the title menu as first implemented, when Books only dismissed with no count; the [Books list captures](#books-list-native-implementation) show the later menu with the Books count, also historical.

- `section-title-native-light.png`: the title trigger with its chevron and unchanged filters/content.
- `section-menu-native-light.png`, `section-menu-native-dark.png`: anchored sheet surface, selected tint, receipt count, icon rows and light scrim above the list and Add.
- `section-menu-native-large-dark.png`: 320×640dp at 2× font scale (840×1680px). The menu grows to the available width; both names and the count fit without clipping.

Manual checks cover row, title, outside and Back dismissal; keyboard focus on Receipts and return to the title; large text and reduced motion; and preserving the current filter. The selected row retains an accessibility click action so it can dismiss like Books. The menu hides the underlying receipt/Add semantics and blocks their gestures while open. Build, lint and Kotlin formatting accompany these checks; no automated Android tests or harnesses were added or run.

The title-menu source snapshots were removed with the menu; `SectionTitle.kt`, `SectionNavBar.kt` and `SectionScreen.kt` in `assets/compose/` mirror the current navigation.

## Books empty state (native implementation)

October 23, 2026: `NoBooksState` renders the approved book-holding Bram through the existing `StatusContent`, using the same unmodified transparent master in both themes. The copy remains “No books yet” / “Saved books will appear here.” These unedited native captures replace the earlier text-only Books empty-state reference.

- `books-empty-bram-native-light.png`, `books-empty-bram-native-dark.png`: empty All page, with Add anchored at its usual safe-area position.
- `books-empty-bram-native-large-dark.png`: 320×640dp at 2× font scale, scrolled to reveal all body text. The status content scrolls above the persistent Add button; the illustration can scroll behind the fixed header.

Captured from the ordinary production-flavour app on the Pixel 9 API 36 emulator, using read-only API requests to an already-empty Books list. No server records were changed. Standard captures are 1080×2424px at 420dpi; compact captures are 840×1680px at 420dpi. Needs attention still showed its shared “All good” illustration. Native source: `assets/compose/NoBooksState.kt`.

## Add menu shadow (native refinement)

October 23, 2026: Add actions use a bounded drop shadow and composite the face and shadow together during fades. This removes the hard rectangular shadow cutoff below the stack while retaining the action positions, stagger, pressed Add appearance and 16dp gap.

- `add-menu-shadow-native-light.png`, `add-menu-shadow-native-dark.png`: open menu over empty Books, with no hard shadow edge below Scan receipt.
- `add-menu-shadow-native-large-dark.png`: 320×640dp, 2× text, animations disabled; both actions remain fully visible.

Captured in the same emulator session as the empty state above. Back and outside taps dismiss; light/dark and compact large-text layouts were checked manually. No Android tests or test harnesses were added. Native source and tokens: `assets/compose/AddMenu.kt` and `Spacing.kt`.

## Book list options and layout (native implementation)

October 24, 2026: unedited Goho Dev captures from the Pixel 9 API 36 emulator, 720×1600px at 280dpi. These were the Books row and options-header references: 48×56dp covers, bottom-end tags, a 16dp text/tag gap, and dividers aligned with the text at 76dp. Their category tags are historical: on October 31, 2026 saved-book rows and book sheet headers dropped the category tag and rows dropped the reading level and show “—” for a missing author ([current captures](#add-author-books-rows-and-feedback-snackbar-native-implementation)); covers, dividers and scan tags are unchanged. Saved books follow locale-aware A–Z title order; unfinished and failed scans stay pinned above them, with no new sort control.

- [Light list](book-list-options-native/list-light.png) and [dark list](book-list-options-native/list-dark.png): generated covers, a synthetic photo cover, short authors and long-author ellipsis with a clear tag gap.
- [Pressed row](book-list-options-native/pressed-light.png): the grey fill is inset 6dp from the row bounds, leaving white card surface visible all around; content and touch bounds stay in place.
- [Light menu](book-list-options-native/menu-light.png) and [dark menu](book-list-options-native/menu-dark.png): holding a saved row opens Delete book under the shared `BookSummary` header. Normal tap still opens the lifted overlay.
- [Dark confirmation](book-list-options-native/confirmation-dark.png): the same header stays mounted while shared Delete book and Cancel actions replace the menu.
- [Large-text list](book-list-options-native/list-large-dark.png) and [large-text menu](book-list-options-native/menu-large-dark.png): 1.5× text, one-line titles, wrapped metadata and a stacked end-aligned tag.
- [Last book deleted](book-list-options-native/empty-light.png): the existing Bram empty state after deleting the final saved book through its list menu; this capture predates the cover-width polish, which does not affect the empty state.

Fixtures came from an isolated disposable database, including a locally created blue/yellow cover image; shared development and production records were untouched. These October 24 checks predate optimistic deletion: the sheet now closes on acceptance and later network failures appear at the app root. The historical checks covered ordinary tap and long hold, cancellation, error/retry, a pending request with dismissal and repeated deletion blocked, removal of only the selected book and its associated successful scan, last-book empty state, receipt-sheet regression, pinned scans and A–Z ordering, both themes, large text and reduced motion. After the final geometry change, the list, pressed fill, sheet header, confirmation and ordinary photo-overlay tap were rechecked. Physical haptics and TalkBack action execution were not exercised. No Android automated tests or harnesses were added or run.

`BookRow`, `BookSummary`, `BookOptions`, `OptionsSheet`, `ReceiptOptions`, `BookOverview`, `GeneratedBookCover`, `ListComponents` and `Spacing` in `assets/compose/` mirror the app. Older Books list captures retain their named state and interaction context but show the superseded cover width, tag alignment and ordering.

## Books list (native implementation)

Historical captures of the original display-only Books list (before generated covers and the lifted-book overlay), reached from the title menu, using books from the local development seed (no covers). The dark and large-text captures also include temporary processing and failed upload rows; these were removed after manual validation. It follows [screens.md section 8](../../references/screens.md#8-books-list); the approved `nav-add-closed-*.png` and `nav-menu-books-*.png` renders above remain the design reference. Native captures from the Goho Dev emulator, added after validation:

- `books-native-light.png`, `books-native-dark.png`: seeded books with neutral cover placeholders (now superseded by the generated cover, `books-generated-covers-*.png`), one-line titles, author and optional reading level, and server category tags.
- `books-menu-native-light.png`: the section menu opened from Books, Books selected, with Receipts' All count and the saved-book count.
- `books-native-loading-light.png`: the initial skeleton rows with Add in its usual position.
- `books-native-empty-light.png`: historical text-only empty state, superseded by the Bram captures above.
- `books-native-error-light.png`: initial connection failure with the Books copy and retry action.
- `books-native-large-dark.png`: 2× font scale; tags move beneath the metadata and titles stay on one line.

Canonical source snapshots: `SectionScreen.kt`, `ReceiptOverview.kt`, `BookOverview.kt`, `BookRow.kt`, `GeneratedBookCover.kt`, `UploadTags.kt`, `CategoryIcon.kt`, `PullToRefresh.kt` and `Spacing.kt` in `assets/compose/`.

## Home and floating navigation (native implementation)

`home-navigation-native.png`: three unedited Goho Dev emulator captures side by side, November 28, 2026, with no family records: Home in dark and light with the plain “Home” heading, the “coming soon” placeholder and the floating navigation row (glass pill with Home, Receipts, Books and Recipes, Home selected, then the glass Add), and the Add menu open over Home in dark (Add recipe, Scan book, Scan receipt, with the close mark). Specs: [screens.md section 7](../../references/screens.md#7-section-navigation-and-add-button) and [section 13](../../references/screens.md#13-home).

## Add button and menu (native implementation, historical button)

Updated November 28, 2026: the button in these captures (60dp purple glossy, 24dp from the end and 28dp above the bottom safe area) is historical. The current Add button is 64dp frosted glass at the end of the navigation row, 16dp from the end and 12dp above the bottom safe area ([screens.md section 7](../../references/screens.md#7-section-navigation-and-add-button)). The scrim and the menu's right-aligned action pills remain the reference; these captures show only Scan book and Scan receipt, while the current menu adds Add recipe above them (see [Home and floating navigation](#home-and-floating-navigation-native-implementation)). Motion is specified in screens.md section 7, not shown by these static images. Unedited Goho Dev captures from the Pixel 9 API 36 emulator, using the local development server with existing receipts. The standard closed/light/dark captures include the refined 22dp icon. Normal captures are 1080×2424px at 420dpi; the large-text capture is 840×1680px (320×640dp) at 2× font scale.

- `add-button-native-light.png`: the persistent 60dp glossy Add button with its refined 22dp plus, 24dp from the end and 28dp above the bottom safe area.
- `add-menu-native-light.png`, `add-menu-native-dark.png`: the scrim, sheet-surface action pills and close icon. Scan book appears above Scan receipt. These Add captures predate the title menu and the navigation pill; see screens.md section 7 for the current header and bottom row.
- `add-menu-native-large-dark.png`: earlier layout verification (before the 22dp icon refinement); both action names and icons remain visible at 2× text, while Add stays fixed at the bottom.
- `add-button-native-loading-light.png`: earlier layout verification (before the 22dp icon refinement); the existing loading preview shows the same skeleton components and exactly the same Add bounds as the populated list.

At capture time, Add stayed visibly pressed while the menu was open, with the shared 97% scale, 1dp lowering, darker fill and faded shadow, and its purple glossy face used a violet lower shade (`#30266F` at 28%). The current glass Add keeps only the 97% scale and 1dp lowering.

The screen overlay fades linearly over 240ms in and 180ms out, independent of the item animation; reduced motion snaps it. These static captures show its final opacity.

The menu now springs from 0.92 scale and rises 8dp with 45ms between entries, nearest Add first. Opening gives one ContextClick haptic, then a lighter SegmentTick for each entry at 45ms and 90ms. Closing reverses the stagger; reduced motion snaps without entry ticks.

Scan receipt calls the existing document scanner. At the time of these captures, Scan book deliberately only closed the menu; it now opens the scanner and book upload (see [screens.md section 4](../../references/screens.md#4-scan-preview)). Manual checks covered menu dismissal, the book no-op, scanner handoff, both themes, large text, reduced motion and loading placement. The emulator’s Google scanner returned a Play services error after handoff, so a complete capture/upload was not verified. Build, lint, Kotlin formatting and repository checks passed; no automated Android tests or harnesses were added or run.

Native source references: `assets/compose/AddButton.kt`, `AddMenu.kt`, `ReceiptOverview.kt`, `Spacing.kt` and `Motion.kt`. Menu icons come from `packages/icons`.

## Item category tags (October 21, 2026, approved design)

Source: [revised October 21 design handoff](https://drive.google.com/file/d/1GwsbJY8IJscVyHC61ArY7nvbv-vit1Uo/view). These are supplied design renders from the Goho brand canvas at 360dp width and 3×: list 1080×2340px, multi-category details 1080×4290px, single-category details 1080×3171px. They are approved design references, not emulator captures or evidence of an implemented feature. The [category component spec](../../references/components.md#category-tags) wins where they differ; retain the existing button finishes, filter styling, Scan safe-area placement and one-line, vertically centered item names at every font size. Details uses the item names from a real October 18 Costco receipt; categories and the other list rows are sample data.

- `category-list-light.png`, `category-list-dark.png`: top-spend category tag plus a Grey “+N” count beneath the price; single-category receipts show one tag; Processing and Not processed rows keep their upload tags.
- `category-details-light.png`, `category-details-dark.png`: Categories card (matching item icons, name, amount and share bar) between the photo and Items, then items in receipt order with a 24dp icon-only category tag before each name, the Total row and the Details card (Merchant, Date, Subtotal, Tax). No Category row.
- `category-details-single-light.png`: a single-category receipt keeps the Categories card with one full bar, so it still names the category.

Older captures with one category tag per row, or a Category row in Details, are historical.

## Receipt item category icons (native implementation)

These unedited Goho Dev captures use the Pixel 9 API 36 emulator at 1080×2424px and 420dpi, except the large-text capture below. The app rendered temporary, read-only sample API responses for all nine category colours, an unknown icon key, a negative amount and a long item name. Real dev-server receipt items were also checked. No records were created or changed.

- `category-items-native-light.png`, `category-items-native-dark.png`: 24dp icon-only tags before each item name, shared category palettes, right-aligned amounts and the existing Total row. Item names remain on one line and ellipsize when they exceed the available width. The name, amount and category tag share the row’s vertical center. Unknown icon keys use the Other tag icon.
- `category-items-native-large-text-dark.png`: 320×640dp with 2× font scale (840×1680px), scrolled to the long item. The icon stays fixed at 24dp and vertically centered with the name and amount. Names stay on one line with an ellipsis, amounts remain visible and the page scrolls. Accessibility retains the full item name.
- `category-items-native-loading-light.png`: The existing item rows and category icons under the shared skeleton scope. Accessibility exposes “Loading receipt…” and Back, without placeholder announcements.

Each loaded item exposes one accessible announcement containing its name, category display name and formatted amount. Manual checks covered all nine colours in both themes, unknown icons, large text, scrolling and loading. Android build, lint, Kotlin formatting and `pnpm check` passed; no automated Android tests or test harnesses were added or run. The canonical native snapshots are `Tag.kt`, `CategoryIcon.kt`, `ReceiptItemsCard.kt` and `Spacing.kt` in `assets/compose/`.

These captures show the implemented details item rows and predate the Categories card shown below. List/sheet category ranking and `TagCount` remain planned.

## Receipt category overview (native implementation)

These unedited Goho Dev captures use the Pixel 9 API 36 emulator at 1080×2424px and 420dpi, except the large-text capture. The app rendered temporary, read-only sample API responses; no records were created or changed. They show receipts without uploads, so Categories follows the hero directly. Uploaded receipts place the same card after the photo.

- `category-breakdown-native-light.png`, `category-breakdown-native-dark.png`: two categories with their shared icon tags, exact item sums and static share bars, followed by the existing item rows. Groceries is $69.41 (59%) and Household is $48.98 (41%); receipt-level tax is excluded from the shares.
- `category-breakdown-native-single-light.png`: one category keeps the card, its name and a full share bar.
- `category-breakdown-native-large-dark.png`: 320×640dp at 2× font scale (840×1680px), scrolled to a long category name. Category names wrap above their amounts, bars stay below them, and icons remain 24dp. Item names still use one line with an ellipsis. An unknown icon uses the Other fallback.
- `category-breakdown-native-loading-light.png`: the same category rows and bars use the shared delayed skeleton scope. Accessibility exposes only “Loading receipt…” and Back.
- `category-breakdown-native-refund-dark.png`: signed category amounts remain visible; all share bars and percentages are omitted when a category total is negative.

Manual checks covered light/dark, single and multiple categories, equal totals (including 0.1 + 0.2 tied with 0.3), zero totals, negative amounts, receipts without items, large text, scrolling and loading. Each category row exposes one non-interactive accessibility announcement; valid shares include a locale-formatted percentage. Receipts without items omit both Categories and Items. The canonical source snapshots are `CategoryBreakdown.kt`, `ReceiptCategorySummary.kt`, `CategoryIcon.kt` and `Spacing.kt` in `assets/compose/`.

## Shared list and bottom-sheet receipt summary (October 19, 2026)

The bottom-sheet header now uses the same `ReceiptSummary` as list rows: 40×48dp thumbnail, merchant/date on the left, amount with currency code and category/upload tag on the right. Menu and confirmation retain one mounted summary; the sheet adds no receipt tap action.

These unedited native Goho Dev captures use the local dev server on the Pixel 9 API 36 emulator (1080×2424px, 420dpi). Menu, confirmation, cancellation and opening from Details were checked without deleting any receipts.

- `receipt-summary-sheet-light.png`, `receipt-summary-sheet-dark.png`: Matching receipt presentation in the list and options-sheet header.
- `receipt-summary-confirm-light.png`, `receipt-summary-confirm-dark.png`: The same summary stays visible in confirmation.
- `receipt-summary-details-sheet-dark.png`: Details opens the same category-tag header.
- `receipt-summary-large-text-dark.png`: The shared stacked layout at 320×640dp and 2× font scale (840×1680px), with the amount, date, icon and category visible.

These supersede the larger, separate header in older sheet captures (including `receipt-tag-failed-sheet-dark.png`); older images remain references for their other named states. Canonical Compose sources are `ReceiptSummary.kt`, `ReceiptOptions.kt` and `OptionsSheet.kt` (formerly `ReceiptOptionsSheet.kt`).

## Shared category and upload tags (October 19, 2026, category display historical)

These unedited native Goho Dev screenshots come from the Pixel 9 API 36 emulator (1080×2424px at 420dpi, except the compact captures below). The regular app rendered temporary, read-only sample API responses for the nine colours and upload states; no records were created or changed. The normal dev-server receipts were also checked. No separate preview activity, Android tests or test harness was added.

- `receipt-tags-light.png`, `receipt-tags-dark.png`: Categories beneath the right-aligned price, required leading icons, Purple processing and Orange failure tags. These supersede the old fully rounded status pills in earlier screenshots.
- `receipt-tags-more-light.png`, `receipt-tags-more-dark.png`: Remaining colours, the Grey fallback for a long unknown category, and no tag for a blank category. Long names wrap while the date retains space.
- `receipt-tag-detail-light.png`, `receipt-tag-detail-dark.png`: The same Home icon/colour tag in Details. Tapping the list tag opened this receipt; it does not introduce a separate action.
- `receipt-tag-failed-sheet-dark.png`: Tapping “Not processed” still opens receipt options; the sheet uses the same shared warning tag. The sheet was dismissed without deleting anything.
- `receipt-tags-large-text-dark.png`, `receipt-tags-long-large-text-dark.png`: 320×640dp, 2× font scale, animations disabled (840×1680px). Labels wrap, icons remain present and rows scroll. The amount and tag stay right-aligned in the stacked layout. Processing-tag pixels were unchanged across two captures with animations disabled.
- `receipt-tags-loading-light.png`: Existing list rows and their tag elements under the shared skeleton scope, with real server reads temporarily delayed. Scan remains at the fixed bottom/end inset.

These captures use the labelled `Tag`: a display-only primitive requiring a Painter, label and one of nine `TagColor` values. The current API also provides an icon-only overload with a required content description. Category and receipt-upload wrappers supply their existing labels and icon/colour mappings. See `references/components.md`, `references/tokens.md`, the mirrored Compose sources and `assets/icons/tags/README.md` for the API, measurements, palette and icon mapping. These captures predate the November 28, 2026 move to Central Icons. Scan preview's existing upload status copy also uses the component; that capture/upload interaction was not exercised in this screenshot session.

Manual checks covered both palettes, all category colours, long/unknown and blank categories, tag-area navigation, failed-row options, narrow/large-text layout, static reduced-motion tags and initial skeleton loading. Android build, lint and Kotlin formatting passed. Older captures remain references for their named interactions or artwork; this section is the current upload-tag reference, and its category tags are historical.

## Scan horizontal inset (October 18, 2026)

`scan-inset-light.png` and `scan-inset-dark.png` are unedited Pixel 9 API 36 emulator captures (1080×2424px) of the loaded receipt list. Scan now sits 24dp from the end edge, 8dp farther inward than the 16dp receipt-card margin. Its bottom position remains 28dp above the navigation safe area. Manual bounds inspection confirmed the 8dp horizontal move with unchanged vertical bounds. These supersede the horizontal Scan placement in earlier captures; the cold-start captures below remain references for vertical anchoring.

## Cold-start Scan placement (October 18, 2026)

`cold-start-loading-light.png` and `cold-start-loading-dark.png` are unedited Pixel 9 API 36 emulator captures (1080×2424px), with real dev-server reads temporarily delayed to expose initial loading. Scan remains at the bottom right while skeletons are visible. A cold launch from launcher search with the keyboard open reproduced the previous lift; frame captures after the fix keep Scan at the bottom before skeletons appear, during loading and after receipts arrive. The receipt screen uses system-bar and display-cutout insets without reserving outgoing keyboard space. The same position was checked in the error state. These are the current cold-start layout references.

## Shared icon buttons (October 17, 2026)

`icon-buttons-light.png` and `icon-buttons-dark.png` are unedited native Goho Dev captures from the Pixel 9 API 36 emulator (1080×2424px). They show the receipt-detail Back and More options controls using variant 2/Grey through `IconButton`, with the shared action-button surface, round 44dp layout and 20dp icons. The top bar renders above the scroll body’s fade, preserving the soft shadow without a horizontal cutoff. Dark variant 2 now joins the face directly to the border, without the inset dark ring seen in older captures. These supersede icon-button styling in older captures. Labels and overflow navigation were manually checked; Back returns to the list. Photo close delegates to the same component under the dark theme, retaining its visual-opacity callback and accessible target; that viewer flow was not exercised in this capture session.

`buttons-continuous-border-dark.png` shows the same uninterrupted variant 2/Grey border on Cancel in the confirmation sheet. The dark inset ring has been removed from the shared surface for both round and labelled controls. Cancel was exercised without deleting the receipt.

## Lavender light palette (October 15, 2026)

`palette-lavender-light.png` is an unedited Goho Dev capture on the paired Pixel 9 (1080×2424px), showing the current list palette and tightened Scan shadow. Light mode now uses `#F5F4FD` as its background and shimmer highlight, matching the approximately 247° hue of dark `#15141D`. Muted surfaces, pressed surfaces and skeleton masks use the same violet neutral family. White cards and sheets remain distinct. Earlier light-mode screenshots show the historical warm background; the written palette in `references/tokens.md` takes precedence.

## Light button refinement (October 15, 2026)

`buttons-scan-light.png` is an unedited native Goho Dev capture on the paired Pixel 9 (1080×2424px), showing the tighter light-mode variant 1 shadow. The wide shadow now uses 16dp blur, 4dp downward offset and 18% opacity; the near shadow uses 12%. Light Grey uses a brighter `#FAF8FD` face at 96% opacity, pressed `#F0ECF6` at 98%, to reduce neighbouring shadow bleed. See `references/tokens.md` for the current values. The October 14 light captures below are historical for button shadows and grey fills; dark captures remain current. The updated dev build is installed for on-device review of stacked actions.

## Current button finishes (October 14, 2026)

Unedited development-app screenshots from the Pixel 9 API 36 emulator (1080×2424px, 420dpi). These supersede button appearances in earlier captures; layout, artwork and interaction references below still apply.

- `buttons-primary-light.png`, `buttons-primary-dark.png`: glossy deep-periwinkle primary retry and Scan buttons, white content, bright upper rim and inset reflection.
- `buttons-secondary-light.png`, `buttons-secondary-dark.png`: frosted light retry action and refined dark charcoal retry action with a continuous grey outer rim, dark inner edge and soft shadow, alongside glossy Scan. A temporary unavailable local endpoint kept the existing receipt visible; the normal server connection was restored and retry recovery checked afterward.
- `buttons-confirmation-dark.png`: glossy red destructive action and refined dark charcoal Cancel in the existing confirmation sheet. Cancel was exercised; no receipt was deleted.

The purple face maintains at least 5.52:1 white-text contrast across the unpressed gradient; black reaches only 3.81:1. The frosting is a translucent surface treatment on the app's uniform backgrounds, without live backdrop blur. The API now selects numbered finish and colour independently. These existing flows map to 1/Purple, 2/Grey and 1/Red. The dark variant-2 border uses the reduced-lightness grey rim. Standard actions share the updated native surface; round navigation controls now follow the October 17 shared icon-button treatment. Build, lint, Kotlin formatting and the repository checks passed. No Android tests, harnesses or preview activities were added.

## Receipt pager (October 12, 2026, historical)

Unedited manual development-app captures on the Pixel 9 API 36 emulator. All and Needs attention are adjacent horizontal pages sharing the existing receipt data and row components, with one fixed Scan button outside both pages.

- `receipt-pager-half.png`: Both pages visible during a horizontal drag; header and Scan stay fixed.
- `receipt-pager-all.png`, `receipt-pager-attention.png`: Settled All and empty Needs attention pages.
- `receipt-pager-refresh.png`: Pull-to-refresh on Needs attention, with the full threshold ring above the content.
- `receipt-pager-large-text-dark.png`: Scrollable status copy at 2× text size on a compact 320×457dp screen, with Scan clear of the content.
- `receipt-pager-error.png`: Initial loading failure retains Scan alongside the retry action. A temporary local GET-only proxy supplied the failure; the normal server connection was restored afterward.

The standard closed/light/dark captures include the refined 22dp icon. Normal captures are 1080×2424px at 420dpi; the compact capture is 840×1200px. Manual checks confirmed one accessible Scan control, hidden inactive-page content, tab navigation, preserved list scroll position after visiting and scrolling the other page, vertical refresh, error recovery, and receipt taps and holds. No Android tests or harnesses were added. These supersede the previous switch-on-release filter captures. Older empty and error captures below remain artwork references; their per-state Scan placement and hidden tabs on All 0 are superseded by this pager.

## Current pull-to-refresh (October 12, 2026)

These unedited development-app screenshots were captured manually on the Pixel 9 API 36 emulator with a temporary local GET-only proxy to delay or fail receipt requests. They follow the existing lavender accent, loading-icon style and shared secondary action button.

- `pull-refresh-enter.png`, `pull-refresh-exit-bounce.png`, `pull-refresh-exit-shrinking.png`, `pull-refresh-exit-hidden.png`: Current bounded 108% entrance/exit bounce and in-place shrink to zero with fading. Captured manually at 3× system animation duration to inspect intermediate frames, then restored to normal speed. Exit frames preserve the indicator centre while the ring contracts and disappears.
- `pull-refresh-threshold-dark.png`: Fully closed ring before release. Android vibration history confirms one threshold tick.
- `pull-refresh-loading-dark.png` and `pull-refresh-error-dark.png`: Pinned spinner and warning triangle in dark mode.
- `pull-refresh-light.png`: Refreshing the populated list in reserved space above the receipts while filters and Scan remain anchored.
- `pull-refresh-empty-dark.png`: Refreshing the empty Needs attention filter in dark mode without changing the selection.
- `pull-refresh-error-light.png`: The ring morphs into an orange warning triangle for three seconds; failed refresh keeps the cached list and offers the shared Try again action.
- `pull-refresh-large-text.png`: Dark mode at 320×640dp with 2× font scale and animations disabled. The indicator remains static, verified by identical app pixels in captures taken one second apart.

Standard captures are 1080×2424px at 420dpi; the large-text capture is 840×1680px. Manual checks covered short pulls, threshold release, the recorded threshold haptic, repeated pulls during an active request, one request per endpoint, success dismissal, failure presentation, retry recovery, and progress/failure descriptions in the accessibility hierarchy. The warning replaces the progress role. Separate loading captures show the spinner rotating; the failure outline interpolates between matching circle and triangle perimeter samples. TalkBack action execution was not manually exercised. Android build, lint and formatting checks passed; no Android tests, harnesses or previews were added.

## Current skeleton loading (October 11, 2026)

These are unedited manual screenshots of the development app on the Pixel 9 API 36 emulator, including system bars. GET responses were temporarily delayed through a local read-only proxy; the regular list rows and detail components rendered their loading states. No Android test harness or separate skeleton layout was used.

- `initial-loading-light.png` and `initial-loading-dark.png`: Four existing list rows with shared text/thumbnail masks, plus the normal Receipts header and Scan action.
- `receipt-detail-loading-light.png` and `receipt-detail-loading-dark.png`: The existing hero, photo frame, item card and detail rows under skeleton masks. Back remains enabled.
- `large-font-list-loading.png`, `large-font-detail-loading.png`, `large-font-detail-loading-scrolled.png`: 320×640dp at 2× font scale with Remove animations enabled. Text masks remain static and both screens scroll. These captures include system bars and are 840×1680px; standard skeleton captures are 1080×2424px at 420dpi.

Manual checks also covered successful loading, timeout/error recovery, back during detail loading, and accessibility hierarchy inspection. Loading regions expose one polite indeterminate-progress description without placeholder labels or actions. Two reduced-motion captures taken one second apart had identical content pixels. Compile, lint and formatting checks accompany these visual checks.

## Receipt status states (October 8, 2026)

These approved native Compose captures show the production ReceiptOverview and its components. They are app renders without system bars, not emulator screenshots or redrawn mock layouts. The current captures show Bram cradling a blank receipt in the no-receipts state, a calm thumbs-up with “All good” in the empty Needs attention state, and a gentle shrug with “A little hiccup” and the retry action in the load-error state. Content sits directly on the screen background, with a 4dp gap between each status illustration slot and title. The Receipts header is text-only in every state. None of the three status states has an enclosing card. Dedicated Bram artwork for other states is deferred until their feature is implemented.

- `empty-needs-attention.png` and `empty-needs-attention-light.png` (historical: the Needs attention filter was removed in December 2026): Calm thumbs-up Bram with “All good” and “Nothing needs your attention right now.” directly on the screen background, text-only Receipts header, selected filter, and Scan.
- `empty-no-receipts.png` and `empty-no-receipts-light.png`: No receipts yet, with Bram and copy directly on the screen background, no surrounding card, and Scan in its footer; no filters.
- `load-error.png` and `load-error-light.png`: Gentle shrugging Bram with “A little hiccup”, “We couldn’t load your receipts. Let’s try again.” and the retry action directly on the screen background; title only in the header, no filters or Scan.
- `retry-running.png`, `retry-failed.png`, `retry-succeeded.png`: Disabled retry with its centered loading icon after 200ms and stable bounds, failure in place, and the loaded list after success (light).
- `large-font-retry-running.png`: Retry loading icon at 2× text size; button bounds still reserve both labels.
- `deleted-last-failed-overall.png` (historical): Calm thumbs-up Bram and All good copy on the screen background, with a text-only Receipts header; Needs attention stays selected with All 0 after deleting the last failed receipt (light).
- `large-font-load-error-scrolled.png`, `large-font-no-attention-scrolled.png`, `large-font-no-receipts-scrolled.png`: 2× font, scrolled to expose the body/action; Scan has its own footer where present.
- `small-360-no-receipts.png` and `tall-no-receipts.png`: Short and tall layout references.

The October 8 status captures are 360×800dp at 2× (720×1600px). Edge captures use 360×640dp or 412×960dp. They were produced with the retired native Android graphics harness; its source and capture provenance remain in Git at commit `615f66c44af6c9bc77773af9bd5c4823fc756cb4`. This folder keeps the approved PNG references. There is no active automated Android test workflow: use build, lint and formatting checks plus manual visual and interaction checks, without adding tests or test harnesses.

## Historical layout references (October 2 v2)

The remaining files were rendered from the older design canvas, usually at 824×1784px. They retain the previous jade palette, button geometry, and some superseded content. Use them only for the named layout/interaction concepts. Current colors, shapes, text-only header, status behavior, and approved refinements come from `references/*.md` and the current captures above.

- `receipts.png` / `receipts-light.png`: Populated list layout.
- `receipt-details.png` / `receipt-details-light.png`: Details with items and overflow.
- `photo-viewer.png`, `viewer-zoomed.png`, `viewer-controls-hidden.png`, `viewer-swipe-to-close.png`: Viewer states.
- `viewer-landscape.png`: Historical reference only; the app stays portrait-only.
- `scan-preview.png` / `scan-preview-light.png`: Scan preview layout.
- `sheet-menu-from-list.png`, `sheet-confirm-from-list.png`, `sheet-menu-from-details.png`, `sheet-confirm-from-details.png`, `sheet-menu-not-processed.png`, `sheet-confirm-not-processed.png` (and `-light` variants): Receipt options and deletion.
- `motion-1-open-from-list.png` through `motion-5-delete-from-details.png`: Original motion storyboards.
- `list-hold-press.png`, `list-tap-not-processed.png`, `list-after-delete.png` (and `-light` variants): List interactions.
- `tokens.png` / `tokens-light.png`: Historical token boards; use the Bram values in `references/tokens.md` and `assets/compose/GohoTheme.kt` instead.

Written specs win over any older image. Preserve proportional figures, compact fixed filters, the shared inset row press fill with its 0.98 hold scale (older list-hold images show scale only), no bottom gradient, no separate photo expand button, no item count, and no confirmation heading. Keep the sheet header mounted and reveal confirmation content together without stagger or bounce. The ready scan preview has no status line.

## Section menu closing frames (October 22, 2026, historical)

- `section-menu-close-native-light.png`: selected frames from a normal-speed native recording, cropped to the header and top rows. The outgoing Books title, selected menu row and page remain stable until the popup finishes closing; Receipts appears afterward.
- `section-menu-close-native-dark.png`: the same close in dark mode, captured with Android animator duration temporarily set to 4× to inspect the fade. The menu face, rows and shadow fade together. Normal animation speed was restored after capture.

These are cropped native Pixel 9 API 36 emulator frames with frame numbers and original video timestamps, not redrawn layouts or a frame-rate benchmark. The popup has one shared parent outside the section bodies. The existing open-menu captures remain valid for its settled appearance.
