package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import com.example.data.model.ScanFilter
import com.example.data.model.ScannedPage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume

class OcrAndScanEngine(
    private val context: Context,
    private val pdfEngine: PdfEngine,
) {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun importScanFromUri(uri: Uri, filter: ScanFilter = ScanFilter.MAGIC_COLOR): ScannedPage? =
        withContext(Dispatchers.IO) {
            val id = UUID.randomUUID().toString().take(8)
            val srcFile = File(PdflyPaths.scansDir(context), "scan_src_$id.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(srcFile).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            val processed = applyFilterAndCrop(srcFile, id, filter, 0, 0f, 0f, 1f, 1f)
            val text = runOfflineOcr(File(processed))
            ScannedPage(
                id = id,
                sourcePath = srcFile.absolutePath,
                processedPath = processed,
                filter = filter,
                extractedText = text,
            )
        }

    suspend fun processExistingScan(page: ScannedPage): ScannedPage = withContext(Dispatchers.IO) {
        val processed = applyFilterAndCrop(
            sourceFile = File(page.sourcePath),
            id = page.id,
            filter = page.filter,
            rotationDegrees = page.rotationDegrees,
            left = page.cropLeft,
            top = page.cropTop,
            right = page.cropRight,
            bottom = page.cropBottom,
        )
        val text = runOfflineOcr(File(processed))
        page.copy(processedPath = processed, extractedText = text)
    }

    suspend fun runOfflineOcr(imageFile: File): String = withContext(Dispatchers.IO) {
        if (!imageFile.exists()) return@withContext ""
        val bmp = BitmapFactory.decodeFile(imageFile.absolutePath) ?: return@withContext ""
        try {
            val input = InputImage.fromBitmap(bmp, 0)
            suspendCancellableCoroutine { cont ->
                recognizer.process(input)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.text.trim())
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume("")
                    }
            }
        } finally {
            bmp.recycle()
        }
    }

    private fun applyFilterAndCrop(
        sourceFile: File,
        id: String,
        filter: ScanFilter,
        rotationDegrees: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ): String {
        val decoded = decodeSampled(sourceFile, 1600) ?: return sourceFile.absolutePath
        val rotated = if (rotationDegrees % 360 != 0) {
            val m = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else decoded

        val cx = (left.coerceIn(0f, 0.85f) * rotated.width).toInt()
        val cy = (top.coerceIn(0f, 0.85f) * rotated.height).toInt()
        val cw = ((right.coerceIn(left + 0.1f, 1f) - left.coerceIn(0f, 0.85f)) * rotated.width).toInt().coerceAtLeast(64)
            .coerceAtMost(rotated.width - cx)
        val ch = ((bottom.coerceIn(top + 0.1f, 1f) - top.coerceIn(0f, 0.85f)) * rotated.height).toInt().coerceAtLeast(64)
            .coerceAtMost(rotated.height - cy)

        val cropped = Bitmap.createBitmap(rotated, cx, cy, cw, ch)
        if (cropped != rotated) rotated.recycle()

        val filtered = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(filtered)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (filter) {
            ScanFilter.ORIGINAL -> paint.colorFilter = null
            ScanFilter.MAGIC_COLOR -> {
                val cm = ColorMatrix().apply {
                    setSaturation(1.18f)
                }
                val contrast = 1.24f
                val brightness = 8f
                val bc = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, brightness,
                        0f, contrast, 0f, 0f, brightness,
                        0f, 0f, contrast, 0f, brightness,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                cm.postConcat(bc)
                paint.colorFilter = ColorMatrixColorFilter(cm)
            }
            ScanFilter.GRAYSCALE -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                paint.colorFilter = ColorMatrixColorFilter(cm)
            }
            ScanFilter.BLACK_WHITE -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                val contrast = 2.6f
                val shift = -200f
                val threshold = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, shift,
                        0f, contrast, 0f, 0f, shift,
                        0f, 0f, contrast, 0f, shift,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                cm.postConcat(threshold)
                paint.colorFilter = ColorMatrixColorFilter(cm)
            }
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        cropped.recycle()

        val outFile = File(PdflyPaths.scansDir(context), "scan_proc_${id}_${filter.name.lowercase()}.jpg")
        FileOutputStream(outFile).use { filtered.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        filtered.recycle()
        return outFile.absolutePath
    }

    private fun decodeSampled(file: File, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
        return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    suspend fun buildSearchablePdf(pages: List<ScannedPage>, outputTitle: String): File = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "Scan or select at least one page first." }
        val target = PdflyPaths.uniquePdfFile(context, outputTitle)
        PDDocument().use { doc ->
            pages.forEach { sp ->
                val bmp = BitmapFactory.decodeFile(sp.processedPath) ?: return@forEach
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                val pw = page.mediaBox.width
                val ph = page.mediaBox.height
                val xImg = JPEGFactory.createFromImage(doc, bmp, 0.85f)
                val margin = 16f
                val scale = minOf((pw - margin * 2) / bmp.width, (ph - margin * 2) / bmp.height)
                val dw = bmp.width * scale
                val dh = bmp.height * scale
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(xImg, (pw - dw) / 2f, (ph - dh) / 2f, dw, dh)
                    // Embed invisible searchable OCR text layer inside PDF
                    if (sp.extractedText.isNotBlank()) {
                        cs.saveGraphicsState()
                        cs.setRenderingMode(RenderingMode.NEITHER)
                        var ty = ph - 36f
                        sp.extractedText.lines().take(55).forEach { line ->
                            if (line.isNotBlank() && ty > 28f) {
                                cs.beginText()
                                cs.setFont(PDType1Font.HELVETICA, 9f)
                                cs.newLineAtOffset(24f, ty)
                                cs.showText(pdfEngine.sanitizeWinAnsi(line.take(96)))
                                cs.endText()
                                ty -= 13f
                            }
                        }
                        cs.restoreGraphicsState()
                    }
                }
                bmp.recycle()
            }
            doc.save(target)
        }
        target
    }
}
