package com.adamaho.goho.api.generated

import com.adamaho.goho.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import okhttp3.ResponseBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.adamaho.goho.api.generated.model.BadRequestProblemEncoded
import com.adamaho.goho.api.generated.model.CreateReceiptRequest
import com.adamaho.goho.api.generated.model.PatchReceiptItemRequest
import com.adamaho.goho.api.generated.model.PatchReceiptRequest
import com.adamaho.goho.api.generated.model.ReceiptImageNotFound
import com.adamaho.goho.api.generated.model.ReceiptItemNotFound
import com.adamaho.goho.api.generated.model.ReceiptNotFound
import com.adamaho.goho.api.generated.model.ReceiptsCreate200Response
import com.adamaho.goho.api.generated.model.ReceiptsGet200Response
import com.adamaho.goho.api.generated.model.ReceiptsList200Response
import com.adamaho.goho.api.generated.model.ReceiptsList500Response
import com.adamaho.goho.api.generated.model.ReceiptsPatchItem200Response

interface ReceiptsApi {
    /**
     * POST receipts
     * Create a receipt
     * Creates the receipt and items in one clean play, adding any unfamiliar item category to the roster. Every call saves a new receipt.
     * Responses:
     *  - 200: Success
     *  - 400: Bad Request
     *  - 500: Receipt validation or persistence missed the net. | Internal Server Error
     *
     * @param createReceiptRequest 
     * @return [ReceiptsCreate200Response]
     */
    @POST("receipts")
    suspend fun receiptsCreate(@Body createReceiptRequest: CreateReceiptRequest): Response<ReceiptsCreate200Response>

    /**
     * DELETE receipts/{receiptId}
     * Delete a receipt
     * Permanently removes the receipt, items, upload record, original image, and extraction data. Returns no body after a clean finish.
     * Responses:
     *  - 204: <No Content>
     *  - 400: Bad Request
     *  - 404: No receipt is wearing that number, bud.
     *  - 500: The server could not delete this receipt and its stored image. | Internal Server Error
     *
     * @param receiptId 
     * @return [Unit]
     */
    @DELETE("receipts/{receiptId}")
    suspend fun receiptsDelete(@Path("receiptId") receiptId: kotlin.String): Response<Unit>

    /**
     * GET receipts/{receiptId}
     * Get a receipt
     * Brings back one saved receipt with its items lined up by position.
     * Responses:
     *  - 200: Success
     *  - 400: Bad Request
     *  - 404: No receipt is wearing that number, bud.
     *  - 500: The server could not retrieve this receipt. | Internal Server Error
     *
     * @param receiptId 
     * @return [ReceiptsGet200Response]
     */
    @GET("receipts/{receiptId}")
    suspend fun receiptsGet(@Path("receiptId") receiptId: kotlin.String): Response<ReceiptsGet200Response>

    /**
     * GET receipts/{receiptId}/image
     * Get a receipt image
     * Returns the scanned image for an uploaded receipt. Manually created receipts may not have one.
     * Responses:
     *  - 200: Success
     *  - 400: Bad Request
     *  - 404: No scanned image is linked to this receipt, bud.
     *  - 500: The server could not retrieve this receipt image. | Internal Server Error
     *
     * @param receiptId 
     * @return [ResponseBody]
     */
    @GET("receipts/{receiptId}/image")
    suspend fun receiptsGetImage(@Path("receiptId") receiptId: kotlin.String): Response<ResponseBody>

    /**
     * GET receipts
     * List receipts
     * Pulls saved receipts off the bench, newest first, with their items in position order. Add &#x60;search&#x60; to keep only receipts whose store name contains that text.
     * Responses:
     *  - 200: Success
     *  - 400: Bad Request
     *  - 500: The server could not pull the receipts off the bench. | Internal Server Error
     *
     * @param search  (optional)
     * @return [ReceiptsList200Response]
     */
    @GET("receipts")
    suspend fun receiptsList(@Query("search") search: kotlin.String? = null): Response<ReceiptsList200Response>

    /**
     * PATCH receipts/{receiptId}
     * Correct receipt details
     * Updates the supplied store name or receipt date and returns the complete receipt. Amounts, currency, and items stay on the bench.
     * Responses:
     *  - 200: Success
     *  - 400: Bad Request
     *  - 404: No receipt is wearing that number, bud.
     *  - 500: The server could not save this correction; nothing changed. | Internal Server Error
     *
     * @param receiptId 
     * @param patchReceiptRequest 
     * @return [ReceiptsGet200Response]
     */
    @PATCH("receipts/{receiptId}")
    suspend fun receiptsPatch(@Path("receiptId") receiptId: kotlin.String, @Body patchReceiptRequest: PatchReceiptRequest): Response<ReceiptsGet200Response>

    /**
     * PATCH receipts/{receiptId}/items/{itemId}
     * Correct a receipt item
     * Updates the supplied name or category of one existing item and returns just that saved item. An unfamiliar category name joins the roster. Its amount, position, and the rest of the lineup stay put.
     * Responses:
     *  - 200: Success
     *  - 400: Bad Request
     *  - 404: That receipt has no item wearing this number, bud.
     *  - 500: The server could not save this correction; nothing changed. | Internal Server Error
     *
     * @param receiptId 
     * @param itemId 
     * @param patchReceiptItemRequest 
     * @return [ReceiptsPatchItem200Response]
     */
    @PATCH("receipts/{receiptId}/items/{itemId}")
    suspend fun receiptsPatchItem(@Path("receiptId") receiptId: kotlin.String, @Path("itemId") itemId: kotlin.String, @Body patchReceiptItemRequest: PatchReceiptItemRequest): Response<ReceiptsPatchItem200Response>

}
