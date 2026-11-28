/**
 * The target-neutral icon every writer receives. Icons are monochrome: painted shapes are drawn in
 * one tintable colour, so the model keeps geometry and paint style but no colour.
 *
 * @category models
 * @since 0.1.0
 */
export interface IconModel {
  /** The app's role name, such as `trash`. */
  readonly name: string;
  /** Where the icon came from, relative to `svg/`, such as `outlined/IconTrashCan.svg`. */
  readonly source: string;
  readonly viewportWidth: number;
  readonly viewportHeight: number;
  /** Flip horizontally in right-to-left layouts, as for back arrows. */
  readonly autoMirrored: boolean;
  readonly nodes: ReadonlyArray<IconNode>;
}

/**
 * A shape or a group of them.
 *
 * @category models
 * @since 0.1.0
 */
export type IconNode = IconPath | IconGroup;

/**
 * Children drawn inside `clipPathData` when it is set.
 *
 * @category models
 * @since 0.1.0
 */
export interface IconGroup {
  readonly _tag: "Group";
  readonly clipPathData: string | undefined;
  readonly nodes: ReadonlyArray<IconNode>;
}

/**
 * One shape in SVG path syntax, filled, stroked or both.
 *
 * @category models
 * @since 0.1.0
 */
export interface IconPath {
  readonly _tag: "Path";
  readonly pathData: string;
  readonly fill: IconFill | undefined;
  readonly stroke: IconStroke | undefined;
}

/**
 * How a filled shape decides what is inside it.
 *
 * @category models
 * @since 0.1.0
 */
export interface IconFill {
  readonly rule: "nonzero" | "evenodd";
}

/**
 * Stroke geometry, in viewport units.
 *
 * @category models
 * @since 0.1.0
 */
export interface IconStroke {
  readonly width: number;
  readonly lineCap: "butt" | "round" | "square";
  readonly lineJoin: "miter" | "round" | "bevel";
  readonly miterLimit: number;
}
