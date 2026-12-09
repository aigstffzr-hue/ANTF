package com.example.drive

import android.content.Context
import com.example.data.DocumentExtractor
import com.example.data.ExtractedDocumentPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class DriveFileItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val modifiedTime: String = "",
    val sizeBytes: Long = 0L
) {
    val isFolder: Boolean get() = mimeType == FOLDER_MIME
    val isGoogleSheet: Boolean get() = mimeType == GOOGLE_SHEET_MIME
    val isGoogleDoc: Boolean get() = mimeType == GOOGLE_DOC_MIME

    val friendlyType: String
        get() = when {
            isFolder -> "Folder"
            isGoogleSheet -> "Google Sheet"
            isGoogleDoc -> "Google Doc"
            mimeType == "application/pdf" || name.endsWith(".pdf", true) -> "PDF"
            mimeType.contains("spreadsheetml") || name.endsWith(".xlsx", true) -> "Excel (XLSX)"
            mimeType == "application/vnd.ms-excel" || name.endsWith(".xls", true) -> "Excel (XLS)"
            mimeType.contains("wordprocessingml") || name.endsWith(".docx", true) -> "Word (DOCX)"
            mimeType == "application/msword" || name.endsWith(".doc", true) -> "Word (DOC)"
            mimeType.startsWith("image/") -> "Image"
            name.endsWith(".csv", true) -> "CSV"
            else -> "File"
        }

    companion object {
        const val FOLDER_MIME = "application/vnd.google-apps.folder"
        const val GOOGLE_SHEET_MIME = "application/vnd.google-apps.spreadsheet"
        const val GOOGLE_DOC_MIME = "application/vnd.google-apps.document"
    }
}

object GoogleDriveService {
    private const val BASE_URL = "https://www.googleapis.com/drive/v3/files"
    private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    private const val DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    private const val MAX_DOWNLOAD_BYTES = 25 * 1024 * 1024

    fun extractDriveIdFromInput(raw: String): String {
        val trimmed = raw.trim()
        val patterns = listOf(
            Regex("/file/d/([a-zA-Z0-9_-]{10,})"),
            Regex("/spreadsheets/d/([a-zA-Z0-9_-]{10,})"),
            Regex("/document/d/([a-zA-Z0-9_-]{10,})"),
            Regex("/folders/([a-zA-Z0-9_-]{10,})"),
            Regex("[?&]id=([a-zA-Z0-9_-]{10,})")
        )
        for (regex in patterns) {
            val match = regex.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return trimmed
    }

    suspend fun listFiles(
        accessToken: String,
        folderId: String? = null,
        searchQuery: String = ""
    ): Result<List<DriveFileItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val queryParts = mutableListOf("trashed = false")
            if (!folderId.isNullOrBlank()) {
                val safeFolder = folderId.replace("'", "")
                queryParts.add("'$safeFolder' in parents")
            }
            val cleanedSearch = searchQuery.trim().replace("'", "\\'")
            if (cleanedSearch.isNotBlank()) {
                queryParts.add("name contains '$cleanedSearch'")
            }
            val q = URLEncoder.encode(queryParts.joinToString(" and "), StandardCharsets.UTF_8.name())
            val fields = URLEncoder.encode("files(id,name,mimeType,modifiedTime,size)", StandardCharsets.UTF_8.name())
            val orderBy = URLEncoder.encode("folder,modifiedTime desc", StandardCharsets.UTF_8.name())
            val url = "$BASE_URL?q=$q&fields=$fields&orderBy=$orderBy&pageSize=60&supportsAllDrives=true&includeItemsFromAllDrives=true"

            val jsonStr = executeGetText(url, accessToken)
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("files")
            buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val item = DriveFileItem(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            mimeType = obj.optString("mimeType"),
                            modifiedTime = obj.optString("modifiedTime"),
                            sizeBytes = obj.optString("size").toLongOrNull() ?: 0L
                        )
                        if (item.id.isNotBlank() && isSupportedOrFolder(item)) {
                            add(item)
                        }
                    }
                }
            }
        }
    }

    suspend fun getFileMetadata(
        accessToken: String,
        rawIdOrUrl: String
    ): Result<DriveFileItem> = withContext(Dispatchers.IO) {
        runCatching {
            val id = extractDriveIdFromInput(rawIdOrUrl)
            if (id.isBlank()) throw IllegalArgumentException("Please enter a valid Google Drive file/folder link or ID.")
            val fields = URLEncoder.encode("id,name,mimeType,modifiedTime,size", StandardCharsets.UTF_8.name())
            val url = "$BASE_URL/${URLEncoder.encode(id, StandardCharsets.UTF_8.name())}?fields=$fields&supportsAllDrives=true"
            val obj = JSONObject(executeGetText(url, accessToken))
            DriveFileItem(
                id = obj.optString("id", id),
                name = obj.optString("name", "Drive File"),
                mimeType = obj.optString("mimeType"),
                modifiedTime = obj.optString("modifiedTime"),
                sizeBytes = obj.optString("size").toLongOrNull() ?: 0L
            )
        }
    }

    suspend fun listSupportedFilesInFolder(
        accessToken: String,
        folderId: String
    ): Result<List<DriveFileItem>> = withContext(Dispatchers.IO) {
        listFiles(accessToken, folderId = folderId).map { items ->
            items.filter { !it.isFolder && isSupportedDocument(it) }
        }
    }

    suspend fun downloadAsPayload(
        context: Context,
        accessToken: String,
        file: DriveFileItem
    ): Result<ExtractedDocumentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = URLEncoder.encode(file.id, StandardCharsets.UTF_8.name())
            val (downloadUrl, effectiveName, effectiveMime) = when {
                file.isGoogleSheet -> Triple(
                    "$BASE_URL/$encodedId/export?mimeType=${URLEncoder.encode(XLSX_MIME, StandardCharsets.UTF_8.name())}",
                    if (file.name.endsWith(".xlsx", true)) file.name else "${file.name}.xlsx",
                    XLSX_MIME
                )
                file.isGoogleDoc -> Triple(
                    "$BASE_URL/$encodedId/export?mimeType=${URLEncoder.encode(DOCX_MIME, StandardCharsets.UTF_8.name())}",
                    if (file.name.endsWith(".docx", true)) file.name else "${file.name}.docx",
                    DOCX_MIME
                )
                else -> Triple(
                    "$BASE_URL/$encodedId?alt=media&supportsAllDrives=true",
                    file.name,
                    file.mimeType
                )
            }

            val bytes = executeGetBytes(downloadUrl, accessToken)
            DocumentExtractor.extractFromBytes(context, effectiveName, effectiveMime, bytes).getOrThrow()
        }
    }

    fun isSupportedOrFolder(item: DriveFileItem): Boolean =
        item.isFolder || isSupportedDocument(item)

    fun isSupportedDocument(item: DriveFileItem): Boolean {
        val m = item.mimeType.lowercase()
        val n = item.name.lowercase()
        return item.isGoogleSheet ||
            item.isGoogleDoc ||
            m == "application/pdf" ||
            m.contains("spreadsheetml") ||
            m.contains("wordprocessingml") ||
            m == "application/vnd.ms-excel" ||
            m == "application/msword" ||
            m.startsWith("text/") ||
            m.startsWith("image/") ||
            n.endsWith(".pdf") || n.endsWith(".docx") || n.endsWith(".doc") ||
            n.endsWith(".xlsx") || n.endsWith(".xls") || n.endsWith(".csv") ||
            n.endsWith(".txt") || n.endsWith(".rtf") || n.endsWith(".json") ||
            n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png")
    }

    private fun executeGetText(urlStr: String, accessToken: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Google Drive API error ($code): ${extractDriveErrorMessage(body)}")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun executeGetBytes(urlStr: String, accessToken: String): ByteArray {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 45_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
                throw IllegalStateException("Google Drive download failed ($code): ${extractDriveErrorMessage(errBody)}")
            }
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_DOWNLOAD_BYTES) {
                        throw IllegalArgumentException("Drive file exceeds 25 MB limit.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun extractDriveErrorMessage(body: String): String = runCatching {
        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty().ifBlank { body.take(160) }
    }.getOrDefault(body.take(160))
}
