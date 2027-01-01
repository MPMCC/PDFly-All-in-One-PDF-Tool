package com.example.data.model

import androidx.compose.runtime.Immutable

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class ReaderTheme(val label: String) {
    LIGHT("Paper"),
    SEPIA("Sepia"),
    DARK("Slate"),
    NIGHT("Night"),
}

enum class AnnotationType {
    HIGHLIGHT,
    UNDERLINE,
    STRIKETHROUGH,
    FREEHAND,
    NOTE,
    SHAPE_RECT,
    SHAPE_CIRCLE,
    CALLOUT,
    SIGNATURE,
}

enum class CompressionLevel(val label: String, val detail: String, val dpi: Int, val jpegQuality: Int) {
    LOW("Low", "Best visual clarity", 150, 82),
    MEDIUM("Medium", "Balanced size & crisp text", 120, 62),
    HIGH("High", "Smallest file for email", 92, 42),
}

enum class ScanFilter(val label: String) {
    ORIGINAL("Original"),
    MAGIC_COLOR("Enhanced"),
    GRAYSCALE("Grayscale"),
    BLACK_WHITE("Crisp B&W"),
}

enum class SortOption(val label: String) {
    RECENT("Recent"),
    NAME("Name A-Z"),
    SIZE("Largest"),
    PAGES("Most Pages"),
}

enum class LibraryFilter(val label: String) {
    ALL("All Files"),
    RECENT("Recent"),
    STARRED("Starred"),
    SCANNED("Scanned"),
    FORMS("Forms"),
    LOCKED("Locked"),
    ANNOTATED("Marked"),
}

enum class ProPlan(val label: String, val price: String, val sublabel: String) {
    FREE("Free", "$0", "Ad-supported"),
    MONTHLY("Monthly", "$4.99", "per month"),
    YEARLY("Yearly", "$29.99", "per year · Save 50%"),
    LIFETIME("Lifetime", "$59.99", "one-time purchase"),
}

object FreemiumLimits {
    const val FREE_DAILY_UTILITY_LIMIT = 2
    const val FREE_SIGNATURE_LIMIT = 1
    const val FREE_SCAN_BATCH_LIMIT = 1
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    PNG("Images (PNG)", "png", "image/png"),
    JPG("Images (JPG)", "jpg", "image/jpeg"),
    DOCX("Word (.docx)", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    XLSX("Excel (.xlsx)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PPTX("Slides (.pptx)", "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
    TXT("Plain Text (.txt)", "txt", "text/plain"),
}

@Immutable
data class PointFNormalized(
    val x: Float,
    val y: Float,
)

@Immutable
data class RectNormalized(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

@Immutable
data class PdfFormField(
    val name: String,
    val label: String,
    val type: FormFieldType,
    val value: String,
    val options: List<String> = emptyList(),
    val pageIndex: Int = 0,
)

enum class FormFieldType {
    TEXT,
    CHECKBOX,
    RADIO,
    DROPDOWN,
}

@Immutable
data class PdfSearchMatch(
    val pageIndex: Int,
    val snippet: String,
    val matchCount: Int,
)

@Immutable
data class PageManagerItem(
    val id: String,
    val originalIndex: Int,
    val rotationDegrees: Int = 0,
    val selected: Boolean = false,
)

@Immutable
data class ScannedPage(
    val id: String,
    val sourcePath: String,
    val processedPath: String,
    val filter: ScanFilter = ScanFilter.MAGIC_COLOR,
    val rotationDegrees: Int = 0,
    val cropLeft: Float = 0.0f,
    val cropTop: Float = 0.0f,
    val cropRight: Float = 1.0f,
    val cropBottom: Float = 1.0f,
    val extractedText: String = "",
)

@Immutable
data class StorageStats(
    val pdfBytes: Long = 0L,
    val thumbnailBytes: Long = 0L,
    val exportBytes: Long = 0L,
    val signatureBytes: Long = 0L,
    val documentCount: Int = 0,
) {
    val totalBytes: Long get() = pdfBytes + thumbnailBytes + exportBytes + signatureBytes
}
