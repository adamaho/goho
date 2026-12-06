import { ReceiptsUnavailable } from "@goho/goho-server-client/receipts";
import { Effect } from "effect";
import { HttpServerRequest, HttpServerResponse } from "effect/http";
import { describe, expect, it } from "vitest";

import { runCommand, serverProblemOutput, withJsonResponse, withResponse } from "#test/cli.ts";

const groceries = {
  id: "3",
  name: "groceries",
  icon: "groceries",
  color: "green",
  kinds: ["receipt"],
};
const receipt = {
  id: "42",
  storeName: "Corner Market",
  receiptDate: "2026-09-01",
  subtotal: "10.25",
  tax: "0.75",
  total: "11",
  currency: "CAD",
  categories: [groceries],
  items: [
    {
      id: "7",
      position: 0,
      name: "Apples",
      originalName: "Apples",
      amount: "11",
      category: groceries,
    },
  ],
};

describe("receipts search", () => {
  it("sends trimmed search text and prints the complete matching receipts", async () => {
    const result = await withResponse(
      Effect.gen(function* () {
        const request = yield* HttpServerRequest.HttpServerRequest;
        expect(request.method).toBe("GET");
        expect(request.url).toBe("/receipts?search=corner+market");
        return HttpServerResponse.jsonUnsafe({ data: [receipt] });
      }),
      (baseUrl) => runCommand(baseUrl, ["receipts", "search", "  corner market  "]),
    );
    expect(result).toEqual({
      code: 0,
      stderr: "",
      stdout: `${JSON.stringify([receipt], null, 2)}\n`,
    });
  });

  it("prints an empty array when no receipts match", async () => {
    const result = await withJsonResponse(200, { data: [] }, (baseUrl) =>
      runCommand(baseUrl, ["receipts", "search", "not here"]),
    );
    expect(result).toEqual({ code: 0, stderr: "", stdout: "[]\n" });
  });

  it("reports server failures and exits nonzero", async () => {
    const result = await withJsonResponse(500, new ReceiptsUnavailable(), (baseUrl) =>
      runCommand(baseUrl, ["receipts", "search", "market"]),
    );
    expect(result).toEqual({
      code: 1,
      stdout: "",
      stderr: serverProblemOutput(new ReceiptsUnavailable()),
    });
  });

  it.each([["search"], ["search", ""], ["search", "   "], ["list", "--search", "market"]])(
    "rejects invalid arguments without a request: %j",
    async (...args) => {
      let requests = 0;
      const result = await withResponse(
        Effect.sync(() => {
          requests += 1;
          return HttpServerResponse.jsonUnsafe({ data: [receipt] });
        }),
        (baseUrl) => runCommand(baseUrl, ["receipts", ...args]),
      );
      expect(result.code).toBe(1);
      expect(requests).toBe(0);
      expect(result.stdout + result.stderr).not.toBe("");
    },
  );

  it("keeps receipts list unfiltered", async () => {
    const result = await withResponse(
      Effect.gen(function* () {
        const request = yield* HttpServerRequest.HttpServerRequest;
        expect(request.url).toBe("/receipts");
        return HttpServerResponse.jsonUnsafe({ data: [receipt] });
      }),
      (baseUrl) => runCommand(baseUrl, ["receipts", "list"]),
    );
    expect(result).toEqual({
      code: 0,
      stderr: "",
      stdout: `${JSON.stringify([receipt], null, 2)}\n`,
    });
  });
});
