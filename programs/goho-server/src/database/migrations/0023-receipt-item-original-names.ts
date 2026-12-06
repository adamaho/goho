import { Effect } from "effect";
import { SqlClient } from "effect/sql";

/**
 * Gives every receipt item a required `original_name`: the wording it was saved
 * with, kept when `name` is corrected. Existing items take their current name,
 * even one already corrected, since earlier wording is not looked up from
 * history or uploads. With the item triggers off, items and their receipts keep
 * their timestamps and gain no history.
 *
 * @category models
 * @since 0.1.0
 */
export default Effect.gen(function* () {
  const sql = yield* SqlClient.SqlClient;
  yield* sql`ALTER TABLE receipt_items ADD COLUMN original_name text`;
  // The backfill is not an edit. Disabling triggers is transactional.
  yield* sql`ALTER TABLE receipt_items DISABLE TRIGGER USER`;
  yield* sql`UPDATE receipt_items SET original_name = name`;
  yield* sql`ALTER TABLE receipt_items ENABLE TRIGGER USER`;
  // Same rule as `name`, which every backfilled value already satisfies.
  yield* sql`
    ALTER TABLE receipt_items
      ALTER COLUMN original_name SET NOT NULL,
      ADD CONSTRAINT receipt_items_original_name_check CHECK (length(btrim(original_name)) > 0)
  `;
});
