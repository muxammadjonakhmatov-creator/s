package uz.pdf.studio.domain

enum class MainTab(val title: String) {
    CREATE("Rasmlardan PDF"),
    COMPRESS("PDF Siqish"),
    PROJECTS("Loyihalar")
}

enum class PageFormat(val label: String) {
    ORIGINAL("Asl o‘lcham"),
    A4("A4")
}

enum class CompressionPreset(
    val title: String,
    val subtitle: String,
    val scaleFactor: Float,
    val jpegQuality: Int,
    val estimatedRatio: Float
) {
    HIGH("Yuqori sifat", "200 DPI · JPEG 80%. Mayda matn va chizmalar tiniq qoladi.", 1.4f, 80, 0.45f),
    BALANCED("Muvozanatli", "150 DPI · JPEG 66%. O‘qishga qulay, hajmi keskin kichrayadi.", 1.0f, 66, 0.24f),
    MAX("Maksimal siqish", "110 DPI · JPEG 48%. Telegram va Email limitlari uchun ideal.", 0.72f, 48, 0.11f)
}

data class PhotoItem(
    val id: String,
    val projectId: String,
    val orderIndex: Int,
    val filePath: String,
    val thumbPath: String,
    val name: String,
    val sizeBytes: Long
)

data class PdfProject(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pageFormat: PageFormat = PageFormat.ORIGINAL,
    val scanFilter: Boolean = false,
    val photoCount: Int = 0,
    val originalPdfPath: String? = null,
    val originalPdfSizeBytes: Long = 0L,
    val originalPdfPages: Int = 0,
    val compressedPdfPath: String? = null,
    val compressedPdfSizeBytes: Long = 0L
)

data class CompressTarget(
    val projectId: String? = null,
    val name: String,
    val pdfPath: String,
    val pageCount: Int,
    val originalSizeBytes: Long
)

object ProjectNameResolver {
    data class Result(val finalName: String, val wasRenamed: Boolean)

    fun resolveUniqueName(rawName: String, existingNames: Collection<String>): Result {
        val base = rawName.trim()
        require(base.isNotEmpty()) { "Fayl nomi bo‘sh bo‘lishi mumkin emas" }
        val existingLower = existingNames.map { it.trim().lowercase() }.toSet()
        if (base.lowercase() !in existingLower) {
            return Result(base, wasRenamed = false)
        }
        var counter = 1
        while ("$base$counter".lowercase() in existingLower) {
            counter++
        }
        return Result("$base$counter", wasRenamed = true)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} KB"
    val mb = kb / 1024.0
    return String.format("%.1f MB", mb)
}
