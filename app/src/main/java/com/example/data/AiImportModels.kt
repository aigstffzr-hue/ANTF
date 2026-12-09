package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class AiExtractedAccused(
    val name: String,
    val address: String = "",
    val role: String = "",
    val arrestDate: String = "",
    val status: String = "",
    val jail: String = ""
)

data class AiExtractedFirUpdate(
    val key: String,
    val firNo: String,
    val year: Long,
    val date: String = "",
    val ps: String = "",
    val localPs: String = "",
    val sections: String = "",
    val qtyType: String = "",
    val stage: String = "",
    val io: String = "",
    val go: String = "",
    val fslDate: String = "",
    val ddcStatus: String = "",
    val drugType: String = "",
    val grossGms: Long? = null,
    val sampleGms: Long? = null,
    val netPendingGms: Long? = null,
    val vehicle: String = "",
    val vehicleStatus: String = "",
    val accused: List<AiExtractedAccused> = emptyList(),
    val changeNotes: String = ""
)

data class AiExtractedHcUpdate(
    val key: String,
    val crmNo: String,
    val petitioner: String,
    val fir: String = "",
    val sections: String = "",
    val category: String = "",
    val nextDate: String = "",
    val court: String = "",
    val diary: String = "",
    val advocate: String = "",
    val status: String = "",
    val replyStatus: String = ""
)

data class AiImportPreview(
    val fileName: String,
    val fileTypeLabel: String,
    val modelLabel: String,
    val summary: String,
    val firUpdates: List<AiExtractedFirUpdate>,
    val hcUpdates: List<AiExtractedHcUpdate>
)

object AiImportJsonParser {
    fun parse(
        jsonString: String,
        fileName: String,
        fileTypeLabel: String,
        modelLabel: String
    ): AiImportPreview {
        val root = JSONObject(jsonString)
        val summary = root.optString("summary").ifBlank { "Document analyzed successfully." }

        val firUpdates = mutableListOf<AiExtractedFirUpdate>()
        val firArray = root.optJSONArray("firUpdates") ?: JSONArray()
        for (i in 0 until firArray.length()) {
            val obj = firArray.optJSONObject(i) ?: continue
            val firNo = obj.optString("firNo").trim()
            if (firNo.isBlank()) continue
            val year = obj.optLong("year", 2026L).coerceIn(2000L, 2100L)

            val accusedList = mutableListOf<AiExtractedAccused>()
            val accArr = obj.optJSONArray("accused")
            if (accArr != null) {
                for (j in 0 until accArr.length()) {
                    val aObj = accArr.optJSONObject(j) ?: continue
                    val name = aObj.optString("name").trim()
                    if (name.isBlank()) continue
                    accusedList.add(
                        AiExtractedAccused(
                            name = name,
                            address = aObj.optString("address").trim(),
                            role = aObj.optString("role").trim(),
                            arrestDate = aObj.optString("arrestDate").trim(),
                            status = aObj.optString("status").trim(),
                            jail = aObj.optString("jail").trim()
                        )
                    )
                }
            }

            firUpdates.add(
                AiExtractedFirUpdate(
                    key = "${year}_${firNo}_$i",
                    firNo = firNo,
                    year = year,
                    date = obj.optString("date").trim(),
                    ps = obj.optString("ps").trim(),
                    localPs = obj.optString("localPs").trim(),
                    sections = obj.optString("sections").trim(),
                    qtyType = obj.optString("qtyType").trim(),
                    stage = obj.optString("stage").trim(),
                    io = obj.optString("io").trim(),
                    go = obj.optString("go").trim(),
                    fslDate = obj.optString("fslDate").trim(),
                    ddcStatus = obj.optString("ddcStatus").trim(),
                    drugType = obj.optString("drugType").trim(),
                    grossGms = if (obj.has("grossGms") && !obj.isNull("grossGms")) obj.optLong("grossGms").coerceAtLeast(0L) else null,
                    sampleGms = if (obj.has("sampleGms") && !obj.isNull("sampleGms")) obj.optLong("sampleGms").coerceAtLeast(0L) else null,
                    netPendingGms = if (obj.has("netPendingGms") && !obj.isNull("netPendingGms")) obj.optLong("netPendingGms").coerceAtLeast(0L) else null,
                    vehicle = obj.optString("vehicle").trim(),
                    vehicleStatus = obj.optString("vehicleStatus").trim(),
                    accused = accusedList,
                    changeNotes = obj.optString("changeNotes").trim()
                )
            )
        }

        val hcUpdates = mutableListOf<AiExtractedHcUpdate>()
        val hcArray = root.optJSONArray("hcUpdates") ?: JSONArray()
        for (i in 0 until hcArray.length()) {
            val obj = hcArray.optJSONObject(i) ?: continue
            val crmNo = obj.optString("crmNo").trim().uppercase()
            if (crmNo.isBlank()) continue
            hcUpdates.add(
                AiExtractedHcUpdate(
                    key = "${crmNo}_$i",
                    crmNo = crmNo,
                    petitioner = obj.optString("petitioner").trim().ifBlank { "Petitioner" },
                    fir = obj.optString("fir").trim(),
                    sections = obj.optString("sections").trim(),
                    category = obj.optString("category").trim(),
                    nextDate = obj.optString("nextDate").trim(),
                    court = obj.optString("court").trim(),
                    diary = obj.optString("diary").trim(),
                    advocate = obj.optString("advocate").trim(),
                    status = obj.optString("status").trim(),
                    replyStatus = obj.optString("replyStatus").trim()
                )
            )
        }

        return AiImportPreview(
            fileName = fileName,
            fileTypeLabel = fileTypeLabel,
            modelLabel = modelLabel,
            summary = summary,
            firUpdates = firUpdates,
            hcUpdates = hcUpdates
        )
    }

    /**
     * Salvages all complete JSON objects from a truncated stream if Gemini hit MAX_TOKENS
     * on a very large PDF/register, preventing total loss of extracted records.
     */
    fun parsePartialOrNull(
        truncatedJson: String,
        fileName: String,
        fileTypeLabel: String,
        modelLabel: String
    ): AiImportPreview? {
        if (truncatedJson.length < 20) return null
        val firSection = extractCompleteObjectsFromArray(truncatedJson, "firUpdates")
        val hcSection = extractCompleteObjectsFromArray(truncatedJson, "hcUpdates")
        if (firSection.isEmpty() && hcSection.isEmpty()) return null

        val rebuilt = JSONObject().apply {
            put(
                "summary",
                "Large document reached output limit; recovered ${firSection.size} FIR and ${hcSection.size} High Court records."
            )
            put("firUpdates", JSONArray().apply { firSection.forEach { put(it) } })
            put("hcUpdates", JSONArray().apply { hcSection.forEach { put(it) } })
        }
        return runCatching {
            parse(rebuilt.toString(), fileName, fileTypeLabel, "$modelLabel (Partial)")
        }.getOrNull()
    }

    private fun extractCompleteObjectsFromArray(raw: String, arrayKey: String): List<JSONObject> {
        val keyIdx = raw.indexOf("\"$arrayKey\"")
        if (keyIdx < 0) return emptyList()
        val arrayStart = raw.indexOf('[', keyIdx)
        if (arrayStart < 0) return emptyList()

        val objects = mutableListOf<JSONObject>()
        var inString = false
        var escaped = false
        var depth = 0
        var objStart = -1

        for (i in (arrayStart + 1) until raw.length) {
            val ch = raw[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) objStart = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && objStart >= 0) {
                            val slice = raw.substring(objStart, i + 1)
                            runCatching { JSONObject(slice) }.getOrNull()?.let { objects.add(it) }
                            objStart = -1
                        }
                    }
                }
                ']' -> {
                    if (depth == 0) break
                }
            }
        }
        return objects
    }
}

