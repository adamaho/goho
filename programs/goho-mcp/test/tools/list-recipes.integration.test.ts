import { layer } from "@effect/vitest";
import { RecipesUnavailable } from "@goho/goho-server-client/recipes";
import { Effect, Schema } from "effect";
import { HttpServerRequest, HttpServerRespondable, HttpServerResponse } from "effect/http";
import { expect } from "vitest";

import { recipeSummary } from "#test/fixtures/recipe.ts";
import { apiAdvice, ErrorResult, RecipeListResult, toolError } from "#test/support/mcp-client.ts";
import * as McpFixture from "#test/support/mcp-fixture.ts";

const importedSummary = {
  ...recipeSummary,
  id: "3",
  title: "apple crumble",
  source: { kind: "url", url: "https://example.com/recipes/apple-crumble" },
  totalTimeSeconds: null,
  hasImage: true,
};

// The search text each API request carried, decoded, or null when it had none.
const searches: Array<ReadonlyArray<string> | null> = [];

const routes = Effect.gen(function* () {
  const request = yield* HttpServerRequest.HttpServerRequest;
  expect(request.method).toBe("GET");
  const url = new URL(request.url, "http://goho.test");
  expect(url.pathname).toBe("/recipes");
  searches.push(url.searchParams.has("search") ? url.searchParams.getAll("search") : null);
  return HttpServerResponse.jsonUnsafe({ data: [importedSummary, recipeSummary] });
});

layer(McpFixture.layer(routes), McpFixture.moduleOptions)("list_recipes", (it) => {
  it.effect("lists populated and empty Goho recipe headlines through MCP", () =>
    Effect.gen(function* () {
      const client = yield* McpFixture.openSession;

      const listed = yield* Schema.decodeUnknownEffect(RecipeListResult)(
        yield* client.call(2, "list_recipes", {}),
      );
      expect(listed.isError).toBe(false);
      // Headlines stay in the API's order with their exact IDs and sources.
      expect(listed.structuredContent).toEqual({ recipes: [importedSummary, recipeSummary] });

      yield* McpFixture.respondWith(Effect.as(routes, HttpServerResponse.jsonUnsafe({ data: [] })));
      const empty = yield* Schema.decodeUnknownEffect(RecipeListResult)(
        yield* client.call(3, "list_recipes", {}),
      );
      expect(empty.structuredContent).toEqual({ recipes: [] });
      expect(yield* McpFixture.apiRequests).toEqual(["GET /recipes", "GET /recipes"]);
    }),
  );

  it.effect("forwards recipe searches to the API exactly as given through MCP", () =>
    Effect.gen(function* () {
      const client = yield* McpFixture.openSession;
      searches.length = 0;

      const filtered = yield* Schema.decodeUnknownEffect(RecipeListResult)(
        yield* client.call(2, "list_recipes", { search: "crumble" }),
      );
      expect(filtered.isError).toBe(false);
      // The API decides what matches; its headlines come back unchanged and in order.
      expect(filtered.structuredContent).toEqual({ recipes: [importedSummary, recipeSummary] });

      const unfiltered = yield* Schema.decodeUnknownEffect(RecipeListResult)(
        yield* client.call(3, "list_recipes", {}),
      );
      expect(unfiltered.structuredContent).toEqual({ recipes: [importedSummary, recipeSummary] });

      // Blank and punctuation-heavy text pass through untrimmed and unescaped for the API to judge.
      const literal = "  Mac & Cheese: 100% _the_ best?#  ";
      for (const [index, search] of ["", "   ", literal].entries()) {
        const result = yield* Schema.decodeUnknownEffect(RecipeListResult)(
          yield* client.call(index + 4, "list_recipes", { search }),
        );
        expect(result.structuredContent).toEqual({ recipes: [importedSummary, recipeSummary] });
      }

      yield* McpFixture.respondWith(Effect.as(routes, HttpServerResponse.jsonUnsafe({ data: [] })));
      const none = yield* Schema.decodeUnknownEffect(RecipeListResult)(
        yield* client.call(7, "list_recipes", { search: "zzz" }),
      );
      expect(none.isError).toBe(false);
      expect(none.structuredContent).toEqual({ recipes: [] });

      expect(searches).toEqual([["crumble"], null, [""], ["   "], [literal], ["zzz"]]);
      expect(yield* McpFixture.apiRequests).toHaveLength(6);
    }),
  );

  it.effect("rejects a non-text recipe search through MCP", () =>
    Effect.gen(function* () {
      const client = yield* McpFixture.openSession;

      for (const [index, search] of [5, null, ["crumble"]].entries()) {
        const invalid = yield* Schema.decodeUnknownEffect(ErrorResult)(
          yield* client.call(index + 2, "list_recipes", { search }),
        );
        expect(invalid.isError).toBe(true);
        expect(invalid.content[0]?.text).toMatch(/^Invalid parameters for tool 'list_recipes': /);
        expect(invalid.content[0]?.text).toContain("search");
      }
      expect(yield* McpFixture.apiRequests).toEqual([]);
    }),
  );

  it.effect("returns MCP tool errors when listing recipes fails", () =>
    Effect.gen(function* () {
      const client = yield* McpFixture.openSession;
      const cases = [
        {
          routes: McpFixture.dropConnections,
          text: `Could not list recipes. ${apiAdvice.unreachable}`,
        },
        {
          routes: HttpServerRespondable.toResponse(new RecipesUnavailable()),
          text: `Could not list recipes. ${apiAdvice.serverFailed}`,
        },
        {
          // A numeric ID could already be rounded, so it must not reach the client as a recipe.
          routes: Effect.succeed(
            HttpServerResponse.jsonUnsafe({ data: [{ ...recipeSummary, id: 5 }] }),
          ),
          text: `Could not list recipes. ${apiAdvice.incompatible}`,
        },
      ];

      for (const [index, testCase] of cases.entries()) {
        yield* McpFixture.respondWith(testCase.routes);
        expect(yield* client.call(index + 2, "list_recipes", {})).toEqual(toolError(testCase.text));
        expect(yield* client.call(index + 5, "list_recipes", { search: "crumble" })).toEqual(
          toolError(testCase.text),
        );
      }
    }),
  );
});
