import { CalendarDate, CreateReceiptRequest, DecimalString } from "@goho/goho-api/receipts";
import { Array, Schema } from "effect";

import { NonEmptyText } from "#src/schema.ts";

/**
 * Extraction schema whose item categories decode with `category`. Extraction
 * restricts it to the current catalog names.
 *
 * @category models
 * @since 0.1.0
 */
export const parsedReceiptWith = <Category extends Schema.Codec<string, string>>(
  category: Category,
) =>
  Schema.Struct({
    store: Schema.Struct({
      name: NonEmptyText,
    }),
    date: CalendarDate,
    transaction: Schema.Struct({
      currency: CreateReceiptRequest.fields.currency,
      items: Schema.NonEmptyArray(
        Schema.Struct({
          // Transcribed before `name`, so the model reads the line before expanding it.
          originalName: NonEmptyText,
          name: NonEmptyText,
          price: Schema.Finite,
          category,
        }),
      ),
      subtotal: Schema.Finite,
      tax: Schema.Finite,
      total: Schema.Finite,
    }),
  });

/**
 * Schema of a validated AI extraction, as stored with its upload.
 *
 * @category models
 * @since 0.1.0
 */
export const ParsedReceipt = parsedReceiptWith(NonEmptyText);

/**
 * Validated receipt extraction.
 *
 * @category models
 * @since 0.1.0
 */
export interface ParsedReceipt extends Schema.Schema.Type<typeof ParsedReceipt> {}

/**
 * Version of the extraction contract recorded with each processed upload.
 * Version 2 moved the category from the transaction to each item. Version 3
 * added each item's printed `originalName` beside its readable `name`. Earlier
 * payloads stay as recorded.
 *
 * @category constants
 * @since 0.1.0
 */
export const extractionVersion = 3;

/**
 * Receipt data to insert. An item's `originalName` defaults to its `name`, as
 * for receipts created through the API.
 *
 * @category models
 * @since 0.1.0
 */
export interface NewReceipt extends Omit<CreateReceiptRequest, "items"> {
  readonly items: Array.NonEmptyReadonlyArray<
    CreateReceiptRequest["items"][number] & { readonly originalName?: string }
  >;
}

// Expanded quantity entries can still carry the purchase count, such as "Apples (2)".
// Only the display name is cleaned; the original keeps the scanner's transcription.
const withoutQuantity = (name: string) => name.replace(/\s+\(\d+\)$/, "");

/**
 * Converts a validated extraction into receipt data without rounding amounts.
 *
 * @category models
 * @since 0.1.0
 */
export const prepareReceipt = (parsed: ParsedReceipt): NewReceipt => ({
  storeName: parsed.store.name,
  receiptDate: parsed.date,
  subtotal: DecimalString.make(String(parsed.transaction.subtotal)),
  tax: DecimalString.make(String(parsed.transaction.tax)),
  total: DecimalString.make(String(parsed.transaction.total)),
  currency: parsed.transaction.currency,
  items: Array.map(parsed.transaction.items, (item) => ({
    name: withoutQuantity(item.name),
    originalName: item.originalName,
    amount: DecimalString.make(String(item.price)),
    category: item.category,
  })),
});
