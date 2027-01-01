package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.model.ExportFormat
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PdfExportEngine(
    private val context: Context,
    private val pdfEngine: PdfEngine,
    private val renderManager: PdfRenderManager,
) {
    suspend fun exportPdf(
        source: File,
        title: String,
        format: ExportFormat,
    ): List<File> = withContext(Dispatchers.IO) {
        val base = PdflyPaths.sanitizeFileName(title).removeSuffix(".pdf")
        val exportDir = PdflyPaths.exportsDir(context)
        when (format) {
            ExportFormat.PNG, ExportFormat.JPG -> {
                val count = renderManager.getPageCount(source)
                val out = mutableListOf<File>()
                val compressFmt = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val quality = if (format == ExportFormat.PNG) 100 else 90
                for (i in 0 until count) {
                    val bmp = renderManager.renderPage(source, i, 1240) ?: continue
                    val file = File(exportDir, "${base}_page_${i + 1}.${format.extension}")
                    FileOutputStream(file).use { bmp.compress(compressFmt, quality, it) }
                    bmp.recycle()
                    out.add(file)
                }
                out
            }
            ExportFormat.TXT -> {
                val pages = pdfEngine.extractTextByPage(source)
                val file = File(exportDir, "$base.txt")
                file.writeText(pages.mapIndexed { idx, txt -> "--- Page ${idx + 1} ---\n$txt" }.joinToString("\n\n"))
                listOf(file)
            }
            ExportFormat.DOCX -> {
                val pages = pdfEngine.extractTextByPage(source)
                val file = File(exportDir, "$base.docx")
                writeMinimalDocx(file, title, pages)
                listOf(file)
            }
            ExportFormat.XLSX -> {
                val pages = pdfEngine.extractTextByPage(source)
                val file = File(exportDir, "$base.xlsx")
                writeMinimalXlsx(file, pages)
                listOf(file)
            }
            ExportFormat.PPTX -> {
                val pages = pdfEngine.extractTextByPage(source)
                val file = File(exportDir, "$base.pptx")
                writeMinimalPptx(file, title, pages)
                listOf(file)
            }
        }
    }

    suspend fun imagesToPdf(uris: List<Uri>, outputTitle: String): File = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Select at least one image." }
        val target = PdflyPaths.uniquePdfFile(context, outputTitle)
        PDDocument().use { doc ->
            uris.forEach { uri ->
                val bmp = decodeScaledBitmap(uri, 1600) ?: return@forEach
                val pageRect = if (bmp.width > bmp.height) {
                    PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width)
                } else {
                    PDRectangle.A4
                }
                val page = PDPage(pageRect)
                doc.addPage(page)
                val xImg = JPEGFactory.createFromImage(doc, bmp, 0.85f)
                val pw = pageRect.width
                val ph = pageRect.height
                val margin = 24f
                val availW = pw - margin * 2
                val availH = ph - margin * 2
                val scale = minOf(availW / bmp.width, availH / bmp.height)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val dx = (pw - drawW) / 2f
                val dy = (ph - drawH) / 2f
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(xImg, dx, dy, drawW, drawH)
                }
                bmp.recycle()
            }
            require(doc.numberOfPages > 0) { "Could not decode any selected images." }
            doc.save(target)
        }
        target
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
        .filter { it == '\n' || it == '\r' || it == '\t' || it.code >= 32 }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun writeMinimalDocx(file: File, title: String, pages: List<String>) {
        val paragraphs = buildString {
            append("""<w:p><w:r><w:rPr><w:b/><w:sz w:val="34"/></w:rPr><w:t>${xmlEscape(title)}</w:t></w:r></w:p>""")
            pages.forEachIndexed { idx, pageText ->
                append("""<w:p><w:r><w:rPr><w:b/><w:color w:val="D91E41"/></w:rPr><w:t>Page ${idx + 1}</w:t></w:r></w:p>""")
                pageText.lines().forEach { line ->
                    if (line.isNotBlank()) {
                        append("""<w:p><w:r><w:t xml:space="preserve">${xmlEscape(line)}</w:t></w:r></w:p>""")
                    }
                }
                if (idx < pages.lastIndex) {
                    append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
            }
        }
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>""")
            writeZipEntry(zos, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>""")
            writeZipEntry(zos, "word/document.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$paragraphs<w:sectPr/></w:body></w:document>""")
        }
    }

    private fun writeMinimalXlsx(file: File, pages: List<String>) {
        val rows = buildString {
            var r = 1
            pages.forEachIndexed { idx, text ->
                append("""<row r="$r"><c r="A$r" t="inlineStr"><is><t>Page ${idx + 1}</t></is></c></row>""")
                r++
                text.lines().filter { it.isNotBlank() }.forEach { line ->
                    val cols = line.split(Regex("\\s{2,}|\\t")).filter { it.isNotBlank() }
                    append("""<row r="$r">""")
                    cols.take(10).forEachIndexed { cIdx, cellVal ->
                        val colLetter = ('A' + cIdx)
                        append("""<c r="$colLetter$r" t="inlineStr"><is><t>${xmlEscape(cellVal.trim())}</t></is></c>""")
                    }
                    append("""</row>""")
                    r++
                }
            }
        }
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>""")
            writeZipEntry(zos, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""")
            writeZipEntry(zos, "xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="PDF Export" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>""")
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$rows</sheetData></worksheet>""")
        }
    }

    private fun writeMinimalPptx(file: File, title: String, pages: List<String>) {
        val safePages = pages.ifEmpty { listOf(title) }
        val slideOverrides = safePages.indices.joinToString("\n") { i ->
            """<Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>"""
        }
        val slideRels = safePages.indices.joinToString("\n") { i ->
            """<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>"""
        }
        val sldIds = safePages.indices.joinToString("") { i ->
            """<p:sldId id="${256 + i}" r:id="rId${i + 1}"/>"""
        }
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>
$slideOverrides
</Types>""")
            writeZipEntry(zos, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>""")
            writeZipEntry(zos, "ppt/presentation.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<p:sldIdLst>$sldIds</p:sldIdLst><p:sldSz cx="9144000" cy="6858000"/></p:presentation>""")
            writeZipEntry(zos, "ppt/_rels/presentation.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$slideRels</Relationships>""")
            safePages.forEachIndexed { idx, txt ->
                val textParas = txt.lines().take(18).joinToString("") { line ->
                    """<a:p><a:r><a:rPr sz="1600"/><a:t>${xmlEscape(line)}</a:t></a:r></a:p>"""
                }
                writeZipEntry(zos, "ppt/slides/slide${idx + 1}.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
<p:cSld><p:spTree><p:sp><p:txBody><a:bodyPr/>$textParas</p:txBody></p:sp></p:spTree></p:cSld></p:sld>""")
            }
        }
    }
}
