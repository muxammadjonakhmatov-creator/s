package uz.pdf.studio.domain

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object PdfEngine {

    private fun createScanPaint(): Paint {
        val cm = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.35f
        val brightness = -25f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(contrastMatrix)
        return Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
    }

    suspend fun buildPdfFromPhotos(
        photos: List<PhotoItem>,
        outputFile: File,
        pageFormat: PageFormat,
        scanFilter: Boolean,
        onProgress: (Int, Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            outputFile.parentFile?.mkdirs()
            val document = PdfDocument()
            val paint = if (scanFilter) createScanPaint() else Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            try {
                val total = photos.size
                photos.forEachIndexed { index, item ->
                    onProgress(index + 1, total)
                    val bitmap = BitmapFactory.decodeFile(item.filePath)
                        ?: error("Rasmni o‘qib bo‘lmadi: ${item.name}")

                    try {
                        val pageWidth: Int
                        val pageHeight: Int
                        val destRect: Rect

                        if (pageFormat == PageFormat.A4) {
                            pageWidth = 595
                            pageHeight = 842
                            val scale = minOf(
                                pageWidth.toFloat() / bitmap.width.toFloat(),
                                pageHeight.toFloat() / bitmap.height.toFloat()
                            )
                            val drawW = (bitmap.width * scale).toInt()
                            val drawH = (bitmap.height * scale).toInt()
                            val left = (pageWidth - drawW) / 2
                            val top = (pageHeight - drawH) / 2
                            destRect = Rect(left, top, left + drawW, top + drawH)
                        } else {
                            val maxSide = 1600f
                            val scale = minOf(1f, maxSide / maxOf(bitmap.width, bitmap.height))
                            pageWidth = (bitmap.width * scale).toInt().coerceAtLeast(1)
                            pageHeight = (bitmap.height * scale).toInt().coerceAtLeast(1)
                            destRect = Rect(0, 0, pageWidth, pageHeight)
                        }

                        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                        val page = document.startPage(pageInfo)
                        page.canvas.drawColor(Color.WHITE)
                        page.canvas.drawBitmap(bitmap, null, destRect, paint)
                        document.finishPage(page)
                    } finally {
                        bitmap.recycle()
                    }
                }

                FileOutputStream(outputFile).use { out ->
                    document.writeTo(out)
                }
            } finally {
                document.close()
            }
            outputFile
        }
    }

    suspend fun getPdfPageCount(pdfFile: File): Int = withContext(Dispatchers.IO) {
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        }.getOrDefault(0)
    }

    suspend fun compressPdf(
        inputFile: File,
        outputFile: File,
        preset: CompressionPreset,
        grayscale: Boolean,
        onProgress: (Int, Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            outputFile.parentFile?.mkdirs()
            val outDocument = PdfDocument()
            val scanPaint = if (grayscale) createScanPaint() else Paint(Paint.ANTI_ALIAS_FLAG)

            try {
                ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val total = renderer.pageCount
                        for (i in 0 until total) {
                            onProgress(i + 1, total)
                            renderer.openPage(i).use { srcPage ->
                                val w = (srcPage.width * preset.scaleFactor).toInt().coerceAtLeast(200)
                                val h = (srcPage.height * preset.scaleFactor).toInt().coerceAtLeast(200)
                                val rawBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                rawBitmap.eraseColor(Color.WHITE)
                                srcPage.render(rawBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                val processedBitmap = if (grayscale) {
                                    val grayBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    Canvas(grayBmp).drawBitmap(rawBitmap, 0f, 0f, scanPaint)
                                    rawBitmap.recycle()
                                    grayBmp
                                } else {
                                    rawBitmap
                                }

                                val jpegBytes = ByteArrayOutputStream().use { baos ->
                                    processedBitmap.compress(Bitmap.CompressFormat.JPEG, preset.jpegQuality, baos)
                                    baos.toByteArray()
                                }
                                processedBitmap.recycle()

                                val compressedBmp = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                                try {
                                    val pageInfo = PdfDocument.PageInfo.Builder(w, h, i + 1).create()
                                    val outPage = outDocument.startPage(pageInfo)
                                    outPage.canvas.drawBitmap(compressedBmp, 0f, 0f, null)
                                    outDocument.finishPage(outPage)
                                } finally {
                                    compressedBmp.recycle()
                                }
                            }
                        }
                    }
                }

                FileOutputStream(outputFile).use { out ->
                    outDocument.writeTo(out)
                }
            } finally {
                outDocument.close()
            }
            outputFile
        }
    }
}
