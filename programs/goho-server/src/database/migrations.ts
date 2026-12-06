import { PgMigrator } from "@effect/sql-pg";
import { Effect } from "effect";

import receipts from "./migrations/0001-receipts.ts";
import createReceipt from "./migrations/0002-create-receipt.ts";
import bigintReceiptIds from "./migrations/0003-bigint-receipt-ids.ts";
import receiptUploads from "./migrations/0004-receipt-uploads.ts";
import receiptUploadFileId from "./migrations/0005-receipt-upload-file-id.ts";
import dropReceiptIdempotency from "./migrations/0006-drop-receipt-idempotency.ts";
import moveExtractionToUploads from "./migrations/0007-move-extraction-to-uploads.ts";
import defaultReceiptCurrency from "./migrations/0008-default-receipt-currency.ts";
import recordTimestamps from "./migrations/0009-record-timestamps.ts";
import receiptItemIds from "./migrations/0010-receipt-item-ids.ts";
import receiptHistory from "./migrations/0011-receipt-history.ts";
import receiptCategories from "./migrations/0012-receipt-categories.ts";
import itemCategories from "./migrations/0013-item-categories.ts";
import categoryKinds from "./migrations/0014-category-kinds.ts";
import books from "./migrations/0015-books.ts";
import bookUploads from "./migrations/0016-book-uploads.ts";
import optionalBookAuthor from "./migrations/0018-optional-book-author.ts";
import recipes from "./migrations/0019-recipes.ts";
import recipeUrlIdentity from "./migrations/0020-recipe-url-identity.ts";
import bookCoverFile from "./migrations/0021-book-cover-file.ts";
import recipeSections from "./migrations/0022-recipe-sections.ts";
import receiptItemOriginalNames from "./migrations/0023-receipt-item-original-names.ts";

/**
 * Every migration by ID. Upgrade tests run a prefix of it.
 *
 * @category models
 * @since 0.1.0
 */
export const all = {
  "0001_receipts": receipts,
  "0002_create_receipt": createReceipt,
  "0003_bigint_receipt_ids": bigintReceiptIds,
  "0004_receipt_uploads": receiptUploads,
  "0005_receipt_upload_file_id": receiptUploadFileId,
  "0006_drop_receipt_idempotency": dropReceiptIdempotency,
  "0007_move_extraction_to_uploads": moveExtractionToUploads,
  "0008_default_receipt_currency": defaultReceiptCurrency,
  "0009_record_timestamps": recordTimestamps,
  "0010_receipt_item_ids": receiptItemIds,
  "0011_receipt_history": receiptHistory,
  "0012_receipt_categories": receiptCategories,
  "0013_item_categories": itemCategories,
  "0014_category_kinds": categoryKinds,
  "0015_books": books,
  "0016_book_uploads": bookUploads,
  "0018_optional_book_author": optionalBookAuthor,
  "0019_recipes": recipes,
  "0020_recipe_url_identity": recipeUrlIdentity,
  "0021_book_cover_file": bookCoverFile,
  "0022_recipe_sections": recipeSections,
  "0023_receipt_item_original_names": receiptItemOriginalNames,
};

/**
 * Explicit migration registry, shared by the migration command and tests.
 *
 * @category models
 * @since 0.1.0
 */
export const run = Effect.fn("@goho/Database.Migrations.run")(function* () {
  return yield* PgMigrator.run({ loader: PgMigrator.fromRecord(all), table: "goho_migrations" });
});
