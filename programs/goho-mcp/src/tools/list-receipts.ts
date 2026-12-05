import { Receipt } from "@goho/goho-server-client/receipts";
import { Effect, Schema } from "effect";
import { Tool } from "effect/ai";

import * as GohoServerClient from "#src/goho-server-client.ts";

import { apiFailure, ToolFailure } from "./failure.ts";

/**
 * Describes the list receipts MCP tool.
 *
 * @category tools
 * @since 0.1.0
 */
export const tool = Tool.make("list_receipts", {
  description:
    "List saved Goho receipts, newest first, including their items. Supply search to find receipts whose store name contains that text, ignoring case and extra spaces; blank search lists every receipt.",
  parameters: Schema.Struct({ search: Schema.optionalKey(Schema.String) }),
  success: Schema.Struct({ receipts: Schema.Array(Receipt) }),
  failure: ToolFailure,
  dependencies: [GohoServerClient.Service],
})
  .annotate(Tool.Readonly, true)
  .annotate(Tool.Destructive, false)
  .annotate(Tool.Idempotent, true)
  .annotate(Tool.OpenWorld, false);

/**
 * Handles a list receipts request with the Goho server client.
 *
 * @category tools
 * @since 0.1.0
 */
export const handle = Effect.fn("@goho/ListReceipts.handle")(function* (
  query: Tool.Parameters<typeof tool>,
) {
  const client = yield* GohoServerClient.Service;
  const response = yield* client.receipts
    .list({ query })
    .pipe(Effect.mapError((cause) => apiFailure("list receipts", cause)));
  return { receipts: response.data };
});
