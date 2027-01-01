package com.example.data.pdf

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AnnotationEntity
import com.example.data.model.AnnotationType
import com.example.data.model.CompressionLevel
import com.example.data.model.FormFieldType
import com.example.data.model.PageManagerItem
import com.example.data.model.PdfFormField
import com.example.data.model.PdfSearchMatch
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDComboBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class PdfInspectResult(
    val pageCount: Int,
    val isEncrypted: Boolean,
    val hasForms: Boolean,
    val fileSizeBytes: Long,
)

class PdfEngine(
    private val context: Context,
    private val renderManager: PdfRenderManager,
) {
    fun sanitizeWinAnsi(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\u2018', '\u2019' -> sb.append('\'')
                '\u201C', '\u201D' -> sb.append('"')
                '\u2013', '\u2014' -> sb.append('-')
                '\u2022' -> sb.append('*')
                '\u2026' -> sb.append("...")
                '\u00A0' -> sb.append(' ')
                '\t' -> sb.append("    ")
                else -> if (ch.code in 32..126 || ch.code in 160..255) sb.append(ch) else sb.append(' ')
            }
        }
        return sb.toString()
    }

    suspend fun inspectPdf(file: File, password: String? = null): PdfInspectResult = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext PdfInspectResult(0, false, false, 0L)
        return@withContext try {
            val doc = if (password.isNullOrEmpty()) PDDocument.load(file) else PDDocument.load(file, password)
            doc.use {
                val hasForms = runCatching { (it.documentCatalog.acroForm?.fields?.isNotEmpty() == true) }.getOrDefault(false)
                PdfInspectResult(it.numberOfPages, it.isEncrypted, hasForms, file.length())
            }
        } catch (_: InvalidPasswordException) {
            PdfInspectResult(1, true, false, file.length())
        } catch (_: Throwable) {
            val pages = renderManager.getPageCount(file)
            PdfInspectResult(pages.coerceAtLeast(1), false, false, file.length())
        }
    }

    suspend fun importFromUri(uri: Uri): Pair<String, File> = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri) ?: "Imported Document.pdf"
        val cleanTitle = displayName.removeSuffix(".pdf").ifBlank { "Imported Document" }
        val target = PdflyPaths.uniquePdfFile(context, cleanTitle)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: error("Unable to read selected file.")
        cleanTitle to target
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    suspend fun createBlankPdf(title: String, pageCount: Int = 1): File = withContext(Dispatchers.IO) {
        val target = PdflyPaths.uniquePdfFile(context, title)
        PDDocument().use { doc ->
            repeat(pageCount.coerceIn(1, 20)) { idx ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                if (idx == 0) {
                    PDPageContentStream(doc, page).use { cs ->
                        cs.setNonStrokingColor(0.85f, 0.12f, 0.25f)
                        cs.addRect(0f, page.mediaBox.height - 8f, page.mediaBox.width, 8f)
                        cs.fill()
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA_BOLD, 20f)
                        cs.setNonStrokingColor(0.12f, 0.09f, 0.09f)
                        cs.newLineAtOffset(52f, page.mediaBox.height - 72f)
                        cs.showText(sanitizeWinAnsi(title))
                        cs.endText()
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA, 11f)
                        cs.setNonStrokingColor(0.45f, 0.40f, 0.40f)
                        cs.newLineAtOffset(52f, page.mediaBox.height - 96f)
                        cs.showText("Created with PDFly - Tap Markup to write, sketch, annotate, or sign.")
                        cs.endText()
                    }
                }
            }
            doc.save(target)
        }
        target
    }

    suspend fun mergePdfs(files: List<File>, outputTitle: String): File = withContext(Dispatchers.IO) {
        require(files.size >= 2) { "Select at least 2 PDF files to merge." }
        val target = PdflyPaths.uniquePdfFile(context, outputTitle)
        val merger = PDFMergerUtility()
        merger.destinationFileName = target.absolutePath
        files.forEach { merger.addSource(it) }
        merger.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
        target
    }

    suspend fun splitPdf(source: File, pageIndicesZeroBased: List<Int>, outputTitle: String): File = withContext(Dispatchers.IO) {
        require(pageIndicesZeroBased.isNotEmpty()) { "No valid pages selected." }
        val target = PdflyPaths.uniquePdfFile(context, outputTitle)
        PDDocument.load(source).use { src ->
            PDDocument().use { out ->
                pageIndicesZeroBased.forEach { idx ->
                    if (idx in 0 until src.numberOfPages) {
                        out.importPage(src.getPage(idx))
                    }
                }
                require(out.numberOfPages > 0) { "Page range is outside this document." }
                out.save(target)
            }
        }
        target
    }

    suspend fun applyPageOperations(
        source: File,
        items: List<PageManagerItem>,
        outputFile: File = source,
    ): File = withContext(Dispatchers.IO) {
        require(items.isNotEmpty()) { "A PDF must keep at least one page." }
        val temp = File(PdflyPaths.pdfsDir(context), "tmp_${System.currentTimeMillis()}.pdf")
        PDDocument.load(source).use { src ->
            PDDocument().use { out ->
                items.forEach { item ->
                    if (item.originalIndex in 0 until src.numberOfPages) {
                        val imported = out.importPage(src.getPage(item.originalIndex))
                        val newRotation = ((imported.rotation + item.rotationDegrees) % 360 + 360) % 360
                        imported.rotation = newRotation
                    }
                }
                out.save(temp)
            }
        }
        if (temp.exists()) {
            temp.copyTo(outputFile, overwrite = true)
            temp.delete()
        }
        outputFile
    }

    suspend fun compressPdf(
        source: File,
        level: CompressionLevel,
        outputTitle: String,
    ): Pair<File, Long> = withContext(Dispatchers.IO) {
        val target = PdflyPaths.uniquePdfFile(context, outputTitle)
        val originalSize = source.length()
        val pageCount = renderManager.getPageCount(source)
        val targetWidth = when (level) {
            CompressionLevel.LOW -> 1240
            CompressionLevel.MEDIUM -> 960
            CompressionLevel.HIGH -> 720
        }
        PDDocument().use { out ->
            for (i in 0 until pageCount) {
                val bmp = renderManager.renderPage(source, i, targetWidth) ?: continue
                val page = PDPage(PDRectangle.A4)
                out.addPage(page)
                val xImg = JPEGFactory.createFromImage(out, bmp, level.jpegQuality / 100f)
                PDPageContentStream(out, page).use { cs ->
                    cs.drawImage(xImg, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
                }
                bmp.recycle()
            }
            out.save(target)
        }
        target to originalSize
    }

    suspend fun encryptPdf(source: File, password: String, outputFile: File = source): File = withContext(Dispatchers.IO) {
        require(password.length >= 3) { "Password must be at least 3 characters." }
        val temp = File(PdflyPaths.pdfsDir(context), "enc_${System.currentTimeMillis()}.pdf")
        PDDocument.load(source).use { doc ->
            val ap = AccessPermission()
            val policy = StandardProtectionPolicy(password, password, ap).apply {
                encryptionKeyLength = 128
                permissions = ap
            }
            doc.protect(policy)
            doc.save(temp)
        }
        temp.copyTo(outputFile, overwrite = true)
        temp.delete()
        outputFile
    }

    suspend fun unlockPdf(source: File, password: String, outputFile: File = source): File = withContext(Dispatchers.IO) {
        val temp = File(PdflyPaths.pdfsDir(context), "dec_${System.currentTimeMillis()}.pdf")
        PDDocument.load(source, password).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            doc.save(temp)
        }
        temp.copyTo(outputFile, overwrite = true)
        temp.delete()
        outputFile
    }

    suspend fun verifyPassword(source: File, password: String): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            PDDocument.load(source, password).use { true }
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun extractTextByPage(source: File, password: String? = null): List<String> = withContext(Dispatchers.IO) {
        return@withContext runCatching {
            val doc = if (password.isNullOrEmpty()) PDDocument.load(source) else PDDocument.load(source, password)
            doc.use {
                val stripper = PDFTextStripper()
                (1..it.numberOfPages).map { pageNum ->
                    stripper.startPage = pageNum
                    stripper.endPage = pageNum
                    stripper.getText(it).trim()
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun searchInPdf(source: File, query: String): List<PdfSearchMatch> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val pages = extractTextByPage(source)
        val qLower = trimmed.lowercase()
        pages.mapIndexedNotNull { idx, text ->
            val lower = text.lowercase()
            var count = 0
            var pos = lower.indexOf(qLower)
            val firstPos = pos
            while (pos >= 0) {
                count++
                pos = lower.indexOf(qLower, pos + qLower.length)
            }
            if (count > 0) {
                val start = (firstPos - 36).coerceAtLeast(0)
                val end = (firstPos + trimmed.length + 52).coerceAtMost(text.length)
                val snippet = (if (start > 0) "..." else "") +
                    text.substring(start, end).replace('\n', ' ').trim() +
                    (if (end < text.length) "..." else "")
                PdfSearchMatch(idx, snippet, count)
            } else null
        }
    }

    suspend fun extractFormFields(source: File): List<PdfFormField> = withContext(Dispatchers.IO) {
        return@withContext runCatching {
            PDDocument.load(source).use { doc ->
                val acroForm = doc.documentCatalog.acroForm ?: return@use emptyList()
                acroForm.fields.mapNotNull { field ->
                    val name = field.fullyQualifiedName ?: return@mapNotNull null
                    val label = field.alternateFieldName?.takeIf { it.isNotBlank() } ?: name.replace('_', ' ')
                    val pageIdx = field.widgets.firstOrNull()?.page?.let { doc.pages.indexOf(it).coerceAtLeast(0) } ?: 0
                    when (field) {
                        is PDTextField -> PdfFormField(
                            name = name,
                            label = label,
                            type = FormFieldType.TEXT,
                            value = field.value ?: "",
                            pageIndex = pageIdx,
                        )
                        is PDCheckBox -> PdfFormField(
                            name = name,
                            label = label,
                            type = FormFieldType.CHECKBOX,
                            value = if (field.isChecked) "true" else "false",
                            pageIndex = pageIdx,
                        )
                        is PDRadioButton -> PdfFormField(
                            name = name,
                            label = label,
                            type = FormFieldType.RADIO,
                            value = field.value ?: "",
                            options = field.onValues.toList(),
                            pageIndex = pageIdx,
                        )
                        is PDComboBox -> PdfFormField(
                            name = name,
                            label = label,
                            type = FormFieldType.DROPDOWN,
                            value = field.valueAsString ?: "",
                            options = field.options ?: emptyList(),
                            pageIndex = pageIdx,
                        )
                        else -> null
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveFormFields(source: File, values: Map<String, String>): Boolean = withContext(Dispatchers.IO) {
        return@withContext runCatching {
            val temp = File(PdflyPaths.pdfsDir(context), "form_${System.currentTimeMillis()}.pdf")
            PDDocument.load(source).use { doc ->
                val acroForm = doc.documentCatalog.acroForm ?: return@use false
                values.forEach { (name, value) ->
                    when (val field = acroForm.getField(name)) {
                        is PDTextField -> field.value = sanitizeWinAnsi(value)
                        is PDCheckBox -> if (value == "true") field.check() else field.unCheck()
                        is PDRadioButton -> if (value.isNotBlank()) runCatching { field.value = value }
                        is PDComboBox -> runCatching { field.value = listOf(value) }
                    }
                }
                acroForm.needAppearances = true
                doc.save(temp)
            }
            temp.copyTo(source, overwrite = true)
            temp.delete()
            true
        }.getOrDefault(false)
    }

    suspend fun burnAnnotationsIntoPdf(
        source: File,
        annotations: List<AnnotationEntity>,
        outputTitle: String,
    ): File = withContext(Dispatchers.IO) {
        val target = PdflyPaths.uniquePdfFile(context, outputTitle)
        PDDocument.load(source).use { doc ->
            val grouped = annotations.groupBy { it.pageIndex }
            grouped.forEach { (pageIndex, pageAnns) ->
                if (pageIndex !in 0 until doc.numberOfPages) return@forEach
                val page = doc.getPage(pageIndex)
                val pw = page.mediaBox.width
                val ph = page.mediaBox.height
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    pageAnns.forEach { ann ->
                        val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: return@forEach
                        val r = ((ann.colorHex shr 16) and 0xFF) / 255f
                        val g = ((ann.colorHex shr 8) and 0xFF) / 255f
                        val b = (ann.colorHex and 0xFF) / 255f
                        when (type) {
                            AnnotationType.FREEHAND, AnnotationType.HIGHLIGHT,
                            AnnotationType.UNDERLINE, AnnotationType.STRIKETHROUGH -> {
                                val pts = runCatching { JSONArray(ann.pointsJson) }.getOrNull() ?: return@forEach
                                if (pts.length() < 2) return@forEach
                                cs.saveGraphicsState()
                                if (type == AnnotationType.HIGHLIGHT) {
                                    val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 0.35f; strokingAlphaConstant = 0.35f }
                                    cs.setGraphicsStateParameters(gs)
                                }
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(if (type == AnnotationType.HIGHLIGHT) 14f else ann.strokeWidth.coerceIn(1.5f, 10f))
                                cs.setLineCapStyle(1)
                                cs.setLineJoinStyle(1)
                                val p0 = pts.getJSONObject(0)
                                cs.moveTo(p0.getDouble("x").toFloat() * pw, (1f - p0.getDouble("y").toFloat()) * ph)
                                for (i in 1 until pts.length()) {
                                    val p = pts.getJSONObject(i)
                                    cs.lineTo(p.getDouble("x").toFloat() * pw, (1f - p.getDouble("y").toFloat()) * ph)
                                }
                                cs.stroke()
                                cs.restoreGraphicsState()
                            }
                            AnnotationType.SHAPE_RECT -> {
                                val rect = runCatching { JSONObject(ann.rectJson) }.getOrNull() ?: return@forEach
                                val x = rect.optDouble("left", 0.1).toFloat() * pw
                                val yTop = rect.optDouble("top", 0.1).toFloat()
                                val w = (rect.optDouble("right", 0.3) - rect.optDouble("left", 0.1)).toFloat() * pw
                                val h = (rect.optDouble("bottom", 0.25) - rect.optDouble("top", 0.1)).toFloat() * ph
                                cs.saveGraphicsState()
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(ann.strokeWidth.coerceIn(1.5f, 6f))
                                cs.addRect(x, (1f - yTop) * ph - h, w, h)
                                cs.stroke()
                                cs.restoreGraphicsState()
                            }
                            AnnotationType.SHAPE_CIRCLE -> {
                                val rect = runCatching { JSONObject(ann.rectJson) }.getOrNull() ?: return@forEach
                                val cx = ((rect.optDouble("left", 0.1) + rect.optDouble("right", 0.3)) / 2.0).toFloat() * pw
                                val cy = (1f - ((rect.optDouble("top", 0.1) + rect.optDouble("bottom", 0.3)) / 2.0).toFloat()) * ph
                                val rx = ((rect.optDouble("right", 0.3) - rect.optDouble("left", 0.1)) / 2.0).toFloat() * pw
                                val ry = ((rect.optDouble("bottom", 0.3) - rect.optDouble("top", 0.1)) / 2.0).toFloat() * ph
                                val k = 0.55228475f
                                cs.saveGraphicsState()
                                cs.setStrokingColor(r, g, b)
                                cs.setLineWidth(ann.strokeWidth.coerceIn(1.5f, 6f))
                                cs.moveTo(cx + rx, cy)
                                cs.curveTo(cx + rx, cy + ry * k, cx + rx * k, cy + ry, cx, cy + ry)
                                cs.curveTo(cx - rx * k, cy + ry, cx - rx, cy + ry * k, cx - rx, cy)
                                cs.curveTo(cx - rx, cy - ry * k, cx - rx * k, cy - ry, cx, cy - ry)
                                cs.curveTo(cx + rx * k, cy - ry, cx + rx, cy - ry * k, cx + rx, cy)
                                cs.stroke()
                                cs.restoreGraphicsState()
                            }
                            AnnotationType.CALLOUT, AnnotationType.NOTE -> {
                                val rect = runCatching { JSONObject(ann.rectJson) }.getOrNull() ?: return@forEach
                                val x = rect.optDouble("left", 0.15).toFloat() * pw
                                val y = (1f - rect.optDouble("top", 0.15).toFloat()) * ph
                                cs.saveGraphicsState()
                                if (type == AnnotationType.NOTE) {
                                    cs.setNonStrokingColor(0.99f, 0.87f, 0.42f)
                                    cs.addRect(x, y - 34f, 150f, 34f)
                                    cs.fill()
                                    cs.setNonStrokingColor(0.18f, 0.13f, 0.10f)
                                } else {
                                    cs.setNonStrokingColor(r, g, b)
                                }
                                cs.beginText()
                                cs.setFont(PDType1Font.HELVETICA_BOLD, 10f)
                                cs.newLineAtOffset(x + 6f, y - 16f)
                                cs.showText(sanitizeWinAnsi(ann.text.take(44)))
                                cs.endText()
                                cs.restoreGraphicsState()
                            }
                            AnnotationType.SIGNATURE -> {
                                val path = ann.imagePath ?: return@forEach
                                val imgFile = File(path)
                                if (!imgFile.exists()) return@forEach
                                val bmp = BitmapFactory.decodeFile(imgFile.absolutePath) ?: return@forEach
                                val rect = runCatching { JSONObject(ann.rectJson) }.getOrNull() ?: return@forEach
                                val x = rect.optDouble("left", 0.2).toFloat() * pw
                                val w = ((rect.optDouble("right", 0.55) - rect.optDouble("left", 0.2)).toFloat() * pw).coerceAtLeast(80f)
                                val h = ((rect.optDouble("bottom", 0.8) - rect.optDouble("top", 0.7)).toFloat() * ph).coerceAtLeast(36f)
                                val y = (1f - rect.optDouble("bottom", 0.8).toFloat()) * ph
                                val xImg = LosslessFactory.createFromImage(doc, bmp)
                                cs.drawImage(xImg, x, y, w, h)
                                bmp.recycle()
                            }
                        }
                    }
                }
            }
            doc.save(target)
        }
        target
    }

    suspend fun parsePageRanges(rangeInput: String, totalPages: Int): List<Int> = withContext(Dispatchers.Default) {
        val result = linkedSetOf<Int>()
        rangeInput.split(",").forEach { token ->
            val part = token.trim()
            if (part.isEmpty()) return@forEach
            if (part.contains("-")) {
                val bounds = part.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (bounds.size == 2) {
                    val start = bounds[0].coerceIn(1, totalPages)
                    val end = bounds[1].coerceIn(1, totalPages)
                    if (start <= end) {
                        for (p in start..end) result.add(p - 1)
                    }
                }
            } else {
                part.toIntOrNull()?.let { p ->
                    if (p in 1..totalPages) result.add(p - 1)
                }
            }
        }
        result.toList()
    }

    suspend fun createSampleWelcomeGuide(): File = withContext(Dispatchers.IO) {
        val target = PdflyPaths.uniquePdfFile(context, "PDFly Welcome Guide")
        PDDocument().use { doc ->
            // Page 1: Cover
            val p1 = PDPage(PDRectangle.A4)
            doc.addPage(p1)
            PDPageContentStream(doc, p1).use { cs ->
                cs.setNonStrokingColor(0.85f, 0.12f, 0.25f)
                cs.addRect(0f, p1.mediaBox.height - 230f, p1.mediaBox.width, 230f)
                cs.fill()
                cs.setNonStrokingColor(1f, 0.42f, 0.32f)
                cs.addRect(0f, p1.mediaBox.height - 242f, p1.mediaBox.width, 12f)
                cs.fill()

                writeText(cs, PDType1Font.HELVETICA_BOLD, 34f, 1f, 1f, 1f, 54f, p1.mediaBox.height - 110f, "PDFly Handbook")
                writeText(cs, PDType1Font.HELVETICA, 14f, 1f, 0.92f, 0.90f, 54f, p1.mediaBox.height - 142f, "Fast, lightweight, and private all-in-one PDF studio.")
                writeText(cs, PDType1Font.HELVETICA_BOLD, 10f, 1f, 0.85f, 0.80f, 54f, p1.mediaBox.height - 196f, "EDITION 2027  *  ON-DEVICE ENGINE  *  OFFLINE READY")

                val yStart = p1.mediaBox.height - 300f
                writeText(cs, PDType1Font.HELVETICA_BOLD, 16f, 0.12f, 0.09f, 0.09f, 54f, yStart, "Everything inside this pocket workspace")
                val bullets = listOf(
                    "1. Reader & Reflow: Switch between Paper, Sepia, Slate, Night, and Liquid Reflow.",
                    "2. Markup Suite: Highlight, underline, strike, draw freehand, add notes and callouts.",
                    "3. Forms & Signatures: Detect AcroForm fields, fill entries, and stamp signatures.",
                    "4. Page Studio: Reorder, rotate, delete, merge, split, and compress file sizes.",
                    "5. Smart Scanner & OCR: Capture documents, tune filters, and extract editable text.",
                    "6. Security: Protect confidential PDFs with 128-bit password encryption.",
                )
                bullets.forEachIndexed { i, line ->
                    writeText(cs, PDType1Font.HELVETICA, 11.5f, 0.28f, 0.24f, 0.24f, 54f, yStart - 34f - (i * 28f), line)
                }

                cs.setNonStrokingColor(0.98f, 0.94f, 0.93f)
                cs.addRect(54f, 190f, p1.mediaBox.width - 108f, 92f)
                cs.fill()
                cs.setNonStrokingColor(0.85f, 0.12f, 0.25f)
                cs.addRect(54f, 190f, 5f, 92f)
                cs.fill()
                writeText(cs, PDType1Font.HELVETICA_BOLD, 11f, 0.66f, 0.07f, 0.19f, 72f, 254f, "TRY IT RIGHT NOW")
                writeText(cs, PDType1Font.HELVETICA, 10.5f, 0.25f, 0.20f, 0.20f, 72f, 232f, "Tap Search and type 'Reflow' or 'encryption' to jump between pages instantly.")
                writeText(cs, PDType1Font.HELVETICA, 10.5f, 0.25f, 0.20f, 0.20f, 72f, 212f, "Or switch to Liquid Mode for distraction-free serif reading on small screens.")
            }

            // Page 2: Reading Modes
            val p2 = PDPage(PDRectangle.A4)
            doc.addPage(p2)
            PDPageContentStream(doc, p2).use { cs ->
                drawHeaderStrip(cs, p2, "CHAPTER 01", "Reading Themes & Liquid Reflow")
                writeParagraph(
                    cs, 54f, p2.mediaBox.height - 150f, 485f, 11.5f, 18f,
                    listOf(
                        "Long technical manuals and contracts should feel effortless to read on a phone.",
                        "PDFly offers four tuned reading themes: Crisp Paper for daylight clarity, warm Sepia",
                        "for extended study sessions, Slate Dark for low-glare offices, and deep Night amber",
                        "for late-evening reading with reduced eye strain.",
                        "",
                        "When pinch-zooming feels tedious, toggle Liquid Reflow Mode from the reader toolbar.",
                        "PDFly parses text directly from each page and reflows it into a responsive single",
                        "column rendered in editorial Newsreader serif with customizable type sizing.",
                        "",
                        "Instant Full-Text Search scans every page of the document offline, highlights match",
                        "counts per page, and lets you jump smoothly between occurrences without waiting.",
                    )
                )
            }

            // Page 3: Annotations & Security
            val p3 = PDPage(PDRectangle.A4)
            doc.addPage(p3)
            PDPageContentStream(doc, p3).use { cs ->
                drawHeaderStrip(cs, p3, "CHAPTER 02", "Annotations, Signatures & Encryption")
                writeParagraph(
                    cs, 54f, p3.mediaBox.height - 150f, 485f, 11.5f, 18f,
                    listOf(
                        "Mark up agreements, lecture notes, and architectural reviews using pressure-friendly",
                        "freehand ink, translucent highlighters, underlines, strikethroughs, geometric shapes,",
                        "sticky notes, and typed text callouts.",
                        "",
                        "Every annotation saves automatically in your local workspace. When you are ready to",
                        "send a finished copy, use Burn Into PDF to permanently flatten your markups and",
                        "reusable digital signatures straight into the document file.",
                        "",
                        "All PDF operations execute strictly on-device. Protect sensitive packets with strong",
                        "128-bit password encryption before sharing through email, Drive, or messaging apps.",
                    )
                )
            }

            doc.save(target)
        }
        target
    }

    suspend fun createSampleFormPdf(): File = withContext(Dispatchers.IO) {
        val target = PdflyPaths.uniquePdfFile(context, "Service Agreement Form")
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)

            val acroForm = PDAcroForm(doc)
            doc.documentCatalog.acroForm = acroForm
            acroForm.needAppearances = true

            PDPageContentStream(doc, page).use { cs ->
                cs.setNonStrokingColor(0.12f, 0.10f, 0.11f)
                cs.addRect(0f, page.mediaBox.height - 108f, page.mediaBox.width, 108f)
                cs.fill()
                cs.setNonStrokingColor(0.85f, 0.12f, 0.25f)
                cs.addRect(0f, page.mediaBox.height - 114f, page.mediaBox.width, 6f)
                cs.fill()
                writeText(cs, PDType1Font.HELVETICA_BOLD, 22f, 1f, 1f, 1f, 48f, page.mediaBox.height - 62f, "CLIENT SERVICE AGREEMENT")
                writeText(cs, PDType1Font.HELVETICA, 10.5f, 0.85f, 0.80f, 0.80f, 48f, page.mediaBox.height - 84f, "Interactive AcroForm  *  Tap the Form icon in PDFly to fill fields & sign")

                val labels = listOf(
                    "Full Name" to (page.mediaBox.height - 165f),
                    "Company / Organization" to (page.mediaBox.height - 225f),
                    "Email Address" to (page.mediaBox.height - 285f),
                    "Effective Date (YYYY-MM-DD)" to (page.mediaBox.height - 345f),
                )
                labels.forEach { (label, y) ->
                    writeText(cs, PDType1Font.HELVETICA_BOLD, 10f, 0.30f, 0.25f, 0.25f, 48f, y + 32f, label)
                    cs.setStrokingColor(0.75f, 0.70f, 0.70f)
                    cs.addRect(48f, y, 498f, 26f)
                    cs.stroke()
                }
                writeText(cs, PDType1Font.HELVETICA_BOLD, 10f, 0.30f, 0.25f, 0.25f, 48f, page.mediaBox.height - 405f, "Preferences & Acknowledgements")
                writeText(cs, PDType1Font.HELVETICA, 10.5f, 0.20f, 0.16f, 0.16f, 76f, page.mediaBox.height - 434f, "I accept the service terms and privacy policy")
                writeText(cs, PDType1Font.HELVETICA, 10.5f, 0.20f, 0.16f, 0.16f, 76f, page.mediaBox.height - 468f, "Send monthly product release notes")

                writeText(cs, PDType1Font.HELVETICA_BOLD, 10f, 0.30f, 0.25f, 0.25f, 48f, 210f, "Authorized Signature")
                cs.setStrokingColor(0.85f, 0.12f, 0.25f)
                cs.moveTo(48f, 148f)
                cs.lineTo(310f, 148f)
                cs.stroke()
                writeText(cs, PDType1Font.HELVETICA, 9f, 0.55f, 0.50f, 0.50f, 48f, 134f, "Place a reusable digital signature from your Vault here.")
            }

            fun addTextField(name: String, alt: String, y: Float, initial: String = "") {
                val tf = PDTextField(acroForm).apply {
                    partialName = name
                    alternateFieldName = alt
                    value = initial
                }
                val widget = tf.widgets[0]
                widget.rectangle = PDRectangle(48f, y, 498f, 26f)
                widget.page = page
                page.annotations.add(widget)
                acroForm.fields.add(tf)
            }

            addTextField("full_name", "Full Name", page.mediaBox.height - 165f, "")
            addTextField("company", "Company / Organization", page.mediaBox.height - 225f, "")
            addTextField("email", "Email Address", page.mediaBox.height - 285f, "")
            addTextField("effective_date", "Effective Date", page.mediaBox.height - 345f, "2027-01-01")

            fun addCheckBox(name: String, alt: String, y: Float) {
                val cb = PDCheckBox(acroForm).apply {
                    partialName = name
                    alternateFieldName = alt
                }
                val widget: PDAnnotationWidget = cb.widgets[0]
                widget.rectangle = PDRectangle(48f, y, 18f, 18f)
                widget.page = page
                page.annotations.add(widget)
                acroForm.fields.add(cb)
                cb.cosObject.setItem(COSName.V, COSName.OFF)
            }

            addCheckBox("accept_terms", "Accept Terms & Privacy Policy", page.mediaBox.height - 439f)
            addCheckBox("release_notes", "Receive Monthly Release Notes", page.mediaBox.height - 473f)

            doc.save(target)
        }
        target
    }

    suspend fun createSampleReportPdf(): File = withContext(Dispatchers.IO) {
        val target = PdflyPaths.uniquePdfFile(context, "Q4 Expense Summary")
        PDDocument().use { doc ->
            val pagesData = listOf(
                Triple("Executive Summary", "Q4 Operating Spend Overview", listOf(
                    "Department          Q3 Spend     Q4 Spend     Variance",
                    "-------------------------------------------------------",
                    "Product Design       $18,400      $19,250       +4.6%",
                    "Cloud Infrastructure $24,800      $21,600      -12.9%",
                    "Travel & Events      $11,200       $8,450      -24.5%",
                    "Software Licenses    $14,900      $15,100       +1.3%",
                    "-------------------------------------------------------",
                    "Total Operating      $69,300      $64,400       -7.1%",
                )),
                Triple("Vendor Breakdown", "Key Quarterly Renewals", listOf(
                    "Vendor Name          Category         Amount     Status",
                    "-------------------------------------------------------",
                    "Northstar Hosting    Infrastructure   $12,400    Paid",
                    "Studio Craft Labs    Design Tools      $4,200    Paid",
                    "Metro Air Cargo      Logistics         $3,850    Pending",
                    "Beacon Legal Group   Compliance        $6,500    Paid",
                )),
            )
            pagesData.forEachIndexed { idx, (kicker, title, rows) ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    drawHeaderStrip(cs, page, "FINANCE  *  PAGE ${idx + 1}", "$kicker - $title")
                    writeParagraph(cs, 54f, page.mediaBox.height - 155f, 485f, 11f, 22f, rows, PDType1Font.COURIER)
                }
            }
            doc.save(target)
        }
        target
    }

    private fun drawHeaderStrip(cs: PDPageContentStream, page: PDPage, kicker: String, title: String) {
        cs.setNonStrokingColor(0.85f, 0.12f, 0.25f)
        cs.addRect(0f, page.mediaBox.height - 8f, page.mediaBox.width, 8f)
        cs.fill()
        writeText(cs, PDType1Font.HELVETICA_BOLD, 9.5f, 0.85f, 0.12f, 0.25f, 54f, page.mediaBox.height - 54f, kicker)
        writeText(cs, PDType1Font.HELVETICA_BOLD, 19f, 0.12f, 0.09f, 0.09f, 54f, page.mediaBox.height - 82f, title)
        cs.setStrokingColor(0.88f, 0.84f, 0.82f)
        cs.moveTo(54f, page.mediaBox.height - 100f)
        cs.lineTo(page.mediaBox.width - 54f, page.mediaBox.height - 100f)
        cs.stroke()
    }

    private fun writeText(
        cs: PDPageContentStream,
        font: PDType1Font,
        size: Float,
        r: Float,
        g: Float,
        b: Float,
        x: Float,
        y: Float,
        text: String,
    ) {
        cs.beginText()
        cs.setFont(font, size)
        cs.setNonStrokingColor(r, g, b)
        cs.newLineAtOffset(x, y)
        cs.showText(sanitizeWinAnsi(text))
        cs.endText()
    }

    private fun writeParagraph(
        cs: PDPageContentStream,
        x: Float,
        startY: Float,
        @Suppress("UNUSED_PARAMETER") width: Float,
        size: Float,
        lineHeight: Float,
        lines: List<String>,
        font: PDType1Font = PDType1Font.HELVETICA,
    ) {
        var y = startY
        lines.forEach { line ->
            if (line.isNotEmpty() && y > 60f) {
                writeText(cs, font, size, 0.22f, 0.18f, 0.18f, x, y, line)
            }
            y -= lineHeight
        }
    }
}
