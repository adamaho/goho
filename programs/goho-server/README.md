# @goho/goho-server

Exposes receipt uploads, retrieval, creation, correction, deletion, a shared book
list with cover scans, recipes entered by hand or imported from web pages, health
checks, and API documentation. The server implements the shared
[@goho/goho-api](../../packages/goho-api/README.md) contract, and the CLI connects
through the derived [typed client](../../clients/goho-server/README.md).

The server binds to `127.0.0.1` by default and requires no authentication. It is intended
for local use or a private network.

For development and server setup, see [CONTRIBUTING.md](./CONTRIBUTING.md).

## API

JSON resource responses return their payload under a top-level `data` field.

- `GET /health` returns HTTP 200 with `{"data":{"status":"ok"}}` when the HTTP server is running.
  This is a liveness check; it does not query PostgreSQL or OpenAI.
- `GET /openapi.json` serves the OpenAPI contract.
- `GET /docs` serves Swagger UI. Try it out sends real requests to this server.

Open [Swagger docs](http://127.0.0.1:3000/docs) after starting the server with the
default port.

### Validation errors

Schema validation failures, including malformed JSON, invalid IDs and queries,
and unsupported JSON fields, return HTTP 400 with `Content-Type:
application/problem+json` using Effect's built-in Problem Details middleware:

```json
{
  "type": "about:blank",
  "status": 400,
  "title": "Bad Request",
  "detail": "Request validation failed"
}
```

Field-level details are disabled: rejected values, field names, and schema issues
are not returned. Unsupported upload MIME types or blank file names use the same
problem format with safe upload instructions in `detail`.

The typed client decodes these responses as `HttpApiError.BadRequestProblem`.
Deploy the server and updated CLI/MCP together; older clients expecting empty
400 responses cannot reliably classify these errors. Android uses HTTP status
codes and does not need to read the problem body.

The middleware also returns a generic HTTP 500 problem if a successful response
cannot be encoded. Upload limits return their own HTTP 413 problem.

Every other server error uses the same format with `type` `about:blank`, the
response status, Node.js's status text as `title` (for example `Payload Too
Large` for 413), and no `detail`. This covers unknown routes and methods (404),
unsupported request content types (415), malformed multipart bodies (400),
unexpected failures (500), and requests interrupted by shutdown (503):

```json
{
  "type": "about:blank",
  "status": 404,
  "title": "Not Found"
}
```

The status and response headers are unchanged, and the original error body is
never returned. A client that disconnects gets no response. The typed client
decodes the generic 400 and 500 as `HttpApiError.BadRequestProblem` and
`HttpApiError.InternalServerErrorProblem`; other generic statuses are not
declared on endpoints. So the CLI would report a malformed multipart upload as
invalid input rather than a failed request, though it always sends well-formed
uploads.

### Receipt errors

Receipt and receipt upload routes return their domain failures as
`application/problem+json`, identified by `type`:

| HTTP | `type`                                     | Client error                | Meaning                                                |
| ---- | ------------------------------------------ | --------------------------- | ------------------------------------------------------ |
| 404  | `goho:problem:receipt-not-found`           | `ReceiptNotFound`           | No receipt has this ID.                                |
| 404  | `goho:problem:receipt-item-not-found`      | `ReceiptItemNotFound`       | The receipt is missing or has no item with this ID.    |
| 404  | `goho:problem:receipt-image-not-found`     | `ReceiptImageNotFound`      | The receipt is missing or has no scanned image.        |
| 500  | `goho:problem:receipts-unavailable`        | `ReceiptsUnavailable`       | Receipts or their images could not be read or changed. |
| 404  | `goho:problem:receipt-upload-not-found`    | `ReceiptUploadNotFound`     | No receipt upload has this ID.                         |
| 409  | `goho:problem:receipt-upload-conflict`     | `ReceiptUploadConflict`     | The upload has not failed, so it cannot be deleted.    |
| 500  | `goho:problem:receipt-uploads-unavailable` | `ReceiptUploadsUnavailable` | Uploads could not be stored, queued, read, or deleted. |

```json
{
  "type": "goho:problem:receipt-not-found",
  "status": 404,
  "title": "Receipt not found"
}
```

`type` values are stable identifiers in a custom `goho:` URI scheme, not links, so
never fetch them; match on them instead of `title`.
SQL, file paths, and other failure details stay in the server logs. The typed client
decodes each response as the error class named above, so branch on its `_tag`.
Deploy the server and updated CLI/MCP together; the old `NotFound`, `Conflict`, and
`InternalServerError` receipt bodies are gone.

### List receipts

`GET /receipts` returns every persisted receipt and its ordered items under
`data`. Receipts are ordered by receipt date and creation time, newest first.
An empty database returns `{"data":[]}`. `?search=` keeps receipts whose store
name contains the text, ignoring case and extra whitespace; punctuation matches
literally, item names aren't searched, a blank search lists every receipt, and
no match returns `{"data":[]}`. Sending `search` more than once returns HTTP 400.
A retrieval failure returns HTTP 500 with `ReceiptsUnavailable`.

### Upload a receipt

`POST /receipt-uploads` accepts one multipart `file` containing a JPEG, PNG, or
WebP image no larger than 20 MB. It stores the original, creates a durable upload
record, queues processing, and immediately returns HTTP 202 with the upload
resource under `data`.

Multipart limits are one part, a 20 MB file, and a 21 MB total request. Exceeding
a limit returns HTTP 413 with this `application/problem+json` body; nothing is queued:

```json
{
  "type": "goho:problem:upload-limit-exceeded",
  "status": 413,
  "title": "Upload limit exceeded",
  "detail": "Upload exceeds a multipart limit. Send one image up to 20 MB with a total request up to 21 MB."
}
```

The typed client decodes this as `UploadLimitExceeded`, shared by receipt, book
cover and recipe photo uploads. Deploy the server and updated CLI/MCP together; the old `{"error":...}`
upload-limit body is gone. Validation and receipt problems are described above.
Storage or queue failures return HTTP 500 with `ReceiptUploadsUnavailable`.

Set `GOHO_UPLOADS_DIRECTORY` to the directory where original receipt files should
be retained. File names are opaque IDs; original names and MIME types are stored
with the upload record in PostgreSQL.

### Get receipt upload status

`GET /receipt-uploads/:uploadId` returns `queued`, `processing`, `succeeded`, or
`failed`. A successful upload includes its generated receipt ID. Each scanned item's
`originalName` is the item wording as printed, abbreviations and all, and its
`name` is a readable version of it. A failed upload
includes a stable failure code; diagnostic details remain in server logs.

A valid UUID with no matching upload returns HTTP 404 with `ReceiptUploadNotFound`.
Malformed IDs return HTTP 400, and retrieval failures return HTTP 500 with
`ReceiptUploadsUnavailable`.

### Delete a failed receipt upload

`DELETE /receipt-uploads/:uploadId` permanently removes a failed upload and its
original photo. It returns HTTP 204 with no response body. Failed uploads have
`status: "failed"` and a failure code after the worker exhausts its three attempts.
If a worker crash abandons the final attempt, the upload fails with
`internal_error` within about three minutes after a worker runs again, while the
database is available.

Queued, processing, and succeeded uploads return HTTP 409 with
`ReceiptUploadConflict`. To remove a successful scan and its photo, delete its
receipt instead. Missing or previously deleted uploads return HTTP 404 with
`ReceiptUploadNotFound`, and malformed UUIDs return HTTP 400.

Database or photo cleanup failures return HTTP 500 with
`ReceiptUploadsUnavailable`. Database changes roll back
so cleanup can be retried; an already missing photo does not block deletion.
As with receipt deletion, a commit failure after photo removal can leave the
upload without its photo until deletion is retried.

### Get a receipt

`GET /receipts/:receiptId` returns one complete receipt under `data`. A valid
positive integer ID with no matching receipt returns HTTP 404 with `ReceiptNotFound`.
A malformed ID returns HTTP 400. Retrieval failures return
HTTP 500 with `ReceiptsUnavailable`.

### Create a receipt

`POST /receipts` creates a receipt and its ordered items atomically from the
JSON body shown in Swagger. Every successful call saves a new receipt.

Names are trimmed and decimal strings normalized (`11.00` becomes `11`).
Every item names its own `category`. Categories are saved and returned in
lowercase, so `Groceries` and `groceries` are the same category; an unfamiliar
name adds a new one with the generic `other` icon and `grey` colour. The complete
receipt is returned under `data`. Each returned item has a server-generated `id`,
a decimal string like receipt IDs, its zero-based `position` in the receipt, an
`originalName` equal to the submitted `name`, and its `category` object (`id`, `name`, `icon`, `color`, and `kinds`). `icon` is a free-form
identifier string, so clients should fall back for ones they don't know; `color`
is one of the fixed palette keys. `kinds` lists, once each and in a fixed order,
whether the category is used for `receipt` items, `book`s, or both; books and
receipts share one catalog. A receipt has no
category of its own: its `categories` lists each distinct item category once, in
item order.

Invalid payloads, including unsupported fields on the receipt or any item such as
`originalName`, return HTTP 400 with a validation problem and save nothing. Persistence failures
return HTTP 500 with `ReceiptsUnavailable`.

### Correct a receipt

`PATCH /receipts/:receiptId` corrects `storeName`, `receiptDate`, or both.
Omitted fields keep their values. It returns HTTP 200 with the complete saved
receipt under `data`.

`PATCH /receipts/:receiptId/items/:itemId` corrects the `name`, `category`, or
both of an existing item on that receipt, using its `id`. It returns HTTP 200
with only the saved item (`id`, `position`, `name`, `originalName`, `amount`,
and `category`) under `data`; fetch the receipt to see the rest of it, including its updated
`categories`.

Names and categories are trimmed and must stay nonempty, and categories are
saved in lowercase as on creation; dates must be real
`YYYY-MM-DD` dates. `name` is the item's display name; `originalName` keeps the
wording the item was saved with and cannot be corrected. Amounts, currency, item
positions, the item lineup, the upload record, the original photo, and stored
extraction data do not change.
Repeating a correction with the same values succeeds, and later corrections win.

Empty bodies, unsupported or null fields, invalid values, malformed receipt IDs,
and malformed or out-of-range item IDs return HTTP 400 with a validation problem;
nothing is saved, even when some supplied fields are valid. A missing receipt returns
HTTP 404 with `ReceiptNotFound`. On an item correction, a missing receipt or an item ID
that is not on that receipt returns HTTP 404 with `ReceiptItemNotFound`. Persistence
failures return HTTP 500 with `ReceiptsUnavailable` and save nothing.

### Delete a receipt

`DELETE /receipts/:receiptId` permanently removes the receipt, its items, linked
upload record, original photo, and stored extraction data. It returns HTTP 204
with no response body. Manually created receipts can also be deleted.

A missing or previously deleted receipt returns HTTP 404 with `ReceiptNotFound`.
Malformed IDs return HTTP 400. Database or photo cleanup failures return HTTP 500
with `ReceiptsUnavailable`; database changes roll back so deletion can be retried. An already missing photo does not block deletion.

Photo storage does not participate in the database transaction. If the database
commit fails after photo removal, the receipt may remain without its photo;
retrying deletion completes the cleanup.

### Books

Books form one shared list. Each book has `id` (a decimal string like receipt
IDs), `title`, a nullable `author`, a `category` object as on receipt items, a
nullable `readingLevel`, and `hasImage`, which is whether a cover scan is on file.
Create, correction, retrieval, and listing all return this same shape under `data`.
Clients built before `author` became nullable fail to decode book responses
once any book has no author, so release updated clients before or with a server
that saves one.

A book's identity is its title and author, ignoring case and extra whitespace;
the spelling it was first saved with is shown. The same title by another author
is a different book. A null author is unknown: one book per title can have no
author, and it differs from every book of that title with one.

- `POST /books` takes `title`, `category`, and optional `author` and
  `readingLevel` (null or omitted when unknown). Values are trimmed and must stay
  nonempty, and unsupported fields are rejected. The category is saved in
  lowercase and joins the shared catalog if it is new. If the identity is already
  saved, the saved book returns unchanged with HTTP 200; the request's category
  and reading level are ignored and no category is created.
- `GET /books` lists books newest first. `?search=` keeps books whose title or
  author contains the text, ignoring case and extra whitespace; punctuation
  matches literally, and a blank search lists every book. Sending `search` more
  than once returns HTTP 400.
- `GET /books/:bookId` returns one book.
- `GET /books/:bookId/image` returns the cover's bytes with its MIME type and
  `Cache-Control: private, no-store`. A book without a cover, or a missing book,
  returns HTTP 404 with `BookImageNotFound`.
- `PATCH /books/:bookId` corrects any of `title`, `author`, `category`, and
  `readingLevel`; omitted fields keep their values. Supplied values must be
  nonempty text; `null` and blank values return HTTP 400, so the author and reading
  level cannot be cleared. Taking another book's title and author returns HTTP 409 with
  `BookConflict` and changes nothing; books are never merged.
- `DELETE /books/:bookId` removes the book with all its successful cover
  uploads, their original images, and extraction data, and returns HTTP 204. Its
  category stays. As with receipts, a storage or commit failure after some images
  are removed can leave the book without them until deletion is retried.

Malformed IDs and invalid bodies return HTTP 400 with a validation problem. A missing
book returns HTTP 404 with `BookNotFound`. Persistence failures return
HTTP 500 with `BooksUnavailable` and save nothing.

Book and book upload failures use the same `application/problem+json` shape as
receipts, with the same rules for `type` and private details:

| HTTP | `type`                                  | Client error             | Meaning                                                     |
| ---- | --------------------------------------- | ------------------------ | ----------------------------------------------------------- |
| 404  | `goho:problem:book-not-found`           | `BookNotFound`           | No book has this ID.                                        |
| 404  | `goho:problem:book-image-not-found`     | `BookImageNotFound`      | The book is missing or has no cover on file.                |
| 409  | `goho:problem:book-conflict`            | `BookConflict`           | Another book already has that title and author.             |
| 500  | `goho:problem:books-unavailable`        | `BooksUnavailable`       | Books or their covers could not be read or changed.         |
| 404  | `goho:problem:book-upload-not-found`    | `BookUploadNotFound`     | No book upload has this ID.                                 |
| 409  | `goho:problem:book-upload-conflict`     | `BookUploadConflict`     | The upload has not failed, so it cannot be deleted.         |
| 500  | `goho:problem:book-uploads-unavailable` | `BookUploadsUnavailable` | Book uploads could not be stored, queued, read, or deleted. |

Deploy the server and updated CLI/MCP together; the old `{"_tag":...}` book bodies are gone.

### Book cover uploads

`POST /book-uploads` accepts one multipart `file` containing a JPEG, PNG, or WebP
cover image, with the same size limit as receipt uploads. It stores the original
in `GOHO_UPLOADS_DIRECTORY`, queues processing, and returns HTTP 202 with the
upload under `data`. Other file types return HTTP 400, and files over the limit
return HTTP 413 with the same `UploadLimitExceeded` problem as receipt uploads.

Processing reads the title, author, and category from the cover. The author is
the printed authors, never illustrators, translators, or editors; with no author
printed, the printed publisher is saved as the author; with neither, it is null. The category is
one of the current book categories; nothing else, such as a reading level, is
read. A new book is saved without a reading level. A book with the same title
and author is reused exactly as saved, and the scan becomes its cover only when
it has none. Several scans can succeed for one book.

`GET /book-uploads` lists uploads newest first, and `GET /book-uploads/:uploadId`
returns one. Each has `status` (`queued`, `processing`, `succeeded`, or
`failed`), the `bookId` after success, and a `failureCode` after failure:
`storage_failed`, `processing_failed`, `book_creation_failed`, or
`internal_error`. Failure and crash recovery work as for receipt uploads.

`DELETE /book-uploads/:uploadId` removes a failed upload and its image with HTTP 204. Other statuses return HTTP 409 with `BookUploadConflict`; delete
the book to remove its successful scans. Missing uploads return HTTP 404 with
`BookUploadNotFound`, and malformed UUIDs return HTTP 400. Storage or
database failures return HTTP 500 with `BookUploadsUnavailable`.

### Recipes

A recipe has `id` (a decimal string like receipt IDs), `title`, `source`,
`totalTimeSeconds`, `hasImage`, `createdAt` and `updatedAt`; the full recipe adds
`ingredients`, `sections` and `yield`. Amounts are exact fractions of safe integers
(`{"numerator":3,"denominator":2}`), ranges, or source wording, and step text is
kept exactly, spaces included. See the `CreateRecipeRequest` and `Recipe` schemas
in [OpenAPI](http://127.0.0.1:3000/docs) for every field.

`sections` groups the steps, in order, such as a cake and its frosting:
`[{ "title": "For the frosting", "steps": [...] }]`. Every recipe has at least
one section and every section at least one step. A lone section's `title` can
be null and is never shown; with two or more, each needs a nonblank title.
Ingredients stay one list for the whole recipe, and a step mark in any section
names one of them. Steps are numbered from 1 within each section.
`recipeWritingGuidance` in `@goho/goho-api/recipes`, also exported by
`@goho/goho-server-client/recipes`, is the shared guidance for writing sections
and steps, which the page import follows.

- `POST /recipes` saves a complete `CreateRecipeRequest` at once, with no import,
  job or AI, and returns HTTP 200 with the recipe under `data`. Its `source` is
  null and it has no photo. Titles are not unique: every call saves a new recipe.
  Invalid recipes, such as a step mark naming no ingredient, two sections
  without titles, or unsupported fields, return HTTP 400.
- `GET /recipes` lists summaries without ingredients, sections or yield, by title
  A to Z ignoring case, then newest first. `?search=` keeps recipes whose title
  contains the text, ignoring case and extra whitespace; punctuation matches
  literally, and a blank search lists every recipe. Sending `search` more than
  once returns HTTP 400.
- `GET /recipes/:recipeId` returns one full recipe as JSON, or as a printable
  PDF for `Accept: application/pdf`. The [`Accept`](#recipe-pdfs) header picks
  between them, so the response carries `Vary: Accept`.
- `GET /recipes/:recipeId/image` returns the photo's bytes with its MIME type
  (`image/jpeg`, `image/png` or `image/webp`) and `Cache-Control: private,
  no-store`. A recipe without a photo, or a missing recipe, returns HTTP 404 with
  `RecipeImageNotFound`.
- `PUT /recipes/:recipeId/image` takes a multipart upload with one `file` field
  under the [receipt upload limits](#upload-a-receipt), and makes it the recipe's only photo,
  replacing an imported or earlier one. It returns HTTP 201 when the recipe had
  no photo and HTTP 204 when it replaced one, both with no body; `hasImage` and
  `updatedAt` change with it. The image's bytes must start like a JPEG, PNG or
  WebP image, whatever its file name or MIME type, or the request returns HTTP
  400 and the photo stays. Upload limits return HTTP 413 with
  `UploadLimitExceeded`, a missing recipe HTTP 404 with `RecipeNotFound`, and a
  storage or database failure HTTP 500 with `RecipesUnavailable`; each keeps the
  previous photo. When photo changes race, the last to commit wins. A later
  import of the recipe's page keeps the photo.
- `DELETE /recipes/:recipeId/image` removes the photo and returns HTTP 204, even
  when there is none. A missing recipe returns HTTP 404 with `RecipeNotFound`.
  The replaced or removed file is deleted after the change commits; if that
  fails, the change stands and the file is left behind, with a server log entry.
- `DELETE /recipes/:recipeId` removes the recipe with every import that linked
  it and its photo, and returns HTTP 204. Queued, processing or failed imports of
  the page stay. As with receipts, a storage or commit failure after the photo is
  removed can leave the recipe without it until deletion is retried.

### Recipe PDFs

`GET /recipes/:recipeId` reads `Accept` by RFC 9110: `type/*` and `*/*`
wildcards, the most specific matching range setting each type's `q`, and `q=0`
ruling a type out. Malformed ranges and weights, such as `*/*; q=.2`, and
ranges with a quoted parameter are ignored, and so are parameters other than
`q`, such as `charset`.

- JSON stays the default: with no `Accept` or one without a single well-formed
  range (such as `,`), `*/*`, `application/*` or `application/json`, the
  response is the usual JSON.
- The higher `q` wins. When JSON and PDF tie, the type named by the more
  specific range wins, so `application/pdf, */*` and `application/pdf,
  application/*` get the PDF; ties at the same specificity, such as
  `application/json, application/pdf`, get JSON.
- The PDF comes back as HTTP 200 with
  `Content-Type: application/pdf`, `Cache-Control: private, no-store` and
  `Content-Disposition: attachment` named after the title, such as
  `tomato-basil-soup.pdf`. `filename` drops accents and other non-ASCII letters,
  falling back to `recipe.pdf`; `filename*` keeps the title's own letters when
  they differ. Names stop at 60 characters.
- A header with a well-formed range that accepts neither, such as `text/html`
  or `*/*;q=0`, returns HTTP 406 with
  `RecipeNotAcceptable`. A missing recipe returns HTTP 404 with `RecipeNotFound`,
  and a database or drawing failure HTTP 500 with `RecipesUnavailable`.
- The PDF is drawn on request and never stored; see
  [recipe PDFs](./CONTRIBUTING.md#recipe-pdfs) for its layout. A photo whose
  file can't be read is logged and left out. Each server process draws one PDF
  at a time; other PDF requests wait their turn, and JSON requests don't wait.

The typed client's `recipes.get` returns the JSON or PDF union, decoded by the
response `Content-Type`. It sends no specific `Accept`, so it gets JSON; build a
client whose `HttpClient` sets `Accept: application/pdf` to download the PDF.

### Recipe imports

`POST /recipe-uploads` takes `{"source":{"kind":"url","url":"https://..."}}`: an
http or https URL without a username or password, up to 2048 UTF-8 bytes. It is
trimmed and otherwise kept as sent; the server fetches it later, never during the
request, and only public addresses.

Every submission returns HTTP 202 with a new queued import under `data`, with
its own job, even for a page submitted, imported or failed before. When the
page, compared without its fragment, is already saved as a recipe, the job
links that recipe without fetching the page or calling OpenAI; the recipe keeps
the URL it was first saved from as its `source`.

`GET /recipe-uploads` lists imports newest first, and `GET
/recipe-uploads/:uploadId` returns one. Each has `status` (`queued`,
`processing`, `succeeded`, or `failed`), the `recipeId` after success, and a
`failureCode` after failure: `page_unavailable`, `no_recipe_found`,
`ambiguous_recipe`, `incomplete_recipe`, `processing_failed`,
`recipe_creation_failed`, or `internal_error`.

`DELETE /recipe-uploads/:uploadId` removes a failed import with HTTP 204. It is
not needed before sending the page again. Other statuses return HTTP 409 with
`RecipeUploadConflict`; delete the recipe to remove its successful imports.
There is no retry or cancel.

Recipe failures use the same `application/problem+json` shape as receipts, with
the same rules for `type` and private details. Malformed IDs and invalid bodies
return HTTP 400 with a validation problem.

| HTTP | `type`                                    | Client error               | Meaning                                               |
| ---- | ----------------------------------------- | -------------------------- | ----------------------------------------------------- |
| 404  | `goho:problem:recipe-not-found`           | `RecipeNotFound`           | No recipe has this ID.                                |
| 404  | `goho:problem:recipe-image-not-found`     | `RecipeImageNotFound`      | The recipe is missing or has no photo on file.        |
| 500  | `goho:problem:recipes-unavailable`        | `RecipesUnavailable`       | Recipes or their photos could not be read or changed. |
| 404  | `goho:problem:recipe-upload-not-found`    | `RecipeUploadNotFound`     | No recipe import has this ID.                         |
| 409  | `goho:problem:recipe-upload-conflict`     | `RecipeUploadConflict`     | The import has not failed, so it cannot be deleted.   |
| 500  | `goho:problem:recipe-uploads-unavailable` | `RecipeUploadsUnavailable` | Imports could not be saved, queued, read, or deleted. |
