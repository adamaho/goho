import { Effect, Schema } from "effect";

import type { IconFill, IconModel, IconNode, IconStroke } from "#src/model.ts";

/**
 * The SVG uses something the converter does not translate faithfully.
 *
 * @category errors
 * @since 0.1.0
 */
export class IconSourceError extends Schema.TaggedError<IconSourceError>()(
  "GohoIcons.IconSourceError",
  { source: Schema.String, message: Schema.String },
) {}

/**
 * An icon SVG and how the app uses it.
 *
 * @category models
 * @since 0.1.0
 */
export interface SvgSource {
  readonly name: string;
  /** Relative to `svg/`, such as `outlined/IconTrashCan.svg`; used in errors and headers. */
  readonly source: string;
  readonly autoMirrored: boolean;
  readonly svg: string;
}

interface XmlElement {
  readonly name: string;
  readonly attributes: ReadonlyMap<string, string>;
  readonly children: ReadonlyArray<XmlElement>;
}

/**
 * Converts an icon SVG to the normalized model. Only the subset Central's monochrome icons use is
 * accepted; anything else fails instead of being dropped, so the output always matches the source.
 *
 * @category parsing
 * @since 0.1.0
 */
export const parseSvg = Effect.fn("@goho/Icons.parseSvg")(function* (input: SvgSource) {
  const fail = (message: string) => new IconSourceError({ source: input.source, message });
  const root = yield* parseXml(input.svg, fail);
  if (root.name !== "svg") return yield* fail(`Expected an <svg> root, found <${root.name}>`);
  yield* allowAttributes(root, ["xmlns", "viewBox", ...paintAttributes], fail);
  const xmlns = root.attributes.get("xmlns");
  if (xmlns !== undefined && xmlns !== "http://www.w3.org/2000/svg")
    return yield* fail(`Unsupported xmlns "${xmlns}"`);
  const viewBox = (root.attributes.get("viewBox") ?? "").trim().split(/[\s,]+/);
  const [minX, minY, width, height] = yield* Effect.forEach(viewBox, (value) =>
    parseNumber(value, "viewBox", fail),
  );
  if (
    viewBox.length !== 4 ||
    minX !== 0 ||
    minY !== 0 ||
    width === undefined ||
    height === undefined ||
    !(width > 0 && height > 0)
  )
    return yield* fail("viewBox must be `0 0 <width> <height>`");

  const clipPaths = new Map<string, string>();
  for (const defs of root.children.filter((child) => child.name === "defs")) {
    yield* allowAttributes(defs, [], fail);
    for (const clip of defs.children) {
      if (clip.name !== "clipPath") return yield* fail(`Unsupported <${clip.name}> in <defs>`);
      yield* allowAttributes(clip, ["id"], fail);
      const id = clip.attributes.get("id");
      if (id === undefined) return yield* fail("<clipPath> needs an id");
      // One shape only: joining shapes into one path would let their windings cancel.
      const [shape, ...rest] = clip.children;
      if (shape === undefined || rest.length > 0)
        return yield* fail(`<clipPath id="${id}"> must hold exactly one shape`);
      clipPaths.set(id, yield* clipShape(shape, fail));
    }
  }

  const style = yield* paint(root, rootPaint, fail);
  const nodes = yield* convertChildren(
    root.children.filter((child) => child.name !== "defs"),
    style,
    clipPaths,
    fail,
  );
  return {
    name: input.name,
    source: input.source,
    viewportWidth: width,
    viewportHeight: height,
    autoMirrored: input.autoMirrored,
    nodes,
  } satisfies IconModel;
});

type Fail = (message: string) => IconSourceError;

/** Inheritable SVG presentation attributes, with SVG's initial values. */
interface Paint {
  readonly fill: boolean;
  readonly fillRule: IconFill["rule"];
  readonly stroke: boolean;
  readonly strokeWidth: number;
  readonly lineCap: IconStroke["lineCap"];
  readonly lineJoin: IconStroke["lineJoin"];
  readonly miterLimit: number;
}

const rootPaint: Paint = {
  fill: true,
  fillRule: "nonzero",
  stroke: false,
  strokeWidth: 1,
  lineCap: "butt",
  lineJoin: "miter",
  miterLimit: 4,
};

const paintAttributes = [
  "fill",
  "fill-rule",
  "stroke",
  "stroke-width",
  "stroke-linecap",
  "stroke-linejoin",
  "stroke-miterlimit",
  // Only affects shapes inside a <clipPath>; on painted shapes SVG ignores it.
  "clip-rule",
];

const shapeAttributes = {
  path: ["d"],
  circle: ["cx", "cy", "r"],
  ellipse: ["cx", "cy", "rx", "ry"],
  rect: ["x", "y", "width", "height", "rx", "ry"],
} as const;

const isShape = (name: string): name is keyof typeof shapeAttributes =>
  Object.hasOwn(shapeAttributes, name);

const convertChildren = (
  children: ReadonlyArray<XmlElement>,
  inherited: Paint,
  clipPaths: ReadonlyMap<string, string>,
  fail: Fail,
): Effect.Effect<ReadonlyArray<IconNode>, IconSourceError> =>
  Effect.forEach(children, (element) =>
    Effect.gen(function* () {
      const clip = yield* clipReference(element, clipPaths, fail);
      if (element.name === "g") {
        yield* allowAttributes(element, ["clip-path", ...paintAttributes], fail);
        const style = yield* paint(element, inherited, fail);
        const nodes = yield* convertChildren(element.children, style, clipPaths, fail);
        return { _tag: "Group", clipPathData: clip, nodes } satisfies IconNode;
      }
      if (!isShape(element.name)) return yield* fail(`Unsupported <${element.name}>`);
      yield* allowAttributes(
        element,
        ["clip-path", ...shapeAttributes[element.name], ...paintAttributes],
        fail,
      );
      if (element.children.length > 0) return yield* fail(`<${element.name}> cannot have children`);
      const style = yield* paint(element, inherited, fail);
      if (!style.fill && !style.stroke)
        return yield* fail(`<${element.name}> is neither filled nor stroked`);
      const path: IconNode = {
        _tag: "Path",
        pathData: yield* shapePathData(element, fail),
        fill: style.fill ? { rule: style.fillRule } : undefined,
        stroke: style.stroke
          ? {
              width: style.strokeWidth,
              lineCap: style.lineCap,
              lineJoin: style.lineJoin,
              miterLimit: style.miterLimit,
            }
          : undefined,
      };
      return clip === undefined
        ? path
        : ({ _tag: "Group", clipPathData: clip, nodes: [path] } satisfies IconNode);
    }),
  );

const clipReference = Effect.fnUntraced(function* (
  element: XmlElement,
  clipPaths: ReadonlyMap<string, string>,
  fail: Fail,
) {
  const value = element.attributes.get("clip-path");
  if (value === undefined) return undefined;
  const id = /^url\(#([^)]+)\)$/.exec(value)?.[1];
  const data = id === undefined ? undefined : clipPaths.get(id);
  if (data === undefined) return yield* fail(`Unknown clip-path "${value}"`);
  return data;
});

/** Shapes in a <clipPath> only contribute geometry; their paint is irrelevant. */
const clipShape = Effect.fnUntraced(function* (element: XmlElement, fail: Fail) {
  if (!isShape(element.name)) return yield* fail(`Unsupported <${element.name}> in <clipPath>`);
  yield* allowAttributes(element, [...shapeAttributes[element.name], "fill", "clip-rule"], fail);
  const rule = element.attributes.get("clip-rule");
  if (rule !== undefined && rule !== "nonzero")
    return yield* fail(`Unsupported clip-rule "${rule}" in <clipPath>`);
  return yield* shapePathData(element, fail);
});

const paint = Effect.fnUntraced(function* (element: XmlElement, inherited: Paint, fail: Fail) {
  const attribute = (name: string) => element.attributes.get(name);
  const colour = (name: string, value: string | undefined, fallback: boolean) => {
    if (value === undefined) return Effect.succeed(fallback);
    if (value === "none") return Effect.succeed(false);
    // Icons are monochrome so the app can tint them; any other colour would be lost.
    if (["black", "#000", "#000000", "currentColor"].includes(value)) return Effect.succeed(true);
    return Effect.fail(fail(`Unsupported ${name} "${value}"; icons must be monochrome black`));
  };
  const keyword = <A extends string>(name: string, allowed: ReadonlyArray<A>, fallback: A) => {
    const value = attribute(name);
    if (value === undefined) return Effect.succeed(fallback);
    const match = allowed.find((option) => option === value);
    return match === undefined
      ? Effect.fail(fail(`Unsupported ${name} "${value}"`))
      : Effect.succeed(match);
  };
  const number = (name: string, fallback: number) => {
    const value = attribute(name);
    return value === undefined ? Effect.succeed(fallback) : parseNumber(value, name, fail);
  };
  return {
    fill: yield* colour("fill", attribute("fill"), inherited.fill),
    fillRule: yield* keyword("fill-rule", ["nonzero", "evenodd"], inherited.fillRule),
    stroke: yield* colour("stroke", attribute("stroke"), inherited.stroke),
    strokeWidth: yield* number("stroke-width", inherited.strokeWidth),
    lineCap: yield* keyword("stroke-linecap", ["butt", "round", "square"], inherited.lineCap),
    lineJoin: yield* keyword("stroke-linejoin", ["miter", "round", "bevel"], inherited.lineJoin),
    miterLimit: yield* number("stroke-miterlimit", inherited.miterLimit),
  } satisfies Paint;
});

const shapePathData = Effect.fnUntraced(function* (element: XmlElement, fail: Fail) {
  const number = (name: string, fallback?: number) => {
    const value = element.attributes.get(name);
    if (value !== undefined) return parseNumber(value, name, fail);
    if (fallback !== undefined) return Effect.succeed(fallback);
    return Effect.fail(fail(`<${element.name}> needs ${name}`));
  };
  switch (element.name) {
    case "path": {
      const d = (element.attributes.get("d") ?? "").trim();
      // Android and the web accept SVG path syntax as is; reject anything that is not path data.
      if (!/^[Mm][MmLlHhVvCcSsQqTtAaZz\d\s,.eE+-]*$/.test(d))
        return yield* fail(`Unsupported path data "${d}"`);
      return d;
    }
    case "circle": {
      const [cx, cy, r] = [yield* number("cx", 0), yield* number("cy", 0), yield* number("r")];
      return ellipsePath(cx, cy, r, r);
    }
    case "ellipse": {
      const [cx, cy] = [yield* number("cx", 0), yield* number("cy", 0)];
      return ellipsePath(cx, cy, yield* number("rx"), yield* number("ry"));
    }
    case "rect": {
      const [x, y] = [yield* number("x", 0), yield* number("y", 0)];
      const [width, height] = [yield* number("width"), yield* number("height")];
      const optional = (name: string) =>
        element.attributes.has(name) ? number(name) : Effect.undefined;
      const [rx, ry] = [yield* optional("rx"), yield* optional("ry")];
      // SVG uses one radius for both when only one is given, clamped to half the side.
      const radiusX = Math.min(rx ?? ry ?? 0, width / 2);
      const radiusY = Math.min(ry ?? rx ?? 0, height / 2);
      return rectPath(x, y, width, height, radiusX, radiusY);
    }
    default:
      return yield* fail(`Unsupported <${element.name}>`);
  }
});

const format = (value: number) => String(Number(value.toFixed(4)));

const ellipsePath = (cx: number, cy: number, rx: number, ry: number) => {
  const [left, right, radii] = [format(cx - rx), format(cx + rx), `${format(rx)} ${format(ry)}`];
  return `M${left} ${format(cy)}A${radii} 0 1 0 ${right} ${format(cy)}A${radii} 0 1 0 ${left} ${format(cy)}Z`;
};

const rectPath = (x: number, y: number, w: number, h: number, rx: number, ry: number) => {
  const f = format;
  if (rx === 0 || ry === 0) return `M${f(x)} ${f(y)}H${f(x + w)}V${f(y + h)}H${f(x)}Z`;
  const arc = (endX: number, endY: number) => `A${f(rx)} ${f(ry)} 0 0 1 ${f(endX)} ${f(endY)}`;
  return [
    `M${f(x + rx)} ${f(y)}H${f(x + w - rx)}`,
    `${arc(x + w, y + ry)}V${f(y + h - ry)}`,
    `${arc(x + w - rx, y + h)}H${f(x + rx)}`,
    `${arc(x, y + h - ry)}V${f(y + ry)}`,
    `${arc(x + rx, y)}Z`,
  ].join("");
};

const parseNumber = (value: string, name: string, fail: Fail) =>
  /^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$/.test(value.trim())
    ? Effect.succeed(Number(value))
    : Effect.fail(fail(`Unsupported ${name} "${value}"`));

const allowAttributes = (element: XmlElement, allowed: ReadonlyArray<string>, fail: Fail) => {
  const unsupported = [...element.attributes.keys()].filter((name) => !allowed.includes(name));
  return unsupported.length === 0
    ? Effect.void
    : Effect.fail(
        fail(
          `Unsupported attribute ${unsupported.map((name) => `"${name}"`).join(", ")} on <${element.name}>`,
        ),
      );
};

/**
 * Reads the small XML subset icon SVGs use: elements and quoted attributes. Declarations,
 * comments, text, CDATA and entities fail, since none of them belong in an icon.
 */
const parseXml = (xml: string, fail: Fail) => {
  let position = 0;
  const skipSpace = () => {
    while (position < xml.length && /\s/.test(xml.charAt(position))) position++;
  };
  const read = (pattern: RegExp) => {
    const match = pattern.exec(xml.slice(position));
    if (match === null || match.index !== 0) return undefined;
    position += match[0].length;
    return match[0];
  };
  const element = (): Effect.Effect<XmlElement, IconSourceError> =>
    Effect.gen(function* () {
      if (read(/^</) === undefined || /^[!?]/.test(xml.charAt(position)))
        return yield* fail(`Expected an element at offset ${position}`);
      const name = read(/^[A-Za-z][\w.:-]*/);
      if (name === undefined) return yield* fail(`Expected an element name at offset ${position}`);
      const attributes = new Map<string, string>();
      for (;;) {
        skipSpace();
        if (read(/^\/>/) !== undefined) return { name, attributes, children: [] };
        if (read(/^>/) !== undefined) break;
        const attribute = read(/^[A-Za-z_:][\w.:-]*/);
        const value = read(/^\s*=\s*("[^"<&]*"|'[^'<&]*')/);
        if (attribute === undefined || value === undefined)
          return yield* fail(`Unsupported attribute syntax in <${name}> at offset ${position}`);
        if (attributes.has(attribute))
          return yield* fail(`Duplicate attribute "${attribute}" on <${name}>`);
        attributes.set(attribute, value.replace(/^\s*=\s*/, "").slice(1, -1));
      }
      const children: Array<XmlElement> = [];
      for (;;) {
        skipSpace();
        if (read(new RegExp(`^</${name}\\s*>`)) !== undefined)
          return { name, attributes, children };
        if (xml.charAt(position) !== "<" || xml.startsWith("</", position))
          return yield* fail(`Unsupported content in <${name}> at offset ${position}`);
        children.push(yield* element());
      }
    });
  return Effect.gen(function* () {
    skipSpace();
    const root = yield* element();
    skipSpace();
    if (position !== xml.length) return yield* fail(`Unexpected content at offset ${position}`);
    return root;
  });
};
