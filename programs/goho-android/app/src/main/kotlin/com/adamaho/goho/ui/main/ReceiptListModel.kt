package com.adamaho.goho.ui.main

import com.adamaho.goho.api.generated.model.Receipt
import com.adamaho.goho.api.generated.model.ReceiptUploadStatus
import com.adamaho.goho.api.generated.model.ReceiptUploadsList200ResponseDataInner
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

enum class ReceiptListStatus {
    Processed,
    Processing,
    NotProcessed,
}

data class ReceiptListEntry(
    val key: String,
    val receiptId: String?,
    val merchant: String?,
    val date: LocalDate?,
    val uploadedAt: Instant?,
    val total: String?,
    val currency: String?,
    val status: ReceiptListStatus,
    val uploadId: java.util.UUID? = null,
)

enum class ReceiptDatePeriod {
    Today,
    Yesterday,
    ThisWeek,
    LastWeek,
    Month,
    Unknown,
}

data class ReceiptDateGroup(val period: ReceiptDatePeriod, val month: YearMonth? = null)

data class ReceiptListSection(val group: ReceiptDateGroup, val entries: List<ReceiptListEntry>)

fun receiptListEntries(
    receipts: List<Receipt>,
    uploads: List<ReceiptUploadsList200ResponseDataInner>,
    zone: ZoneId,
): List<ReceiptListEntry> {
    val completed =
        uploads.filter { it.status == ReceiptUploadStatus.succeeded }.associateBy { it.receiptId }
    val saved = receipts.map { receipt ->
        val upload = completed[receipt.id]
        ReceiptListEntry(
            key = upload?.let { "upload:${it.id}" } ?: "receipt:${receipt.id}",
            receiptId = receipt.id,
            merchant = receipt.storeName,
            date = runCatching { LocalDate.parse(receipt.receiptDate) }.getOrNull(),
            uploadedAt = upload?.let { uploadInstant(it.createdAt) },
            total = receipt.total,
            currency = receipt.currency,
            status = ReceiptListStatus.Processed,
        )
    }
    val unfinished =
        uploads
            .filter { it.status != ReceiptUploadStatus.succeeded }
            .map { upload ->
                val instant = uploadInstant(upload.createdAt)
                ReceiptListEntry(
                    key = "upload:${upload.id}",
                    uploadId = upload.id,
                    receiptId = null,
                    merchant = null,
                    date = instant?.atZone(zone)?.toLocalDate(),
                    uploadedAt = instant,
                    total = null,
                    currency = null,
                    status =
                        if (upload.status == ReceiptUploadStatus.failed)
                            ReceiptListStatus.NotProcessed
                        else ReceiptListStatus.Processing,
                )
            }
    // Stable sorts keep the server's newest-created-first order on ties, such as manual receipts.
    val newestScans = unfinished.sortedByDescending { it.uploadedAt }
    return newestScans.filter { it.status == ReceiptListStatus.NotProcessed } +
        newestScans.filter { it.status == ReceiptListStatus.Processing } +
        saved.sortedWith(
            compareByDescending<ReceiptListEntry> { it.date }.thenByDescending { it.uploadedAt },
        )
}

/** Saved receipts' day and week groups, in [entries]' order; scans have no heading. */
fun receiptListSections(
    entries: List<ReceiptListEntry>,
    today: LocalDate,
    locale: Locale,
): List<ReceiptListSection> {
    val weekStart =
        today.with(TemporalAdjusters.previousOrSame(WeekFields.of(locale).firstDayOfWeek))
    return entries
        .filter { it.status == ReceiptListStatus.Processed }
        .groupBy { entry ->
            val date = entry.date
            when {
                date == null -> ReceiptDateGroup(ReceiptDatePeriod.Unknown)
                date == today -> ReceiptDateGroup(ReceiptDatePeriod.Today)
                date == today.minusDays(1) -> ReceiptDateGroup(ReceiptDatePeriod.Yesterday)
                date in weekStart..today -> ReceiptDateGroup(ReceiptDatePeriod.ThisWeek)
                date >= weekStart.minusWeeks(1) && date < weekStart ->
                    ReceiptDateGroup(ReceiptDatePeriod.LastWeek)
                else -> ReceiptDateGroup(ReceiptDatePeriod.Month, YearMonth.from(date))
            }
        }
        .map { (group, rows) -> ReceiptListSection(group, rows) }
}

/** Shared display formatting; preserve server precision in data and round only for display. */
fun receiptAmount(value: String?, locale: Locale): String {
    val amount = value?.toBigDecimalOrNull() ?: return "—"
    return NumberFormat.getNumberInstance(locale)
        .apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            roundingMode = RoundingMode.HALF_EVEN
            isGroupingUsed = true
        }
        .format(amount)
}

/** PostgreSQL timestamptz::text uses a space separator and may shorten offsets to +00. */
internal fun uploadInstant(value: String): Instant? = runCatching {
    val timestamp = value.trim().replaceFirst(' ', 'T')
    val normalized =
        if (Regex("[+-]\\d{2}$").containsMatchIn(timestamp)) "$timestamp:00" else timestamp
    OffsetDateTime.parse(normalized).toInstant()
}
    .getOrNull()
