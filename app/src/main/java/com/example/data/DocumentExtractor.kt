package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringReader
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream

sealed interface ExtractedDocumentPayload {
    val fileName: String
    val fileTypeLabel: String
    val byteSize: Int

    data class InlineBinary(
        override val fileName: String,
        override val fileTypeLabel: String,
        override val byteSize: Int,
        val mimeType: String,
        val bytes: ByteArray
    ) : ExtractedDocumentPayload

    data class PagedPdf(
        override val fileName: String,
        override val fileTypeLabel: String,
        override val byteSize: Int,
        val totalPages: Int,
        val pageJpegs: List<ByteArray>
    ) : ExtractedDocumentPayload

    data class TextContent(
        override val fileName: String,
        override val fileTypeLabel: String,
        override val byteSize: Int,
        val extractedText: String
    ) : ExtractedDocumentPayload
}

object DocumentExtractor {
    private const val MAX_FILE_BYTES = 25 * 1024 * 1024
    private const val MAX_INLINE_BYTES = 16 * 1024 * 1024
    private const val MAX_EXTRACTED_CHARS = 600_000
    private const val MAX_PDF_RENDER_PAGES = 40

    fun extract(context: Context, uri: Uri): Result<ExtractedDocumentPayload> = runCatching {
        val resolver = context.contentResolver
        val fileName = queryDisplayName(context, uri) ?: "document"
        val rawMime = resolver.getType(uri).orEmpty().lowercase(Locale.US)

        val bytes = resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_FILE_BYTES) {
                    throw IllegalArgumentException("File exceeds 25 MB limit. Please select a smaller document.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Unable to read selected file.")

        extractFromBytes(context, fileName, rawMime, bytes).getOrThrow()
    }

    fun extractFromBytes(
        context: Context,
        fileName: String,
        rawMime: String,
        bytes: ByteArray
    ): Result<ExtractedDocumentPayload> = runCatching {
        if (bytes.isEmpty()) {
            throw IllegalArgumentException("Selected file is empty.")
        }
        val lowerName = fileName.lowercase(Locale.US)
        val mime = rawMime.lowercase(Locale.US)

        // 1. PDF -> small PDFs (<= 3 pages) go natively as PDF; multi-page PDFs render page batches so zero pages are skipped
        if (mime == "application/pdf" || lowerName.endsWith(".pdf") || startsWithPdfMagic(bytes)) {
            val pageCount = countPdfPages(context, bytes)
            if (pageCount > 3) {
                val rendered = renderPdfPagesToJpegs(context, bytes, minOf(pageCount, MAX_PDF_RENDER_PAGES))
                if (rendered.isNotEmpty()) {
                    return@runCatching ExtractedDocumentPayload.PagedPdf(
                        fileName = fileName,
                        fileTypeLabel = "PDF ($pageCount pages)",
                        byteSize = bytes.size,
                        totalPages = pageCount,
                        pageJpegs = rendered
                    )
                }
            }
            if (bytes.size > MAX_INLINE_BYTES) {
                val rendered = renderPdfPagesToJpegs(context, bytes, minOf(pageCount.coerceAtLeast(1), MAX_PDF_RENDER_PAGES))
                if (rendered.isNotEmpty()) {
                    return@runCatching ExtractedDocumentPayload.PagedPdf(
                        fileName = fileName,
                        fileTypeLabel = "PDF ($pageCount pages)",
                        byteSize = bytes.size,
                        totalPages = pageCount,
                        pageJpegs = rendered
                    )
                }
            }
            return@runCatching ExtractedDocumentPayload.InlineBinary(
                fileName = fileName,
                fileTypeLabel = if (pageCount > 0) "PDF ($pageCount pages)" else "PDF Document",
                byteSize = bytes.size,
                mimeType = "application/pdf",
                bytes = bytes
            )
        }

        // 2. Images -> send natively to Gemini multimodal inlineData
        if (mime.startsWith("image/") ||
            lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
            lowerName.endsWith(".png") || lowerName.endsWith(".webp")
        ) {
            val resolvedMime = when {
                mime.startsWith("image/") -> mime
                lowerName.endsWith(".png") -> "image/png"
                lowerName.endsWith(".webp") -> "image/webp"
                else -> "image/jpeg"
            }
            return@runCatching ExtractedDocumentPayload.InlineBinary(
                fileName = fileName,
                fileTypeLabel = "Scanned Image",
                byteSize = bytes.size,
                mimeType = resolvedMime,
                bytes = bytes
            )
        }

        // 3. OOXML Word (.docx)
        if (lowerName.endsWith(".docx") || mime.contains("wordprocessingml")) {
            val text = extractDocxText(bytes).take(MAX_EXTRACTED_CHARS)
            if (text.isBlank()) throw IllegalArgumentException("No readable text found inside DOCX file.")
            return@runCatching ExtractedDocumentPayload.TextContent(
                fileName = fileName,
                fileTypeLabel = "Word (DOCX)",
                byteSize = bytes.size,
                extractedText = text
            )
        }

        // 4. OOXML Excel (.xlsx)
        if (lowerName.endsWith(".xlsx") || mime.contains("spreadsheetml")) {
            val text = extractXlsxText(bytes).take(MAX_EXTRACTED_CHARS)
            if (text.isBlank()) throw IllegalArgumentException("No readable cells found inside XLSX workbook.")
            return@runCatching ExtractedDocumentPayload.TextContent(
                fileName = fileName,
                fileTypeLabel = "Excel (XLSX)",
                byteSize = bytes.size,
                extractedText = text
            )
        }

        // 5. Legacy Excel / Word (.xls, .doc)
        if (lowerName.endsWith(".xls") || lowerName.endsWith(".doc") ||
            mime == "application/vnd.ms-excel" || mime == "application/msword"
        ) {
            val label = if (lowerName.endsWith(".xls") || mime.contains("excel")) "Excel (XLS)" else "Word (DOC)"
            val extracted = extractLegacyOfficeText(bytes).take(MAX_EXTRACTED_CHARS)
            if (extracted.isBlank()) {
                throw IllegalArgumentException("Could not extract readable text from $fileName. Try saving as .xlsx, .docx, or .pdf.")
            }
            return@runCatching ExtractedDocumentPayload.TextContent(
                fileName = fileName,
                fileTypeLabel = label,
                byteSize = bytes.size,
                extractedText = extracted
            )
        }

        // 6. RTF
        if (lowerName.endsWith(".rtf") || mime == "application/rtf" || mime == "text/rtf") {
            val raw = String(bytes, StandardCharsets.UTF_8)
            val cleaned = stripRtf(raw).take(MAX_EXTRACTED_CHARS)
            return@runCatching ExtractedDocumentPayload.TextContent(
                fileName = fileName,
                fileTypeLabel = "RTF Document",
                byteSize = bytes.size,
                extractedText = cleaned
            )
        }

        // 7. Generic ZIP check (in case MIME wasn't set for a .docx or .xlsx)
        if (isZipArchive(bytes)) {
            val zipText = runCatching {
                val asXlsx = extractXlsxText(bytes)
                if (asXlsx.isNotBlank()) return@runCatching "Excel (XLSX)" to asXlsx
                val asDocx = extractDocxText(bytes)
                if (asDocx.isNotBlank()) return@runCatching "Word (DOCX)" to asDocx
                null
            }.getOrNull()
            if (zipText != null) {
                return@runCatching ExtractedDocumentPayload.TextContent(
                    fileName = fileName,
                    fileTypeLabel = zipText.first,
                    byteSize = bytes.size,
                    extractedText = zipText.second.take(MAX_EXTRACTED_CHARS)
                )
            }
        }

        // 8. CSV / TSV / TXT / JSON / HTML / XML fallback
        val utf8Text = String(bytes, StandardCharsets.UTF_8)
        val finalText = if (utf8Text.trimStart().startsWith("<html", ignoreCase = true) ||
            utf8Text.trimStart().startsWith("<!doctype html", ignoreCase = true)
        ) {
            stripHtmlTables(utf8Text)
        } else {
            utf8Text
        }.take(MAX_EXTRACTED_CHARS)

        if (finalText.isBlank()) {
            throw IllegalArgumentException("No readable content found in $fileName.")
        }

        val label = when {
            lowerName.endsWith(".csv") -> "CSV Spreadsheet"
            lowerName.endsWith(".tsv") -> "TSV Spreadsheet"
            lowerName.endsWith(".json") -> "JSON File"
            lowerName.endsWith(".html") || lowerName.endsWith(".htm") -> "HTML Table"
            lowerName.endsWith(".xml") -> "XML Document"
            else -> "Text Document"
        }

        ExtractedDocumentPayload.TextContent(
            fileName = fileName,
            fileTypeLabel = label,
            byteSize = bytes.size,
            extractedText = finalText
        )
    }

    private fun countPdfPages(context: Context, bytes: ByteArray): Int = runCatching {
        val tempFile = File.createTempFile("antf_pdf_cnt_", ".pdf", context.cacheDir)
        try {
            tempFile.writeBytes(bytes)
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        } finally {
            tempFile.delete()
        }
    }.getOrDefault(0)

    private fun renderPdfPagesToJpegs(context: Context, bytes: ByteArray, maxPages: Int): List<ByteArray> = runCatching {
        val tempFile = File.createTempFile("antf_pdf_rnd_", ".pdf", context.cacheDir)
        try {
            tempFile.writeBytes(bytes)
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = minOf(renderer.pageCount, maxPages)
                    buildList {
                        for (i in 0 until count) {
                            renderer.openPage(i).use { page ->
                                val targetWidth = 1400
                                val scale = (targetWidth.toFloat() / page.width.coerceAtLeast(1)).coerceIn(1.0f, 2.4f)
                                val bmpWidth = (page.width * scale).toInt().coerceIn(600, 1800)
                                val bmpHeight = (page.height * scale).toInt().coerceIn(600, 2600)
                                val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                                try {
                                    val canvas = Canvas(bitmap)
                                    canvas.drawColor(Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val baos = ByteArrayOutputStream()
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                                    add(baos.toByteArray())
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            tempFile.delete()
        }
    }.getOrDefault(emptyList())

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    private fun startsWithPdfMagic(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() && bytes[3] == 'F'.code.toByte()

    private fun isZipArchive(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    private fun extractDocxText(bytes: ByteArray): String {
        val parts = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name == "word/document.xml" ||
                    (name.startsWith("word/header") && name.endsWith(".xml")) ||
                    (name.startsWith("word/footer") && name.endsWith(".xml"))
                ) {
                    parts[name] = zis.readBytes().toString(StandardCharsets.UTF_8)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val orderedXmls = buildList {
            parts.filterKeys { it.startsWith("word/header") }.values.forEach { add(it) }
            parts["word/document.xml"]?.let { add(it) }
            parts.filterKeys { it.startsWith("word/footer") }.values.forEach { add(it) }
        }
        val out = StringBuilder()
        orderedXmls.forEach { xml ->
            parseWordXml(xml, out)
            out.append('\n')
        }
        return out.toString().trim()
    }

    private fun parseWordXml(xml: String, out: StringBuilder) {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "w:t", "t" -> out.append(parser.nextText())
                        "w:tab", "tab" -> out.append('\t')
                        "w:br", "br" -> out.append('\n')
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "w:tc", "tc" -> out.append(" | ")
                        "w:tr", "tr", "w:p", "p" -> out.append('\n')
                    }
                }
            }
            event = parser.next()
        }
    }

    private fun extractXlsxText(bytes: ByteArray): String {
        var sharedStringsXml: String? = null
        var workbookXml: String? = null
        val sheets = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                when {
                    name == "xl/sharedStrings.xml" -> {
                        sharedStringsXml = zis.readBytes().toString(StandardCharsets.UTF_8)
                    }
                    name == "xl/workbook.xml" -> {
                        workbookXml = zis.readBytes().toString(StandardCharsets.UTF_8)
                    }
                    name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                        sheets[name] = zis.readBytes().toString(StandardCharsets.UTF_8)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        if (sheets.isEmpty()) return ""
        val sharedStrings = sharedStringsXml?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetNames = workbookXml?.let { parseWorkbookSheetNames(it) } ?: emptyList()

        val sortedSheets = sheets.entries.sortedBy { entry ->
            Regex("sheet(\\d+)\\.xml").find(entry.key)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 999
        }

        val result = StringBuilder()
        sortedSheets.forEachIndexed { idx, (_, sheetXml) ->
            val label = sheetNames.getOrNull(idx) ?: "Sheet ${idx + 1}"
            result.appendLine("=== SHEET: $label ===")
            parseWorksheetXmlAligned(sheetXml, sharedStrings, result)
            result.appendLine()
        }
        return result.toString().trim()
    }

    private fun parseWorkbookSheetNames(xml: String): List<String> = runCatching {
        val names = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && (parser.name == "sheet" || parser.name.endsWith(":sheet"))) {
                val n = parser.getAttributeValue(null, "name")
                if (!n.isNullOrBlank()) names.add(n)
            }
            event = parser.next()
        }
        names
    }.getOrDefault(emptyList())

    private fun parseSharedStrings(xml: String): List<String> {
        val list = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var insideSi = false
        val current = StringBuilder()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            insideSi = true
                            current.setLength(0)
                        }
                        "t" -> if (insideSi) current.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si" && insideSi) {
                        list.add(current.toString())
                        insideSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    /**
     * Preserves true column indices using the Excel cell reference (e.g., r="E14")
     * so empty cells never shift subsequent columns left.
     */
    private fun parseWorksheetXmlAligned(xml: String, sharedStrings: List<String>, out: StringBuilder) {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var cellType = ""
        var currentColIdx = -1
        var maxColInRow = -1
        val rowMap = mutableMapOf<Int, String>()
        val currentCellText = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            rowMap.clear()
                            maxColInRow = -1
                            currentColIdx = -1
                        }
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            currentColIdx = parseExcelColIndex(ref).takeIf { it >= 0 } ?: (currentColIdx + 1)
                            currentCellText.setLength(0)
                        }
                        "v" -> {
                            val rawVal = parser.nextText().trim()
                            val resolved = if (cellType == "s") {
                                rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            } else {
                                rawVal
                            }
                            currentCellText.append(resolved)
                        }
                        "t" -> {
                            currentCellText.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "c" -> {
                            val value = currentCellText.toString().replace("\n", " ").replace("\t", " ").trim()
                            if (currentColIdx >= 0) {
                                rowMap[currentColIdx] = value
                                if (value.isNotEmpty() && currentColIdx > maxColInRow) {
                                    maxColInRow = currentColIdx
                                }
                            }
                        }
                        "row" -> {
                            if (maxColInRow >= 0) {
                                val cappedMax = minOf(maxColInRow, 45)
                                val cells = (0..cappedMax).map { col -> rowMap[col].orEmpty() }
                                if (cells.any { it.isNotBlank() }) {
                                    out.appendLine(cells.joinToString("\t"))
                                }
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
    }

    private fun parseExcelColIndex(cellRef: String): Int {
        if (cellRef.isBlank()) return -1
        var col = 0
        var seenLetters = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                seenLetters = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                seenLetters = true
            } else {
                break
            }
        }
        return if (seenLetters) col - 1 else -1
    }

    private fun extractLegacyOfficeText(bytes: ByteArray): String {
        val head = String(bytes, 0, minOf(bytes.size, 512), StandardCharsets.UTF_8).trimStart()
        if (head.startsWith("<html", true) || head.startsWith("<!doctype", true) || head.startsWith("<table", true)) {
            return stripHtmlTables(String(bytes, StandardCharsets.UTF_8))
        }
        if (head.startsWith("<?xml", true) || head.contains("<Workbook", true)) {
            return stripXmlToLines(String(bytes, StandardCharsets.UTF_8))
        }
        if (isZipArchive(bytes)) {
            val xlsx = runCatching { extractXlsxText(bytes) }.getOrDefault("")
            if (xlsx.isNotBlank()) return xlsx
            val docx = runCatching { extractDocxText(bytes) }.getOrDefault("")
            if (docx.isNotBlank()) return docx
        }

        val segments = linkedSetOf<String>()
        val asciiBuf = StringBuilder()
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 32..126 || c == 9 || c == 10 || c == 13) {
                asciiBuf.append(c.toChar())
            } else {
                if (asciiBuf.length >= 3) {
                    val cleaned = asciiBuf.toString().trim()
                    if (cleaned.any { it.isLetterOrDigit() } && !isOleMetadataNoise(cleaned)) {
                        segments.add(cleaned)
                    }
                }
                asciiBuf.setLength(0)
            }
        }
        if (asciiBuf.length >= 3) {
            val cleaned = asciiBuf.toString().trim()
            if (cleaned.any { it.isLetterOrDigit() } && !isOleMetadataNoise(cleaned)) {
                segments.add(cleaned)
            }
        }

        val utf16Buf = StringBuilder()
        var i = 0
        while (i + 1 < bytes.size) {
            val lo = bytes[i].toInt() and 0xFF
            val hi = bytes[i + 1].toInt() and 0xFF
            val code = (hi shl 8) or lo
            if ((code in 32..126) || code == 9 || code == 10 || code == 13 || (code in 0x0A00..0x0A7F) || (code in 0x0900..0x097F)) {
                utf16Buf.append(code.toChar())
                i += 2
            } else {
                if (utf16Buf.length >= 3) {
                    val cleaned = utf16Buf.toString().trim()
                    if (cleaned.any { it.isLetterOrDigit() } && !isOleMetadataNoise(cleaned)) {
                        segments.add(cleaned)
                    }
                }
                utf16Buf.setLength(0)
                i += 2
            }
        }
        return segments.joinToString("\n")
    }

    private fun isOleMetadataNoise(text: String): Boolean {
        val lower = text.lowercase(Locale.US)
        return lower == "root entry" || lower == "workbook" || lower == "summaryinformation" ||
            lower == "documentsummaryinformation" || lower == "worddocument" ||
            lower.startsWith("microsoft excel") || lower.startsWith("microsoft word") ||
            lower == "compobj" || lower == "1table" || lower == "0table"
    }

    private fun stripHtmlTables(html: String): String {
        return html
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("</(tr|p|div|li|h[1-6])>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(td|th)>", RegexOption.IGNORE_CASE), "\t")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{2,}"), "\n")
            .trim()
    }

    private fun stripXmlToLines(xml: String): String {
        return xml
            .replace(Regex("</Row>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</Cell>", RegexOption.IGNORE_CASE), "\t")
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{2,}"), "\n")
            .trim()
    }

    private fun stripRtf(rtf: String): String {
        return rtf
            .replace(Regex("\\\\par\\b"), "\n")
            .replace(Regex("\\\\tab\\b"), "\t")
            .replace(Regex("\\\\[a-zA-Z]+-?\\d*\\s?"), "")
            .replace("{", "")
            .replace("}", "")
            .replace(Regex("\\n{2,}"), "\n")
            .trim()
    }
}
