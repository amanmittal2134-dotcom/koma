package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.domain.model.ExtractedPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream

object ArchiveExtractor {
    private val validExtensions = setOf("jpg", "jpeg", "png", "webp")

    fun isImageFileName(name: String): Boolean {
        val base = name.substringAfterLast('/')
        if (base.startsWith(".") || name.contains("__MACOSX")) return false
        val ext = base.substringAfterLast('.', "").lowercase()
        return ext in validExtensions
    }

    suspend fun extractArchiveOrPdf(context: Context, fileUri: Uri): Result<List<ExtractedPage>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val mimeType = context.contentResolver.getType(fileUri)?.lowercase().orEmpty()
                val displayName = queryDisplayName(context, fileUri)?.lowercase().orEmpty()

                val tempFile = File(context.cacheDir, "import_tmp_${UUID.randomUUID()}")
                context.contentResolver.openInputStream(fileUri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Unable to open selected file")

                try {
                    val isPdfMagic = tempFile.inputStream().use { fis ->
                        val header = ByteArray(4)
                        val read = fis.read(header)
                        read == 4 &&
                            header[0] == 0x25.toByte() &&
                            header[1] == 0x50.toByte() &&
                            header[2] == 0x44.toByte() &&
                            header[3] == 0x46.toByte() // %PDF
                    }

                    if (isPdfMagic || mimeType == "application/pdf" || displayName.endsWith(".pdf")) {
                        extractPdfFile(context, tempFile)
                    } else {
                        tempFile.inputStream().use { input ->
                            extractFromStream(context, input)
                        }
                    }
                } finally {
                    tempFile.delete()
                }
            }
        }

    suspend fun extractPdfFile(context: Context, pdfFile: File): List<ExtractedPage> =
        withContext(Dispatchers.IO) {
            val stagingDir = File(context.cacheDir, "pdf_staging_${UUID.randomUUID()}").apply {
                mkdirs()
            }
            val pages = mutableListOf<ExtractedPage>()
            val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount == 0) {
                        throw IllegalStateException("The selected PDF has 0 pages")
                    }
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val targetWidth = 1280
                            val targetHeight = ((targetWidth.toFloat() / page.width.coerceAtLeast(1)) *
                                page.height.coerceAtLeast(1)).toInt().coerceIn(200, 4096)

                            val bitmap = Bitmap.createBitmap(
                                targetWidth,
                                targetHeight,
                                Bitmap.Config.ARGB_8888
                            )
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val pageNum = String.format("%03d", i + 1)
                            val outFile = File(stagingDir, "pdf_page_$pageNum.jpg")
                            FileOutputStream(outFile).use { fos ->
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                            }
                            bitmap.recycle()

                            pages += ExtractedPage(
                                id = UUID.randomUUID().toString(),
                                fileName = "Page $pageNum.jpg",
                                localPath = outFile.absolutePath,
                                orderIndex = i
                            )
                        }
                    }
                }
            }
            pages
        }

    suspend fun extractFromStream(
        context: Context,
        inputStream: InputStream
    ): List<ExtractedPage> = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "cbz_staging_${UUID.randomUUID()}").apply {
            mkdirs()
        }
        val extracted = mutableListOf<Pair<String, File>>()

        ZipInputStream(inputStream.buffered()).use { zipStream ->
            var entry = zipStream.nextEntry
            val buffer = ByteArray(16 * 1024)
            while (entry != null) {
                if (!entry.isDirectory && isImageFileName(entry.name)) {
                    val safeName = entry.name.substringAfterLast('/').ifBlank {
                        "page_${extracted.size + 1}.jpg"
                    }
                    val uniqueDiskName = "${extracted.size}_${safeName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                    val outFile = File(stagingDir, uniqueDiskName)
                    if (!outFile.canonicalPath.startsWith(stagingDir.canonicalPath)) {
                        throw SecurityException("Invalid archive entry path")
                    }
                    FileOutputStream(outFile).use { fos ->
                        var len = zipStream.read(buffer)
                        while (len > 0) {
                            fos.write(buffer, 0, len)
                            len = zipStream.read(buffer)
                        }
                    }
                    extracted.add(entry.name to outFile)
                }
                zipStream.closeEntry()
                entry = zipStream.nextEntry
            }
        }

        if (extracted.isEmpty()) {
            throw IllegalStateException("No JPG, PNG, or WEBP images found inside archive")
        }

        extracted.sortedWith { (nameA, _), (nameB, _) ->
            NaturalSort.compareStrings(nameA, nameB)
        }.mapIndexed { index, (origName, file) ->
            ExtractedPage(
                id = UUID.randomUUID().toString(),
                fileName = origName.substringAfterLast('/'),
                localPath = file.absolutePath,
                orderIndex = index
            )
        }
    }

    suspend fun stagePickedImages(context: Context, uris: List<Uri>): Result<List<ExtractedPage>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stagingDir = File(context.cacheDir, "img_staging_${UUID.randomUUID()}").apply {
                    mkdirs()
                }
                val staged = mutableListOf<Pair<String, File>>()
                uris.forEachIndexed { idx, uri ->
                    val displayName = queryDisplayName(context, uri) ?: "page_${idx + 1}.jpg"
                    val safeName = "${idx}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                    val outFile = File(stagingDir, safeName)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (outFile.exists() && outFile.length() > 0L) {
                        staged.add(displayName to outFile)
                    }
                }
                if (staged.isEmpty()) {
                    throw IllegalStateException("No readable image files selected")
                }
                staged.sortedWith { (nameA, _), (nameB, _) ->
                    NaturalSort.compareStrings(nameA, nameB)
                }.mapIndexed { index, (name, file) ->
                    ExtractedPage(
                        id = UUID.randomUUID().toString(),
                        fileName = name,
                        localPath = file.absolutePath,
                        orderIndex = index
                    )
                }
            }
        }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }
}
