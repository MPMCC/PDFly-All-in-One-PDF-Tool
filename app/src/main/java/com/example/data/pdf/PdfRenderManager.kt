package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PdfRenderManager(private val context: Context) {
    private val mutex = Mutex()

    suspend fun getPageCount(file: File): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        renderer.pageCount
                    }
                }
            }.getOrDefault(0)
        }
    }

    suspend fun renderPage(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int = 1080,
    ): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!file.exists()) return@withLock null
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@use null
                        renderer.openPage(pageIndex).use { page ->
                            val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                            val w = targetWidthPx.coerceIn(120, 2200)
                            val h = (w * aspect).toInt().coerceIn(120, 3200)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            }.getOrNull()
        }
    }

    suspend fun generateThumbnail(file: File, thumbKey: String, widthPx: Int = 360): String? = withContext(Dispatchers.IO) {
        val outFile = File(PdflyPaths.thumbsDir(context), "${PdflyPaths.sanitizeFileName(thumbKey)}.jpg")
        val bmp = renderPage(file, 0, widthPx) ?: return@withContext null
        runCatching {
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            bmp.recycle()
            outFile.absolutePath
        }.getOrElse {
            bmp.recycle()
            null
        }
    }

    suspend fun renderLockedPlaceholderThumb(thumbKey: String): String? = withContext(Dispatchers.IO) {
        val outFile = File(PdflyPaths.thumbsDir(context), "${PdflyPaths.sanitizeFileName(thumbKey)}_locked.jpg")
        if (outFile.exists()) return@withContext outFile.absolutePath
        runCatching {
            val bmp = Bitmap.createBitmap(320, 420, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(Color.parseColor("#2A1A1E"))
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF6B52")
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRoundRect(24f, 24f, 296f, 396f, 20f, 20f, paint)
            bmp.let {
                FileOutputStream(outFile).use { fos ->
                    it.compress(Bitmap.CompressFormat.JPEG, 80, fos)
                }
                it.recycle()
            }
            outFile.absolutePath
        }.getOrNull()
    }
}
