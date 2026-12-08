package uz.pdf.studio.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uz.pdf.studio.domain.PageFormat
import uz.pdf.studio.domain.PdfProject
import uz.pdf.studio.domain.PhotoItem
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ProjectRepository(private val context: Context) {

    private val rootDir = File(context.filesDir, "projects").apply { mkdirs() }
    private val indexFile = File(context.filesDir, "projects_index.json")

    suspend fun loadProjects(): List<PdfProject> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PdfProject(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt"),
                            pageFormat = runCatching { PageFormat.valueOf(o.optString("pageFormat", "ORIGINAL")) }.getOrDefault(PageFormat.ORIGINAL),
                            scanFilter = o.optBoolean("scanFilter", false),
                            photoCount = o.optInt("photoCount", 0),
                            originalPdfPath = o.optString("originalPdfPath").takeIf { it.isNotEmpty() },
                            originalPdfSizeBytes = o.optLong("originalPdfSizeBytes", 0L),
                            originalPdfPages = o.optInt("originalPdfPages", 0),
                            compressedPdfPath = o.optString("compressedPdfPath").takeIf { it.isNotEmpty() },
                            compressedPdfSizeBytes = o.optLong("compressedPdfSizeBytes", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    suspend fun saveProjects(projects: List<PdfProject>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        projects.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
                put("pageFormat", p.pageFormat.name)
                put("scanFilter", p.scanFilter)
                put("photoCount", p.photoCount)
                put("originalPdfPath", p.originalPdfPath ?: "")
                put("originalPdfSizeBytes", p.originalPdfSizeBytes)
                put("originalPdfPages", p.originalPdfPages)
                put("compressedPdfPath", p.compressedPdfPath ?: "")
                put("compressedPdfSizeBytes", p.compressedPdfSizeBytes)
            })
        }
        indexFile.writeText(arr.toString())
    }

    fun getProjectDir(projectId: String): File = File(rootDir, projectId).apply { mkdirs() }

    suspend fun loadPhotos(projectId: String): List<PhotoItem> = withContext(Dispatchers.IO) {
        val metaFile = File(getProjectDir(projectId), "photos.json")
        if (!metaFile.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(metaFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val fp = o.getString("filePath")
                    if (File(fp).exists()) {
                        add(
                            PhotoItem(
                                id = o.getString("id"),
                                projectId = o.getString("projectId"),
                                orderIndex = o.getInt("orderIndex"),
                                filePath = fp,
                                thumbPath = o.getString("thumbPath"),
                                name = o.getString("name"),
                                sizeBytes = o.getLong("sizeBytes")
                            )
                        )
                    }
                }
            }.sortedBy { it.orderIndex }
        }.getOrDefault(emptyList())
    }

    suspend fun savePhotos(projectId: String, photos: List<PhotoItem>) = withContext(Dispatchers.IO) {
        val metaFile = File(getProjectDir(projectId), "photos.json")
        val arr = JSONArray()
        photos.forEachIndexed { idx, ph ->
            arr.put(JSONObject().apply {
                put("id", ph.id)
                put("projectId", ph.projectId)
                put("orderIndex", idx)
                put("filePath", ph.filePath)
                put("thumbPath", ph.thumbPath)
                put("name", ph.name)
                put("sizeBytes", ph.sizeBytes)
            })
        }
        metaFile.writeText(arr.toString())
    }

    suspend fun importImageUri(projectId: String, uri: Uri, displayName: String, orderIndex: Int): PhotoItem? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > 2200) sample *= 2

                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    ?: return@withContext null

                val scale = minOf(1f, 1800f / maxOf(decoded.width, decoded.height))
                val fullBmp = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true
                    ).also { if (it != decoded) decoded.recycle() }
                } else decoded

                val projDir = getProjectDir(projectId)
                val photoId = "ph_${UUID.randomUUID().toString().take(8)}"
                val fullFile = File(projDir, "$photoId.jpg")
                FileOutputStream(fullFile).use { fullBmp.compress(Bitmap.CompressFormat.JPEG, 86, it) }

                val tScale = minOf(1f, 360f / maxOf(fullBmp.width, fullBmp.height))
                val thumbBmp = Bitmap.createScaledBitmap(
                    fullBmp,
                    (fullBmp.width * tScale).toInt().coerceAtLeast(1),
                    (fullBmp.height * tScale).toInt().coerceAtLeast(1),
                    true
                )
                val thumbFile = File(projDir, "${photoId}_thumb.jpg")
                FileOutputStream(thumbFile).use { thumbBmp.compress(Bitmap.CompressFormat.JPEG, 74, it) }

                fullBmp.recycle()
                thumbBmp.recycle()

                PhotoItem(
                    id = photoId,
                    projectId = projectId,
                    orderIndex = orderIndex,
                    filePath = fullFile.absolutePath,
                    thumbPath = thumbFile.absolutePath,
                    name = displayName,
                    sizeBytes = fullFile.length()
                )
            }.getOrNull()
        }

    suspend fun cropAndRotatePhoto(
        photo: PhotoItem,
        leftNorm: Float,
        topNorm: Float,
        rightNorm: Float,
        bottomNorm: Float,
        rotationDeg: Int
    ): PhotoItem? = withContext(Dispatchers.IO) {
        runCatching {
            val orig = BitmapFactory.decodeFile(photo.filePath) ?: return@withContext null
            val rotated = if (rotationDeg % 360 != 0) {
                val m = Matrix().apply { postRotate(rotationDeg.toFloat()) }
                Bitmap.createBitmap(orig, 0, 0, orig.width, orig.height, m, true).also {
                    if (it != orig) orig.recycle()
                }
            } else orig

            val sx = (leftNorm.coerceIn(0f, 0.9f) * rotated.width).toInt()
            val sy = (topNorm.coerceIn(0f, 0.9f) * rotated.height).toInt()
            val ex = (rightNorm.coerceIn(leftNorm + 0.05f, 1f) * rotated.width).toInt()
            val ey = (bottomNorm.coerceIn(topNorm + 0.05f, 1f) * rotated.height).toInt()

            val cropped = Bitmap.createBitmap(rotated, sx, sy, (ex - sx).coerceAtLeast(20), (ey - sy).coerceAtLeast(20))
            if (cropped != rotated) rotated.recycle()

            val fullFile = File(photo.filePath)
            FileOutputStream(fullFile).use { cropped.compress(Bitmap.CompressFormat.JPEG, 88, it) }

            val tScale = minOf(1f, 360f / maxOf(cropped.width, cropped.height))
            val thumbBmp = Bitmap.createScaledBitmap(
                cropped,
                (cropped.width * tScale).toInt().coerceAtLeast(1),
                (cropped.height * tScale).toInt().coerceAtLeast(1),
                true
            )
            FileOutputStream(File(photo.thumbPath)).use { thumbBmp.compress(Bitmap.CompressFormat.JPEG, 74, it) }

            cropped.recycle()
            thumbBmp.recycle()

            photo.copy(sizeBytes = fullFile.length())
        }.getOrNull()
    }

    suspend fun copyPdfToCache(uri: Uri, name: String): File? = withContext(Dispatchers.IO) {
        runCatching {
            val out = File(context.cacheDir, "import_${System.currentTimeMillis()}_$name")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(out).use { output -> input.copyTo(output) }
            }
            out
        }.getOrNull()
    }

    suspend fun exportPdfToDownloads(sourceFile: File, displayName: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = if (displayName.endsWith(".pdf", true)) displayName else "$displayName.pdf"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PDFStudio")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { it.copyTo(out) }
                }
                true
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "PDFStudio")
                dir.mkdirs()
                sourceFile.copyTo(File(dir, safeName), overwrite = true)
                true
            }
        }.getOrDefault(false)
    }

    suspend fun deleteProjectFiles(projectId: String) = withContext(Dispatchers.IO) {
        getProjectDir(projectId).deleteRecursively()
    }
}
