import { Console, Effect, Schema } from "effect";
import { Argument, Command } from "effect/cli";

import * as GohoServer from "#src/goho-server.ts";

/**
 * Finds saved recipes by title and prints the matching headline summaries.
 *
 * @category commands
 * @since 0.1.0
 */
export const searchCommand = Command.make("search", {
  text: Argument.String("text").pipe(
    Argument.withSchema(Schema.Trim.check(Schema.isNonEmpty())),
    Argument.withDescription("Nonblank text to find in a recipe's title."),
  ),
}).pipe(
  Command.withDescription("Find recipes by title, ignoring case and extra spaces."),
  Command.withHandler(({ text }) =>
    Effect.gen(function* () {
      const client = yield* GohoServer.Service;
      const response = yield* client.recipes.list({ query: { search: text } });
      yield* Console.log(JSON.stringify(response.data, null, 2));
    }),
  ),
  Command.provide(GohoServer.layer),
);
