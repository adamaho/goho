import { NodeHttpServer } from "@effect/platform-node";
import { it } from "@effect/vitest";
import { api } from "@goho/goho-api/api";
import {
  RecipeUpload,
  RecipeUploadConflict,
  RecipeUploadId,
  RecipeUploadNotFound,
  RecipeUploadsUnavailable,
} from "@goho/goho-api/recipe-uploads";
import {
  type CreateRecipeRequest,
  Recipe,
  RecipeId,
  RecipeImageNotFound,
  RecipeNotAcceptable,
  RecipeNotFound,
  type RecipeSource,
  RecipesUnavailable,
  RecipeSummary,
  RecipeUrl,
} from "@goho/goho-api/recipes";
import * as Client from "@goho/goho-server-client/client";
import { Effect, Layer } from "effect";
import {
  HttpBody,
  HttpClient,
  HttpClientRequest,
  type HttpClientResponse,
  HttpRouter,
} from "effect/http";
import { HttpApiClient } from "effect/http-api";
import { expect } from "vitest";

import * as BookUploads from "#src/book-uploads/service.ts";
import * as Books from "#src/books/service.ts";
import * as Http from "#src/http/routes.ts";
import * as ReceiptUploads from "#src/receipt-uploads/service.ts";
import * as Receipts from "#src/receipts/service.ts";
import * as RecipeUploads from "#src/recipe-uploads/service.ts";
import type { Photo, RecipeImageContentType } from "#src/recipes/model.ts";
import * as Recipes from "#src/recipes/service.ts";

const whole = { numerator: 1, denominator: 1 };

const pancakes = {
  title: "Pancakes",
  ingredients: [
    {
      id: "flour",
      name: "flour",
      quantity: { kind: "exact", value: { numerator: 3, denominator: 2 } },
      unit: "cup",
    },
  ],
  // Both sections mark the one ingredient list.
  sections: [
    {
      title: "Batter",
      steps: [
        {
          segments: [
            { kind: "text", text: "Whisk " },
            {
              kind: "mark",
              content: { kind: "ingredient", ingredientId: "flour", portion: whole },
            },
            { kind: "text", text: "  well." },
          ],
        },
      ],
    },
    {
      title: "To cook",
      steps: [{ segments: [{ kind: "text", text: "Cook until golden." }] }],
    },
  ],
} satisfies CreateRecipeRequest;

const summary = RecipeSummary.make({
  id: RecipeId.make("5"),
  title: "Pancakes",
  source: null,
  totalTimeSeconds: null,
  hasImage: false,
  createdAt: "2026-11-08 14:03:11.52+00",
  updatedAt: "2026-11-08 14:03:11.52+00",
});

const recipe = Recipe.make({ ...summary, ...pancakes, yield: null });

const source: RecipeSource = {
  kind: "url",
  url: RecipeUrl.make("https://example.com/recipes/pancakes#top"),
};

const upload = RecipeUpload.make({
  id: RecipeUploadId.make("7c1e4b2a-9d3f-4a6b-8c5d-2e1f0a9b8c7d"),
  source,
  status: "queued",
  recipeId: null,
  failureCode: null,
  createdAt: "2026-11-08 14:03:11.52+00",
  updatedAt: "2026-11-08 14:03:11.52+00",
});

const photo = { bytes: new Uint8Array([7, 8, 9]), contentType: "image/png" as const };

// The service's bytes pass through untouched; the renderer has its own tests.
const pdf = { title: "Pancakes", bytes: new TextEncoder().encode("%PDF-1.3 pancakes") };

// Records what reaches the services, so boundary rejections can prove nothing did.
const testLayer = (
  recipes: Partial<Recipes.Interface> = {},
  uploads: Partial<RecipeUploads.Interface> = {},
) => {
  const calls: Array<unknown> = [];
  const record =
    <Args extends ReadonlyArray<unknown>, A>(name: string, result: A) =>
    (...args: Args) =>
      Effect.sync(() => {
        calls.push([name, ...args]);
        return result;
      });
  const layer = HttpRouter.serve(
    Http.layer.pipe(
      Layer.provide([
        Layer.succeed(
          Recipes.Service,
          Recipes.Service.of({
            create: record<[CreateRecipeRequest], Recipe>("create", recipe),
            list: record<[string | undefined], ReadonlyArray<RecipeSummary>>("list", [summary]),
            get: record<[RecipeId], Recipe>("get", recipe),
            getPdf: record<[RecipeId], { readonly title: string; readonly bytes: Uint8Array }>(
              "getPdf",
              pdf,
            ),
            delete: record<[RecipeId], void>("delete", undefined),
            getImage: record<
              [RecipeId],
              { readonly bytes: Uint8Array; readonly contentType: RecipeImageContentType }
            >("getImage", photo),
            putImage: record<[RecipeId, Photo], "created" | "replaced">("putImage", "created"),
            deleteImage: record<[RecipeId], void>("deleteImage", undefined),
            ...recipes,
          }),
        ),
        Layer.succeed(
          RecipeUploads.Service,
          RecipeUploads.Service.of({
            create: record<[RecipeSource], RecipeUpload>("createUpload", upload),
            list: record<[], ReadonlyArray<RecipeUpload>>("listUploads", [upload])(),
            get: record<[RecipeUploadId], RecipeUpload>("getUpload", upload),
            delete: record<[RecipeUploadId], void>("deleteUpload", undefined),
            ...uploads,
          }),
        ),
        Layer.mock(Books.Service, {}),
        Layer.mock(BookUploads.Service, {}),
        Layer.mock(Receipts.Service, {}),
        Layer.mock(ReceiptUploads.Service, {}),
      ]),
    ),
  ).pipe(Layer.provideMerge(NodeHttpServer.layerTest));
  return { calls, layer };
};

const validationProblem = {
  type: "about:blank",
  status: 400,
  title: "Bad Request",
  detail: "Request validation failed",
};

it.effect("creates, lists, gets, and deletes recipes through the typed client", () => {
  const { calls, layer } = testLayer();
  return Effect.gen(function* () {
    const client = yield* Client.make("");
    // Titles are trimmed, while step text keeps its spaces.
    const [batter, toCook] = pancakes.sections;
    const created = yield* HttpClient.post("/recipes", {
      body: yield* HttpBody.json({
        ...pancakes,
        title: " Pancakes ",
        sections: [{ ...batter, title: " Batter " }, toCook],
        yield: null,
      }),
    });
    expect(created.status).toBe(200);
    expect(yield* created.json).toEqual({ data: recipe });
    expect(yield* client.recipes.create({ payload: pancakes })).toEqual({ data: recipe });
    expect(yield* client.recipes.list({ query: {} })).toEqual({ data: [summary] });
    yield* client.recipes.list({ query: { search: " 100%_pan cakes? " } });
    expect((yield* HttpClient.get("/recipes")).status).toBe(200);
    expect(yield* client.recipes.get({ params: { recipeId: recipe.id } })).toEqual({
      data: recipe,
    });
    const deleted = yield* HttpClient.del(`/recipes/${recipe.id}`);
    expect(deleted.status).toBe(204);
    expect(yield* deleted.text).toBe("");
    yield* client.recipes.delete({ params: { recipeId: RecipeId.make("9223372036854775807") } });
    expect(calls).toEqual([
      ["create", { ...pancakes, yield: null }],
      ["create", pancakes],
      // An omitted search lists everything; given text passes through untouched.
      ["list", undefined],
      ["list", " 100%_pan cakes? "],
      ["list", undefined],
      ["get", recipe.id],
      ["delete", recipe.id],
      ["delete", "9223372036854775807"],
    ]);
  }).pipe(Effect.provide(layer));
});

it.effect("serves recipe photos as bytes with their MIME type", () =>
  Effect.forEach(
    ["image/jpeg", "image/png", "image/webp"] as const,
    (contentType) => {
      const { layer } = testLayer({
        getImage: () => Effect.succeed({ bytes: photo.bytes, contentType }),
      });
      return Effect.gen(function* () {
        const response = yield* HttpClient.get(`/recipes/${recipe.id}/image`);
        expect(response.status).toBe(200);
        expect(response.headers["content-type"]).toBe(contentType);
        expect(response.headers["cache-control"]).toBe("private, no-store");
        expect(new Uint8Array(yield* response.arrayBuffer)).toEqual(photo.bytes);
        const client = yield* Client.make("");
        const image = yield* client.recipes.getImage({ params: { recipeId: recipe.id } });
        expect([new Uint8Array(image.body), image.headers["content-type"]]).toEqual([
          photo.bytes,
          contentType,
        ]);
      }).pipe(Effect.provide(layer));
    },
    { discard: true },
  ),
);

// What each Accept header gets from GET /recipes/:recipeId: the JSON recipe,
// its PDF, or 406.
const negotiation: ReadonlyArray<
  readonly [accept: string | undefined, served: "json" | "pdf" | 406]
> = [
  [undefined, "json"],
  ["", "json"],
  ["*/*", "json"],
  ["application/*", "json"],
  ["application/json", "json"],
  ["application/json; charset=utf-8", "json"],
  ["application/pdf", "pdf"],
  ["Application/PDF", "pdf"],
  // Equal weights go to the type named by the more specific range, then JSON.
  ["application/pdf, */*", "pdf"],
  ["application/pdf, application/*", "pdf"],
  ["application/pdf, application/json", "json"],
  ["application/pdf;q=0.5, */*", "json"],
  ["application/json;q=0.5, application/pdf", "pdf"],
  ["*/*;q=0.1, application/pdf", "pdf"],
  ["text/html, application/pdf;q=0.2", "pdf"],
  // The most specific range sets a type's weight, so q=0 rules out only PDF.
  ["application/pdf;q=0, */*", "json"],
  ["application/*;q=0, application/pdf;q=0.001", "pdf"],
  ["application/json;q=0, application/*", "pdf"],
  ["text/html", 406],
  ["image/*, text/*", 406],
  ["*/*;q=0", 406],
  ["application/json;q=0, application/pdf;q=0", 406],
  // Malformed ranges and weights are ignored; a header with no well-formed
  // range counts as no header.
  [",", "json"],
  ["*/*; q=.2", "json"],
  ["application/pdf;q=1.0000", "json"],
  ["application/pdf;q=2, json, */pdf", "json"],
  ["application/json;q=bad, application/pdf;q=0.5", "pdf"],
  ["json, text/html", 406],
  // A quoted comma can't detach a refused range from its q=0.
  ['application/pdf;x="a,b";q=0, application/json;q=0', 406],
];

it.effect.each(negotiation)("negotiates Accept %j to %s", ([accept, served]) => {
  const { calls, layer } = testLayer();
  return Effect.gen(function* () {
    const response = yield* HttpClient.get(`/recipes/${recipe.id}`, {
      headers: accept === undefined ? {} : { accept },
    });
    // Every answer depends on Accept, alongside CORS's Origin.
    expect(response.headers["vary"]).toBe("Origin, Accept");
    if (served === "json") {
      expect([response.status, response.headers["content-type"]]).toEqual([
        200,
        "application/json",
      ]);
      expect(yield* response.json).toEqual({ data: recipe });
      expect(calls).toEqual([["get", recipe.id]]);
    } else if (served === "pdf") {
      expect([response.status, response.headers["content-type"]]).toEqual([200, "application/pdf"]);
      expect(new Uint8Array(yield* response.arrayBuffer)).toEqual(pdf.bytes);
      expect(calls).toEqual([["getPdf", recipe.id]]);
    } else {
      expect([response.status, response.headers["content-type"]]).toEqual([
        406,
        "application/problem+json",
      ]);
      expect(yield* response.json).toEqual({
        type: "goho:problem:recipe-not-acceptable",
        status: 406,
        title: "Recipe not acceptable",
      });
      expect(calls).toEqual([]);
    }
  }).pipe(Effect.provide(layer));
});

it.effect.each([
  ["Tomato Basil Soup", 'attachment; filename="tomato-basil-soup.pdf"'],
  [
    "  Crème Brûlée (Mom's!) ",
    `attachment; filename="creme-brulee-mom-s.pdf"; filename*=UTF-8''cr%C3%A8me-br%C3%BBl%C3%A9e-mom-s.pdf`,
  ],
  ["親子丼", `attachment; filename="recipe.pdf"; filename*=UTF-8''%E8%A6%AA%E5%AD%90%E4%B8%BC.pdf`],
  ["!!!", 'attachment; filename="recipe.pdf"'],
  [`${"a".repeat(59)} long title`, `attachment; filename="${"a".repeat(59)}.pdf"`],
] as const)("sends the PDF of %j as an attachment named after it", ([title, disposition]) => {
  const { layer } = testLayer({ getPdf: () => Effect.succeed({ ...pdf, title }) });
  return Effect.gen(function* () {
    const response = yield* HttpClient.get(`/recipes/${recipe.id}`, {
      headers: { accept: "application/pdf" },
    });
    expect(response.status).toBe(200);
    expect(response.headers).toMatchObject({
      "content-type": "application/pdf",
      "content-disposition": disposition,
      "cache-control": "private, no-store",
    });
  }).pipe(Effect.provide(layer));
});

it.effect("downloads a recipe PDF through the typed client", () => {
  const { layer } = testLayer();
  return Effect.gen(function* () {
    // A client that asks for PDFs; the method returns the JSON or PDF union.
    const pdfClient = yield* HttpApiClient.make(api, {
      baseUrl: "",
      transformClient: HttpClient.mapRequest(HttpClientRequest.accept("application/pdf")),
    });
    const downloaded = yield* pdfClient.recipes.get(recipeParams);
    if (!(downloaded instanceof Uint8Array)) return yield* Effect.die("Expected the recipe PDF");
    expect(new Uint8Array(downloaded)).toEqual(pdf.bytes);
  }).pipe(Effect.provide(layer));
});

// Captures the raw response next to the typed client's decoded value, sending
// an Accept header when given.
const captureClientWith = (accept?: string) =>
  Effect.gen(function* () {
    const responses: Array<HttpClientResponse.HttpClientResponse> = [];
    const client = yield* HttpApiClient.make(api, {
      baseUrl: "",
      transformClient: (client) =>
        client.pipe(
          HttpClient.mapRequest((request) =>
            accept === undefined ? request : HttpClientRequest.accept(request, accept),
          ),
          HttpClient.tap((response) =>
            Effect.sync(() => {
              responses.push(response);
            }),
          ),
        ),
    });
    return { client, responses };
  });

const captureClient = captureClientWith();

const photoForm = (file: File) => {
  const form = new FormData();
  form.append("file", file);
  return form;
};

const png = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 1]);
const pngFile = new File([png], "photo.png", { type: "image/png" });

it.effect("sets and removes recipe photos with empty 201 and 204 responses", () => {
  const sent: Array<unknown> = [];
  let puts = 0;
  const { calls, layer } = testLayer({
    putImage: (recipeId, { bytes, contentType }) =>
      Effect.sync(() => {
        sent.push([recipeId, [...bytes], contentType]);
        return puts++ % 2 === 0 ? "created" : "replaced";
      }),
  });
  return Effect.gen(function* () {
    // The bytes are a JPEG, whatever the file's name and declared type say.
    const jpeg = [0xff, 0xd8, 0xff, 0xe0, 1, 2];
    const form = photoForm(
      new File([new Uint8Array(jpeg)], "photo.png", { type: "application/octet-stream" }),
    );
    const path = `/recipes/${recipe.id}/image`;
    for (const status of [201, 204]) {
      const response = yield* HttpClient.put(path, { body: HttpBody.formData(form) });
      expect([response.status, yield* response.text]).toEqual([status, ""]);
    }

    // The typed client decodes both empty successes, and the removal.
    const { client, responses } = yield* captureClient;
    expect(yield* client.recipes.putImage({ ...recipeParams, payload: form })).toBeUndefined();
    expect(yield* client.recipes.putImage({ ...recipeParams, payload: form })).toBeUndefined();
    expect(yield* client.recipes.deleteImage(recipeParams)).toBeUndefined();
    expect(responses.map((response) => response.status)).toEqual([201, 204, 204]);
    const removed = yield* HttpClient.del(path);
    expect([removed.status, yield* removed.text]).toEqual([204, ""]);

    expect(sent).toEqual(Array.from({ length: 4 }, () => [recipe.id, jpeg, "image/jpeg"]));
    expect(calls).toEqual([
      ["deleteImage", recipe.id],
      ["deleteImage", recipe.id],
    ]);
  }).pipe(Effect.provide(layer));
});

it.effect("rejects photos whose bytes are not a JPEG, PNG or WebP image", () => {
  const { calls, layer } = testLayer();
  return Effect.gen(function* () {
    for (const file of [
      new File(["not an image"], "photo.png", { type: "image/png" }),
      new File([], "photo.jpg", { type: "image/jpeg" }),
      new File(["GIF89a"], "photo.gif", { type: "image/gif" }),
    ]) {
      const response = yield* HttpClient.put(`/recipes/${recipe.id}/image`, {
        body: HttpBody.formData(photoForm(file)),
      });
      expect(response.status, file.name).toBe(400);
      expect(yield* response.json).toEqual({
        type: "about:blank",
        status: 400,
        title: "Bad Request",
        detail: "Send one JPEG, PNG, or WebP image.",
      });
    }
    expect(calls).toEqual([]);
  }).pipe(Effect.provide(layer));
});

it.effect("returns 202 with the new import for every submission", () => {
  const { calls, layer } = testLayer();
  return Effect.gen(function* () {
    // The URL is trimmed and otherwise passed on as sent, fragment included.
    const body = yield* HttpBody.json({ source: { kind: "url", url: ` ${source.url} ` } });
    for (let submission = 0; submission < 2; submission++) {
      const accepted = yield* HttpClient.post("/recipe-uploads", { body });
      expect(accepted.status).toBe(202);
      expect(yield* accepted.json).toEqual({ data: upload });
    }
    const { client, responses } = yield* captureClient;
    expect(yield* client.recipeUploads.create({ payload: { source } })).toEqual({ data: upload });
    expect(responses.map((response) => response.status)).toEqual([202]);
    expect(calls).toEqual([
      ["createUpload", source],
      ["createUpload", source],
      ["createUpload", source],
    ]);
  }).pipe(Effect.provide(layer));
});

it.effect("lists, gets, and deletes recipe imports", () => {
  const { calls, layer } = testLayer();
  return Effect.gen(function* () {
    const client = yield* Client.make("");
    expect(yield* client.recipeUploads.list()).toEqual({ data: [upload] });
    expect(yield* client.recipeUploads.get({ params: { uploadId: upload.id } })).toEqual({
      data: upload,
    });
    const deleted = yield* HttpClient.del(`/recipe-uploads/${upload.id}`);
    expect(deleted.status).toBe(204);
    expect(yield* deleted.text).toBe("");
    expect(calls).toEqual([["listUploads"], ["getUpload", upload.id], ["deleteUpload", upload.id]]);
  }).pipe(Effect.provide(layer));
});

// Schema rules are tested with the API package; these prove each route decodes with them.
it.effect("rejects invalid recipes, imports, and IDs before the services", () => {
  const { calls, layer } = testLayer();
  return Effect.gen(function* () {
    const mark = (ingredientId: string) => [
      {
        title: null,
        steps: [
          {
            segments: [
              { kind: "mark", content: { kind: "ingredient", ingredientId, portion: whole } },
            ],
          },
        ],
      },
    ];
    const [batter, toCook] = pancakes.sections;
    for (const payload of [
      {},
      { ...pancakes, sections: mark("sugar") },
      { ...pancakes, sections: [batter, { ...toCook, title: null }] },
      { ...pancakes, sections: [] },
      { ...pancakes, sections: [{ ...batter, steps: [] }] },
      { ...pancakes, sections: [{ ...batter, note: "first" }, toCook] },
      { ...pancakes, steps: batter.steps },
      { ...pancakes, source: null },
      { ...pancakes, hasImage: false },
      { ...pancakes, ingredients: [{ ...pancakes.ingredients[0], note: "sifted" }] },
      null,
    ]) {
      const response = yield* HttpClient.post("/recipes", { body: yield* HttpBody.json(payload) });
      expect(response.status, JSON.stringify(payload)).toBe(400);
      expect(yield* response.json).toEqual(validationProblem);
    }
    for (const url of ["ftp://example.com/pancakes", "https://cook:secret@example.com/pancakes"]) {
      const response = yield* HttpClient.post("/recipe-uploads", {
        body: yield* HttpBody.json({ source: { kind: "url", url } }),
      });
      expect(response.status, url).toBe(400);
      expect(yield* response.json).toEqual(validationProblem);
    }
    for (const payload of [
      {},
      { source: { kind: "file", url: source.url } },
      { source, recipeId: "5" },
    ]) {
      const response = yield* HttpClient.post("/recipe-uploads", {
        body: yield* HttpBody.json(payload),
      });
      expect(response.status, JSON.stringify(payload)).toBe(400);
      expect(yield* response.json).toEqual(validationProblem);
    }
    for (const id of ["0", "01", "1.0", "abc", "9223372036854775808"]) {
      for (const request of [
        HttpClient.get(`/recipes/${id}`),
        HttpClient.get(`/recipes/${id}/image`),
        HttpClient.put(`/recipes/${id}/image`, {
          body: HttpBody.formData(photoForm(pngFile)),
        }),
        HttpClient.del(`/recipes/${id}/image`),
        HttpClient.del(`/recipes/${id}`),
      ]) {
        expect((yield* request).status, id).toBe(400);
      }
    }
    for (const request of [
      HttpClient.get("/recipe-uploads/not-a-uuid"),
      HttpClient.del("/recipe-uploads/5"),
      // A search sent twice decodes as a list, not text.
      HttpClient.get("/recipes?search=pancakes&search=waffles"),
    ]) {
      const response = yield* request;
      expect(response.status).toBe(400);
      expect(yield* response.json).toEqual(validationProblem);
    }
    expect(calls).toEqual([]);
  }).pipe(Effect.provide(layer));
});

const problem = (error: unknown, type: string, status: number, title: string) => ({
  error,
  status,
  body: { type: `goho:problem:${type}`, status, title },
});
const recipeNotFound = problem(RecipeNotFound, "recipe-not-found", 404, "Recipe not found");
const imageNotFound = problem(
  RecipeImageNotFound,
  "recipe-image-not-found",
  404,
  "Recipe image not found",
);
const recipeNotAcceptable = problem(
  RecipeNotAcceptable,
  "recipe-not-acceptable",
  406,
  "Recipe not acceptable",
);
const recipesUnavailable = problem(
  RecipesUnavailable,
  "recipes-unavailable",
  500,
  "Recipes unavailable",
);
const uploadNotFound = problem(
  RecipeUploadNotFound,
  "recipe-upload-not-found",
  404,
  "Recipe upload not found",
);
const uploadConflict = problem(
  RecipeUploadConflict,
  "recipe-upload-conflict",
  409,
  "Recipe upload cannot be deleted",
);
const uploadsUnavailable = problem(
  RecipeUploadsUnavailable,
  "recipe-uploads-unavailable",
  500,
  "Recipe uploads unavailable",
);

const recipeParams = { params: { recipeId: recipe.id } };
const uploadParams = { params: { uploadId: upload.id } };

type TestClient = Effect.Success<ReturnType<typeof Client.make>>;

const problemCases: ReadonlyArray<{
  readonly name: string;
  readonly fixture: ReturnType<typeof testLayer>;
  readonly expected: ReturnType<typeof problem>;
  readonly accept?: string;
  readonly call: (client: TestClient) => Effect.Effect<unknown, unknown>;
}> = [
  {
    name: "list recipes: unavailable",
    fixture: testLayer({ list: () => Effect.fail(new RecipesUnavailable()) }),
    expected: recipesUnavailable,
    call: (client) => client.recipes.list({ query: {} }),
  },
  {
    name: "create recipe: unavailable",
    fixture: testLayer({ create: () => Effect.fail(new RecipesUnavailable()) }),
    expected: recipesUnavailable,
    call: (client) => client.recipes.create({ payload: pancakes }),
  },
  {
    name: "get recipe: missing",
    fixture: testLayer({ get: () => Effect.fail(new RecipeNotFound()) }),
    expected: recipeNotFound,
    call: (client) => client.recipes.get(recipeParams),
  },
  {
    name: "get recipe PDF: missing",
    fixture: testLayer({ getPdf: () => Effect.fail(new RecipeNotFound()) }),
    expected: recipeNotFound,
    accept: "application/pdf",
    call: (client) => client.recipes.get(recipeParams),
  },
  {
    name: "get recipe PDF: rendering or storage failed",
    fixture: testLayer({ getPdf: () => Effect.fail(new RecipesUnavailable()) }),
    expected: recipesUnavailable,
    accept: "application/pdf",
    call: (client) => client.recipes.get(recipeParams),
  },
  {
    name: "get recipe: neither JSON nor PDF acceptable",
    fixture: testLayer(),
    expected: recipeNotAcceptable,
    accept: "text/html",
    call: (client) => client.recipes.get(recipeParams),
  },
  {
    name: "delete recipe: missing",
    fixture: testLayer({ delete: () => Effect.fail(new RecipeNotFound()) }),
    expected: recipeNotFound,
    call: (client) => client.recipes.delete(recipeParams),
  },
  {
    name: "delete recipe: unavailable",
    fixture: testLayer({ delete: () => Effect.fail(new RecipesUnavailable()) }),
    expected: recipesUnavailable,
    call: (client) => client.recipes.delete(recipeParams),
  },
  {
    name: "get photo: missing",
    fixture: testLayer({ getImage: () => Effect.fail(new RecipeImageNotFound()) }),
    expected: imageNotFound,
    call: (client) => client.recipes.getImage(recipeParams),
  },
  {
    name: "get photo: unavailable",
    fixture: testLayer({ getImage: () => Effect.fail(new RecipesUnavailable()) }),
    expected: recipesUnavailable,
    call: (client) => client.recipes.getImage(recipeParams),
  },
  {
    name: "set photo: missing",
    fixture: testLayer({ putImage: () => Effect.fail(new RecipeNotFound()) }),
    expected: recipeNotFound,
    call: (client) => client.recipes.putImage({ ...recipeParams, payload: photoForm(pngFile) }),
  },
  {
    name: "set photo: unavailable",
    fixture: testLayer({ putImage: () => Effect.fail(new RecipesUnavailable()) }),
    expected: recipesUnavailable,
    call: (client) => client.recipes.putImage({ ...recipeParams, payload: photoForm(pngFile) }),
  },
  {
    name: "remove photo: missing",
    fixture: testLayer({ deleteImage: () => Effect.fail(new RecipeNotFound()) }),
    expected: recipeNotFound,
    call: (client) => client.recipes.deleteImage(recipeParams),
  },
  {
    name: "remove photo: unavailable",
    fixture: testLayer({ deleteImage: () => Effect.fail(new RecipesUnavailable()) }),
    expected: recipesUnavailable,
    call: (client) => client.recipes.deleteImage(recipeParams),
  },
  {
    name: "import recipe: unavailable",
    fixture: testLayer({}, { create: () => Effect.fail(new RecipeUploadsUnavailable()) }),
    expected: uploadsUnavailable,
    call: (client) => client.recipeUploads.create({ payload: { source } }),
  },
  {
    name: "list imports: unavailable",
    fixture: testLayer({}, { list: Effect.fail(new RecipeUploadsUnavailable()) }),
    expected: uploadsUnavailable,
    call: (client) => client.recipeUploads.list(),
  },
  {
    name: "get import: missing",
    fixture: testLayer({}, { get: () => Effect.fail(new RecipeUploadNotFound()) }),
    expected: uploadNotFound,
    call: (client) => client.recipeUploads.get(uploadParams),
  },
  {
    name: "delete import: missing",
    fixture: testLayer({}, { delete: () => Effect.fail(new RecipeUploadNotFound()) }),
    expected: uploadNotFound,
    call: (client) => client.recipeUploads.delete(uploadParams),
  },
  {
    name: "delete import: not failed",
    fixture: testLayer({}, { delete: () => Effect.fail(new RecipeUploadConflict()) }),
    expected: uploadConflict,
    call: (client) => client.recipeUploads.delete(uploadParams),
  },
];

it.effect.each(problemCases)(
  "returns a client-decodable problem for $name",
  ({ accept, call, expected, fixture }) =>
    Effect.gen(function* () {
      const { client, responses } = yield* captureClientWith(accept);
      const failure = yield* call(client).pipe(Effect.flip);
      expect(failure).toBeInstanceOf(expected.error);
      const [response] = responses;
      expect(response?.status).toBe(expected.status);
      expect(response?.headers["content-type"]).toContain("application/problem+json");
      expect(
        yield* Effect.fromNullishOr(response).pipe(Effect.flatMap((raw) => raw.json)),
      ).toStrictEqual(expected.body);
    }).pipe(Effect.provide(fixture.layer)),
);
