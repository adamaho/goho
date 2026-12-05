# Tag icons

Updated November 28, 2026: tag, category and status icons are [Central Icons](https://iconists.co) in `packages/icons`, generated into Android drawables. That package holds the source SVGs, the manifest and how to add an icon; this skill doesn't copy them, since the [licence](https://iconists.co/license) only covers icons the app uses. The Lucide masters that used to be here are historical.

| Drawable           | Central icon              | Meaning                         |
| ------------------ | ------------------------- | ------------------------------- |
| `ic_groceries`     | `IconBasket1`             | Groceries                       |
| `ic_meals`         | `IconForkKnife`           | Meals; recipes and placeholders |
| `ic_shopping`      | `IconShoppingBag1`        | Shopping                        |
| `ic_home`          | `IconHome`                | Home                            |
| `ic_personal_care` | `IconBottle`              | Personal care                   |
| `ic_health`        | `IconMedicinePill`        | Health                          |
| `ic_transport`     | `IconCarFrontView`        | Transport                       |
| `ic_entertainment` | `IconTicket`              | Entertainment                   |
| `ic_other`         | `IconTag`                 | Other / unknown category        |
| `ic_processing`    | `IconFocusMagic`          | Processing / uploading          |
| `ic_warning`       | `IconExclamationTriangle` | Failed upload; snackbar warning |
| `ic_offline`       | `IconCloudOff2`           | Snackbar: offline               |
| `ic_link`          | `IconChainLink1`          | Recipe link: reading or failed  |
| `ic_external_link` | `IconSquareArrowTopRight` | Recipe Source row               |
| `ic_copy`          | `IconSquareBehindSquare1` | Copy recipe sheet action        |
| `ic_share`         | `IconShareOs`             | Share recipe sheet action       |

Drawables keep Central's 24×24 viewport, 1.5-unit stroke and rounded caps and joins, with 24dp intrinsic bounds; callers size them (14dp `tagIcon` in tags, 18dp in the snackbar, 22dp in sheet rows) and tint them with the content colour. Do not rasterise, recolour or edit generated drawables, or mix icon families. Every `Tag` requires a Painter; the label conveys meaning and the icon has no duplicate accessibility description. The icon-only `CategoryIcon` in receipt-details item rows uses the same drawables, with the category name as its content description.
