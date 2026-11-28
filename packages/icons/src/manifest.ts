import { Schema } from "effect";

/**
 * Central Icons styles, one directory each under `svg/`. Outlined is round, radius 2, stroke 1.5.
 *
 * @category models
 * @since 0.1.0
 */
export const IconStyle = Schema.Literals(["outlined"]);

/**
 * An app icon's role name in snake_case, such as `external_link`. Names can't start with
 * `launcher`, since `ic_launcher*` drawables are app branding the generator leaves alone.
 *
 * @category models
 * @since 0.1.0
 */
export const IconName = Schema.String.check(
  Schema.isPattern(/^(?!launcher)[a-z][a-z0-9]*(_[a-z0-9]+)*$/u),
);

/**
 * Which Central Icons SVG an app icon uses.
 *
 * @category models
 * @since 0.1.0
 */
export const IconEntry = Schema.Struct({
  style: IconStyle,
  /** Central's file name without `.svg`, such as `IconTrashCan`. */
  central: Schema.String.check(Schema.isPattern(/^Icon[A-Za-z0-9]+$/u)),
  /** Flip horizontally in right-to-left layouts. */
  autoMirrored: Schema.optional(Schema.Boolean),
});

/**
 * Every app icon by role name.
 *
 * @category models
 * @since 0.1.0
 */
export const Manifest = Schema.Record(IconName, IconEntry);

const outlined = (
  central: string,
  options: { readonly autoMirrored?: boolean } = {},
): typeof IconEntry.Encoded => ({ style: "outlined", central, ...options });

/**
 * Every icon the app uses, decoded with `Manifest` before generating. Generated outputs are owned
 * by this list.
 *
 * @category constants
 * @since 0.1.0
 */
export const manifest: typeof Manifest.Encoded = {
  back: outlined("IconArrowLeft", { autoMirrored: true }),
  book: outlined("IconBook"),
  chevron_down: outlined("IconChevronDownSmall"),
  chevron_left: outlined("IconChevronLeftMedium", { autoMirrored: true }),
  close: outlined("IconCrossMedium"),
  copy: outlined("IconSquareBehindSquare1"),
  entertainment: outlined("IconTicket"),
  external_link: outlined("IconSquareArrowTopRight"),
  groceries: outlined("IconBasket1"),
  health: outlined("IconMedicinePill"),
  home: outlined("IconHome"),
  link: outlined("IconChainLink1"),
  loader: outlined("IconLoader"),
  meals: outlined("IconForkKnife"),
  more: outlined("IconDotGrid1x3Horizontal"),
  offline: outlined("IconCloudOff2"),
  other: outlined("IconTag"),
  personal_care: outlined("IconBottle"),
  plus: outlined("IconPlusMedium"),
  processing: outlined("IconFocusMagic"),
  receipt: outlined("IconReceiptBill"),
  search: outlined("IconMagnifyingGlass"),
  share: outlined("IconShareOs"),
  shopping: outlined("IconShoppingBag1"),
  transport: outlined("IconCarFrontView"),
  trash: outlined("IconTrashCan"),
  upload: outlined("IconArrowUp"),
  warning: outlined("IconExclamationTriangle"),
};
