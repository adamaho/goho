package com.adamaho.goho.ui.main

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.scale
import com.adamaho.goho.R
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.skeleton
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * A bounded receipt-photo, book-cover or recipe-photo cache keyed by record ID. Only decoded images
 * are kept, so a missing, failed or undecodable image is requested again the next time its row
 * needs it. [decode] turns fetched bytes into a bitmap that just covers [box], the row's thumbnail
 * size, on this screen; recipes pass their own, upright by EXIF orientation.
 *
 * With [keepCompressed], each fetched thumbnail is also kept as a small lossy WebP (alpha kept,
 * already upright) within 1/32 of the heap limit, so a thumbnail evicted from the bitmap budget is
 * decoded again on this device rather than fetched again. Recipes use it for their photos, which
 * are decoded larger than the row for the details hero preview; receipts and books don't.
 */
internal class ThumbnailCache(
    box: DpSize,
    private val decode: (ByteArray, IntSize) -> Bitmap? = ::decodeThumbnail,
    keepCompressed: Boolean = false,
    private val loadImage: suspend (String) -> ByteArray?,
) {
    /** [box] in this screen's pixels, the size decoded and stored thumbnails cover. */
    val target: IntSize =
        Resources.getSystem().displayMetrics.density.let {
            IntSize((box.width.value * it).roundToInt(), (box.height.value * it).roundToInt())
        }
    // Each of the three caches (receipts, books, recipes) may use 1/16 of the heap limit, so
    // together they stay within 3/16; pixels live outside the Java heap, which this only measures.
    private val cache =
        object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 16).toInt()) {
            override fun sizeOf(key: String, value: Bitmap) = value.byteCount
        }
    // Compressed copies live on the Java heap, so this budget is what they actually cost.
    private val compressed =
        if (keepCompressed)
            object : LruCache<String, ByteArray>((Runtime.getRuntime().maxMemory() / 32).toInt()) {
                override fun sizeOf(key: String, value: ByteArray) = value.size
            }
        else null
    private val requests = Semaphore(3)

    /** An already loaded image, without waiting, so a lifted cover starts from the row's image. */
    fun peek(id: String): Bitmap? = cache.get(id)

    /** Stores a photo sent from this device, so its row shows it without fetching it back. */
    suspend fun put(id: String, bitmap: Bitmap) {
        cache.put(id, bitmap)
        keep(id, bitmap)
    }

    suspend fun get(id: String): Bitmap? =
        withContext(Dispatchers.IO) {
            cache.get(id)?.let {
                return@withContext it
            }
            // A thumbnail kept compressed decodes here without waiting for a fetch slot.
            compressed?.get(id)?.let { bytes ->
                decode(bytes, target)?.let {
                    cache.put(id, it)
                    return@withContext it
                }
            }
            requests.withPermit {
                cache.get(id)?.let {
                    return@withPermit it
                }
                val bitmap =
                    try {
                        loadImage(id)?.let { decode(it, target) }
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        null
                    }
                bitmap?.also {
                    cache.put(id, it)
                    keep(id, it)
                }
            }
        }

    /**
     * Keeps [bitmap] compressed when this cache does; a copy too large for the budget is skipped.
     */
    private suspend fun keep(id: String, bitmap: Bitmap) {
        val store = compressed ?: return
        val bytes =
            withContext(Dispatchers.Default) {
                ByteArrayOutputStream()
                    .also { bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 90, it) }
                    .toByteArray()
            }
        if (bytes.size < store.maxSize()) store.put(id, bytes)
    }
}

/**
 * Decodes a receipt photo or book cover for its row at [thumbnailSize], ignoring EXIF orientation
 * as before: sampled by the largest power of two that stays at least that size, then scaled to it.
 */
private fun decodeThumbnail(bytes: ByteArray, target: IntSize): Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    val width = options.outWidth
    val height = options.outHeight
    if (width <= 0 || height <= 0) return null
    val size = thumbnailSize(width, height, target)
    var sample = 1
    while (width / (sample * 2) >= size.width && height / (sample * 2) >= size.height) sample *= 2
    options.inJustDecodeBounds = false
    options.inSampleSize = sample
    val sampled = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    return sampled.scale(size.width, size.height)
}

/**
 * The size a [width]×[height] image is decoded to for a row: the smallest that covers [target], as
 * rows crop to fill, never enlarged and never over [maxEdge] pixels (384 by default) on its longest
 * side, so a very long receipt stays small.
 */
internal fun thumbnailSize(width: Int, height: Int, target: IntSize, maxEdge: Int = 384): IntSize {
    val cover = maxOf(target.width.toFloat() / width, target.height.toFloat() / height)
    val scale = minOf(1f, cover, maxEdge.toFloat() / maxOf(width, height))
    return IntSize(
        (width * scale).roundToInt().coerceAtLeast(1),
        (height * scale).roundToInt().coerceAtLeast(1),
    )
}

/**
 * Decodes a full-size photo for receipt details and the book overlay, sampled down to at most
 * 4096px on its longest side and 8MP in total. Null when the bytes aren't an image.
 */
internal suspend fun decodePhoto(bytes: ByteArray): ImageBitmap? =
    withContext(Dispatchers.Default) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (maxOf(bounds.outWidth, bounds.outHeight) <= 0) return@withContext null
        val options =
            BitmapFactory.Options().apply {
                inSampleSize = photoSampleSize(bounds.outWidth, bounds.outHeight)
            }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }

/** The power-of-two sampling that keeps a full-size photo within 4096px and 8MP. */
internal fun photoSampleSize(width: Int, height: Int): Int =
    generateSequence(1) { it * 2 }
        .first {
            maxOf(width, height) / it <= 4096 && width.toLong() * height / it / it <= 8_000_000
        }

@Composable
internal fun ReceiptThumbnail(
    receiptId: String?,
    status: ReceiptListStatus,
    thumbnails: ThumbnailCache,
) {
    var visible by remember { mutableStateOf(false) }
    // A photo already loaded shows at once, so a row composed as it scrolls in doesn't flash the
    // placeholder.
    val cached = remember(receiptId, thumbnails) { receiptId?.let(thumbnails::peek) }
    val bitmap by
        produceState(cached, receiptId, visible, thumbnails) {
            // Keep a loaded photo while off screen so it doesn't flash the placeholder on return.
            value =
                when {
                    receiptId == null -> null
                    cached != null -> cached
                    visible -> thumbnails.get(receiptId)
                    else -> value
                }
        }
    val image = bitmap
    ReceiptThumbnail(
        image = remember(image) { image?.asImageBitmap() },
        status = status,
        // Only a photo still to load watches whether the row is on screen.
        modifier =
            if (receiptId != null && image == null)
                Modifier.onGloballyPositioned { visible = !it.boundsInWindow().isEmpty }
            else Modifier,
    )
}

/** Reuse an already loaded details photo without fetching or decoding it again. */
@Composable
internal fun ReceiptThumbnail(
    image: ImageBitmap?,
    status: ReceiptListStatus,
    modifier: Modifier = Modifier,
) {
    val c = GohoTheme.colors
    val shape = GohoShapes.thumb
    val background =
        when (status) {
            ReceiptListStatus.Processed -> c.surfaceMuted
            ReceiptListStatus.Processing -> c.accentContainer
            ReceiptListStatus.NotProcessed -> c.attentionContainer
        }
    Box(
        modifier
            .size(GohoSpacing.thumbWidth, GohoSpacing.thumbHeight)
            .clip(shape)
            .skeleton(block = true)
            .background(background)
            .border(GohoSpacing.hairline, c.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else ReceiptPlaceholder(status)
    }
}

/** The photo's stand-in: the receipt, or the processing or warning mark while it needs one. */
@Composable
private fun ReceiptPlaceholder(status: ReceiptListStatus) {
    val c = GohoTheme.colors
    Icon(
        painterResource(
            when (status) {
                ReceiptListStatus.Processed -> R.drawable.ic_receipt
                ReceiptListStatus.Processing -> R.drawable.ic_processing
                ReceiptListStatus.NotProcessed -> R.drawable.ic_warning
            },
        ),
        contentDescription = null,
        tint =
            when (status) {
                ReceiptListStatus.Processed -> c.textSecondary
                ReceiptListStatus.Processing -> c.onAccentContainer
                ReceiptListStatus.NotProcessed -> c.attention
            },
        modifier = Modifier.size(GohoSpacing.coverIcon),
    )
}
