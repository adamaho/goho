import { RecipesUnavailable } from "@goho/goho-server-client/recipes";
import { Effect } from "effect";
import { HttpServerRequest, HttpServerResponse } from "effect/http";
import { describe, expect, it } from "vitest";

import { runCommand, serverProblemOutput, withJsonResponse, withResponse } from "#test/cli.ts";

const pancakes = {
  id: "9",
  title: "Pancakes",
  source: { kind: "url", url: "https://example.com/recipes/pancakes" },
  totalTimeSeconds: 1800,
  hasImage: true,
  createdAt: "2026-11-08 14:03:11.52+00",
  updatedAt: "2026-11-08 14:03:19.07+00",
};

const potatoPancakes = {
  id: "4",
  title: "potato pancakes",
  source: null,
  totalTimeSeconds: null,
  hasImage: false,
  createdAt: "2026-11-09 08:00:00+00",
  updatedAt: "2026-11-09 08:00:00+00",
};

describe("recipes search", () => {
  it("sends trimmed search text and prints the matching summaries in server order", async () => {
    const summaries = [pancakes, potatoPancakes];
    const result = await withResponse(
      Effect.gen(function* () {
        const request = yield* HttpServerRequest.HttpServerRequest;
        expect(request.method).toBe("GET");
        expect(request.url).toBe("/recipes?search=pan+cakes");
        return HttpServerResponse.jsonUnsafe({ data: summaries });
      }),
      (baseUrl) => runCommand(baseUrl, ["recipes", "search", "  pan cakes  "]),
    );
    expect(result).toEqual({
      code: 0,
      stderr: "",
      stdout: `${JSON.stringify(summaries, null, 2)}\n`,
    });
  });

  it("prints an empty array when no recipes match", async () => {
    const result = await withJsonResponse(200, { data: [] }, (baseUrl) =>
      runCommand(baseUrl, ["recipes", "search", "not here"]),
    );
    expect(result).toEqual({ code: 0, stderr: "", stdout: "[]\n" });
  });

  it("reports server failures and exits nonzero", async () => {
    const result = await withJsonResponse(500, new RecipesUnavailable(), (baseUrl) =>
      runCommand(baseUrl, ["recipes", "search", "pancakes"]),
    );
    expect(result).toEqual({
      code: 1,
      stdout: "",
      stderr: serverProblemOutput(new RecipesUnavailable()),
    });
  });

  it("describes the search text in its help", async () => {
    const result = await runCommand("not a url", ["recipes", "search", "--help"]);
    expect(result.code).toBe(0);
    expect(result.stderr).toBe("");
    expect(result.stdout).toContain("Find recipes by title, ignoring case and extra spaces.");
    expect(result.stdout).toContain("Nonblank text to find in a recipe's title.");
  });

  it.each([["search"], ["search", ""], ["search", "   "], ["list", "--search", "pancakes"]])(
    "rejects invalid arguments without a request: %j",
    async (...args) => {
      let requests = 0;
      const result = await withResponse(
        Effect.sync(() => {
          requests += 1;
          return HttpServerResponse.jsonUnsafe({ data: [pancakes] });
        }),
        (baseUrl) => runCommand(baseUrl, ["recipes", ...args]),
      );
      expect(result.code).toBe(1);
      expect(requests).toBe(0);
      expect(result.stdout + result.stderr).not.toBe("");
    },
  );
});
