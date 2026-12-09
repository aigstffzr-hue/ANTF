package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

/**
 * Shared full-coverage Gemini extraction engine used by both the interactive UI importer
 * and the 6-hour Google Drive background WorkManager sync worker.
 */
object AiDocumentExtractionEngine {
    private const val TAG = "AntfExtractAI"
    private const val PRIMARY_TIMEOUT_MS = 35_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val systemPrompt: Content = content {
        text(
            "You are a precision data extraction officer for ANTF Ferozepur Range, Punjab Police. " +
                "CRITICAL COMPLETENESS RULE: Extract EVERY SINGLE ROW, FIR, accused person, recovery quantity, " +
                "FSL date, DDC status, seized vehicle/cash/weapon, IO/GO name, stage, and High Court/Supreme Court " +
                "petition present in the provided document or section. NEVER skip, summarize, or truncate rows. " +
                "Convert kg to integer grams (1 kg = 1000 gms; e.g., 2.450 kg -> 2450). " +
                "If multiple accused appear for one FIR, include ALL of them inside that FIR's accused array. " +
                "Keep JSON compact: omit any optional field not explicitly stated in the document, keep changeNotes under 8 words or omit it, " +
                "and never fabricate records."
        )
    }

    private val schema: Schema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief 1-sentence summary of extracted records"),
            "firUpdates" to Schema.array(
                description = "All extracted FIR cases, drug recoveries, FSL/DDC statuses, vehicles, and accused",
                items = Schema.obj(
                    properties = mapOf(
                        "firNo" to Schema.string(description = "FIR number only, e.g. 249 or 115"),
                        "year" to Schema.integer(description = "4-digit FIR year, e.g. 2026"),
                        "date" to Schema.string(description = "FIR date YYYY-MM-DD if present"),
                        "ps" to Schema.string(description = "Police station if present"),
                        "localPs" to Schema.string(description = "Local PS / area / district if present"),
                        "sections" to Schema.string(description = "NDPS/IPC/BNS/Arms sections"),
                        "qtyType" to Schema.enumeration(
                            values = listOf("Commercial", "Heavy", "Intermediate", "Without Recovery"),
                            description = "NDPS quantity classification"
                        ),
                        "stage" to Schema.enumeration(
                            values = listOf("UI", "UT", "Convicted", "Acquittal", "Cancellation"),
                            description = "Case stage"
                        ),
                        "io" to Schema.string(description = "Investigating Officer rank and name"),
                        "go" to Schema.string(description = "Gazetted Officer rank and name"),
                        "fslDate" to Schema.string(description = "FSL date or status (e.g. N.R., 12.05.2026)"),
                        "ddcStatus" to Schema.string(description = "DDC status e.g. DDC Ready, FSL Pending, Disposed (DDC)"),
                        "drugType" to Schema.string(description = "Drug/contraband type e.g. Heroin, Opium, ICE, Poppy Husk, Pills"),
                        "grossGms" to Schema.integer(description = "Gross recovered weight in integer grams"),
                        "sampleGms" to Schema.integer(description = "Sample weight in integer grams"),
                        "netPendingGms" to Schema.integer(description = "Net pending weight for DDC in integer grams"),
                        "vehicle" to Schema.string(description = "Seized vehicle, cash, drone, or weapon details"),
                        "vehicleStatus" to Schema.string(description = "Vehicle custody status e.g. In PS Malkhana, Sapurdari"),
                        "changeNotes" to Schema.string(description = "Short <=8 word summary of extracted fields"),
                        "accused" to Schema.array(
                            description = "All accused persons mentioned for this FIR",
                            items = Schema.obj(
                                properties = mapOf(
                                    "name" to Schema.string(description = "Full name of accused"),
                                    "address" to Schema.string(description = "Village/PS address"),
                                    "role" to Schema.string(description = "Main Accused, Co-Accused, or Nominated u/s 29"),
                                    "arrestDate" to Schema.string(description = "Arrest date or Pending"),
                                    "status" to Schema.enumeration(
                                        values = listOf("Jail", "Bail", "Not Arrested", "PO"),
                                        description = "Custody status"
                                    ),
                                    "jail" to Schema.string(description = "Jail or bail details")
                                ),
                                optionalProperties = listOf("address", "role", "arrestDate", "status", "jail")
                            )
                        )
                    ),
                    optionalProperties = listOf(
                        "date", "ps", "localPs", "sections", "qtyType", "stage", "io", "go",
                        "fslDate", "ddcStatus", "drugType", "grossGms", "sampleGms",
                        "netPendingGms", "vehicle", "vehicleStatus", "changeNotes", "accused"
                    )
                )
            ),
            "hcUpdates" to Schema.array(
                description = "All extracted High Court or Supreme Court bail/writ petitions",
                items = Schema.obj(
                    properties = mapOf(
                        "crmNo" to Schema.string(description = "Case number e.g. CRM-M-59500-2026 or CRWP-101-2026"),
                        "petitioner" to Schema.string(description = "Petitioner name"),
                        "fir" to Schema.string(description = "Linked FIR reference"),
                        "sections" to Schema.string(description = "Legal sections"),
                        "category" to Schema.string(description = "Regular Bail, Anticipatory Bail, Criminal Writ Petition, etc."),
                        "nextDate" to Schema.string(description = "Next hearing date"),
                        "court" to Schema.string(description = "Court room / bench"),
                        "diary" to Schema.string(description = "Diary number"),
                        "advocate" to Schema.string(description = "Advocate name"),
                        "status" to Schema.string(description = "Listed, Pending, Disposed - Bail Allowed, Disposed - Dismissed"),
                        "replyStatus" to Schema.string(description = "Status report or affidavit filing status")
                    ),
                    optionalProperties = listOf(
                        "fir", "sections", "category", "nextDate", "court",
                        "diary", "advocate", "status", "replyStatus"
                    )
                )
            )
        ),
        optionalProperties = listOf("firUpdates", "hcUpdates")
    )

    private fun modelConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 32768
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = modelConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = modelConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun extractAll(
        payload: ExtractedDocumentPayload,
        existingCases: List<FirCase>,
        userInstruction: String = "",
        onProgress: (String) -> Unit = {}
    ): AiImportPreview {
        val existingRef = existingCases.take(100).joinToString(", ") { "${it.firNo}/${it.year}" }

        return when (payload) {
            is ExtractedDocumentPayload.TextContent -> {
                val chunks = splitSheetAwareChunks(payload.extractedText, maxChunkChars = 7_500, maxChunks = 40)
                if (chunks.size == 1) {
                    onProgress("Extracting all cases and details from ${payload.fileName}...")
                    val prompt = buildTextPrompt(payload.fileName, payload.fileTypeLabel, chunks.first(), userInstruction, existingRef, null)
                    executeSinglePass(prompt, payload.fileName, payload.fileTypeLabel)
                } else {
                    val firMap = linkedMapOf<String, AiExtractedFirUpdate>()
                    val hcMap = linkedMapOf<String, AiExtractedHcUpdate>()
                    var lastModel = "Gemini Document AI"
                    var succeededChunks = 0

                    chunks.forEachIndexed { idx, chunk ->
                        currentCoroutineContext().ensureActive()
                        onProgress("Reading section ${idx + 1} of ${chunks.size} (${firMap.size} FIRs, ${hcMap.size} HC found)...")
                        val prompt = buildTextPrompt(
                            fileName = payload.fileName,
                            fileTypeLabel = payload.fileTypeLabel,
                            chunkText = chunk,
                            userInstruction = userInstruction,
                            existingRef = existingRef,
                            sectionInfo = "Section ${idx + 1} of ${chunks.size}"
                        )
                        val chunkResult = runCatching {
                            executeSinglePass(prompt, payload.fileName, payload.fileTypeLabel)
                        }.onFailure { err ->
                            if (err is CancellationException && err !is TimeoutCancellationException) throw err
                            Log.w(TAG, "Chunk ${idx + 1}/${chunks.size} failed: ${err.message}")
                        }.getOrNull()

                        if (chunkResult != null) {
                            succeededChunks++
                            lastModel = chunkResult.modelLabel
                            mergeExtractedFirsInto(firMap, chunkResult.firUpdates)
                            mergeExtractedHcsInto(hcMap, chunkResult.hcUpdates)
                        }
                    }

                    if (succeededChunks == 0) {
                        throw IllegalStateException("Could not extract records from ${payload.fileName}. Please check connectivity and try again.")
                    }

                    AiImportPreview(
                        fileName = payload.fileName,
                        fileTypeLabel = payload.fileTypeLabel,
                        modelLabel = lastModel,
                        summary = "Scanned $succeededChunks/${chunks.size} sections: extracted ${firMap.size} FIR cases & ${hcMap.size} High Court petitions.",
                        firUpdates = firMap.values.toList(),
                        hcUpdates = hcMap.values.toList()
                    )
                }
            }

            is ExtractedDocumentPayload.PagedPdf -> {
                val pagesPerBatch = 2
                val batches = payload.pageJpegs.chunked(pagesPerBatch)
                val firMap = linkedMapOf<String, AiExtractedFirUpdate>()
                val hcMap = linkedMapOf<String, AiExtractedHcUpdate>()
                var lastModel = "Gemini Document AI"
                var succeededBatches = 0

                batches.forEachIndexed { batchIdx, jpegs ->
                    currentCoroutineContext().ensureActive()
                    val startPage = batchIdx * pagesPerBatch + 1
                    val endPage = startPage + jpegs.size - 1
                    onProgress("Scanning PDF pages $startPage–$endPage of ${payload.totalPages} (${firMap.size} FIRs found)...")

                    val prompt = content {
                        jpegs.forEach { jpeg -> inlineData(jpeg, "image/jpeg") }
                        text(
                            buildString {
                                appendLine("Extract EVERY SINGLE FIR case, drug recovery (in integer grams), accused person, vehicle, FSL date, DDC status, IO/GO, and High Court petition visible on PDF pages $startPage–$endPage of ${payload.totalPages} (${payload.fileName}).")
                                appendLine("Do NOT skip any row. Return compact JSON and omit blank optional fields.")
                                if (userInstruction.isNotBlank()) appendLine("USER DIRECTIVE: ${userInstruction.trim()}")
                                if (existingRef.isNotBlank()) appendLine("EXISTING FIR INDEX: $existingRef")
                            }
                        )
                    }

                    val batchResult = runCatching {
                        executeSinglePass(prompt, payload.fileName, payload.fileTypeLabel)
                    }.onFailure { err ->
                        if (err is CancellationException && err !is TimeoutCancellationException) throw err
                        Log.w(TAG, "PDF batch $startPage-$endPage failed: ${err.message}")
                    }.getOrNull()

                    if (batchResult != null) {
                        succeededBatches++
                        lastModel = batchResult.modelLabel
                        mergeExtractedFirsInto(firMap, batchResult.firUpdates)
                        mergeExtractedHcsInto(hcMap, batchResult.hcUpdates)
                    }
                }

                if (succeededBatches == 0) {
                    throw IllegalStateException("Could not scan pages of ${payload.fileName}. Please retry.")
                }

                AiImportPreview(
                    fileName = payload.fileName,
                    fileTypeLabel = payload.fileTypeLabel,
                    modelLabel = lastModel,
                    summary = "Scanned ${payload.pageJpegs.size} of ${payload.totalPages} PDF pages: extracted ${firMap.size} FIR cases & ${hcMap.size} High Court petitions.",
                    firUpdates = firMap.values.toList(),
                    hcUpdates = hcMap.values.toList()
                )
            }

            is ExtractedDocumentPayload.InlineBinary -> {
                onProgress("Analyzing ${payload.fileTypeLabel} (${payload.fileName})...")
                val prompt = content {
                    inlineData(payload.bytes, payload.mimeType)
                    text(
                        buildString {
                            appendLine("Extract EVERY SINGLE FIR case, drug recovery (in integer grams), accused person, vehicle, FSL date, DDC status, IO/GO, and High Court petition from this ${payload.fileTypeLabel} (${payload.fileName}).")
                            appendLine("Do NOT skip or summarize any row. Return compact JSON and omit blank optional fields.")
                            if (userInstruction.isNotBlank()) appendLine("USER DIRECTIVE: ${userInstruction.trim()}")
                            if (existingRef.isNotBlank()) appendLine("EXISTING FIR INDEX: $existingRef")
                        }
                    )
                }
                executeSinglePass(prompt, payload.fileName, payload.fileTypeLabel)
            }
        }
    }

    private fun buildTextPrompt(
        fileName: String,
        fileTypeLabel: String,
        chunkText: String,
        userInstruction: String,
        existingRef: String,
        sectionInfo: String?
    ): Content = content {
        text(
            buildString {
                appendLine("Extract EVERY SINGLE FIR case, drug recovery (integer grams), accused person, vehicle, FSL date, DDC status, IO/GO, and High Court petition from this $fileTypeLabel ($fileName)${sectionInfo?.let { " [$it]" } ?: ""}.")
                appendLine("CRITICAL: Extract ALL rows completely. Do NOT skip any row. Return compact JSON and omit absent optional fields.")
                if (userInstruction.isNotBlank()) appendLine("USER DIRECTIVE: ${userInstruction.trim()}")
                if (existingRef.isNotBlank()) appendLine("EXISTING FIR INDEX: $existingRef")
                appendLine()
                appendLine("=== DOCUMENT CONTENT ===")
                appendLine(chunkText)
            }
        )
    }

    /**
     * Splits large spreadsheets/tables cleanly by sheet and line boundaries,
     * preserving the current sheet name and header row at the top of every chunk.
     */
    private fun splitSheetAwareChunks(text: String, maxChunkChars: Int, maxChunks: Int): List<String> {
        if (text.length <= maxChunkChars) return listOf(text)
        val lines = text.lines()
        val chunks = mutableListOf<String>()
        val current = StringBuilder()

        var currentSheetBanner = ""
        var currentSheetHeader = ""
        var expectHeaderNext = false

        // Detect default header if no === SHEET: banner exists
        if (!lines.firstOrNull().orEmpty().startsWith("=== SHEET:")) {
            currentSheetHeader = lines.take(2).joinToString("\n")
        }

        for (line in lines) {
            if (line.startsWith("=== SHEET:")) {
                currentSheetBanner = line
                currentSheetHeader = ""
                expectHeaderNext = true
            } else if (expectHeaderNext && line.isNotBlank()) {
                currentSheetHeader = line
                expectHeaderNext = false
            }

            if (current.length + line.length + 1 > maxChunkChars && current.isNotEmpty()) {
                chunks.add(current.toString())
                if (chunks.size >= maxChunks) break
                current.setLength(0)
                if (currentSheetBanner.isNotBlank()) current.appendLine(currentSheetBanner)
                if (currentSheetHeader.isNotBlank()) current.appendLine(currentSheetHeader)
            }
            current.appendLine(line)
        }
        if (current.isNotEmpty() && chunks.size < maxChunks) {
            chunks.add(current.toString())
        }
        return chunks.ifEmpty { listOf(text.take(maxChunkChars)) }
    }

    /**
     * Non-destructively aggregates multiple rows/pages belonging to the same FIR
     * (e.g., multiple accused or multiple sheets referencing the same FIR No/Year).
     */
    fun mergeExtractedFirsInto(
        target: LinkedHashMap<String, AiExtractedFirUpdate>,
        incoming: List<AiExtractedFirUpdate>
    ) {
        incoming.forEach { item ->
            val normFir = normalizeFirNo(item.firNo)
            if (normFir.isBlank()) return@forEach
            val key = "${item.year}_$normFir"
            val prev = target[key]
            if (prev == null) {
                target[key] = item.copy(key = "${key}_${target.size}")
            } else {
                val mergedAccused = mergeExtractedAccused(prev.accused, item.accused)
                val mergedGross = maxNullable(prev.grossGms, item.grossGms)
                val mergedSample = maxNullable(prev.sampleGms, item.sampleGms)
                val mergedNet = item.netPendingGms ?: prev.netPendingGms
                target[key] = prev.copy(
                    date = item.date.ifBlank { prev.date },
                    ps = item.ps.ifBlank { prev.ps },
                    localPs = item.localPs.ifBlank { prev.localPs },
                    sections = item.sections.ifBlank { prev.sections },
                    qtyType = item.qtyType.ifBlank { prev.qtyType },
                    stage = item.stage.ifBlank { prev.stage },
                    io = item.io.ifBlank { prev.io },
                    go = item.go.ifBlank { prev.go },
                    fslDate = preferFsl(prev.fslDate, item.fslDate),
                    ddcStatus = item.ddcStatus.ifBlank { prev.ddcStatus },
                    drugType = item.drugType.ifBlank { prev.drugType },
                    grossGms = mergedGross,
                    sampleGms = mergedSample,
                    netPendingGms = mergedNet,
                    vehicle = preferNonNil(prev.vehicle, item.vehicle),
                    vehicleStatus = preferNonNil(prev.vehicleStatus, item.vehicleStatus),
                    accused = mergedAccused,
                    changeNotes = item.changeNotes.ifBlank { prev.changeNotes }
                )
            }
        }
    }

    fun mergeExtractedHcsInto(
        target: LinkedHashMap<String, AiExtractedHcUpdate>,
        incoming: List<AiExtractedHcUpdate>
    ) {
        incoming.forEach { item ->
            val key = item.crmNo.trim().uppercase()
            if (key.isBlank()) return@forEach
            val prev = target[key]
            if (prev == null) {
                target[key] = item.copy(key = "${key}_${target.size}")
            } else {
                target[key] = prev.copy(
                    petitioner = item.petitioner.ifBlank { prev.petitioner },
                    fir = item.fir.ifBlank { prev.fir },
                    sections = item.sections.ifBlank { prev.sections },
                    category = item.category.ifBlank { prev.category },
                    nextDate = item.nextDate.ifBlank { prev.nextDate },
                    court = item.court.ifBlank { prev.court },
                    diary = item.diary.ifBlank { prev.diary },
                    advocate = item.advocate.ifBlank { prev.advocate },
                    status = item.status.ifBlank { prev.status },
                    replyStatus = item.replyStatus.ifBlank { prev.replyStatus }
                )
            }
        }
    }

    private fun mergeExtractedAccused(
        first: List<AiExtractedAccused>,
        second: List<AiExtractedAccused>
    ): List<AiExtractedAccused> {
        if (second.isEmpty()) return first
        if (first.isEmpty()) return second
        val out = first.toMutableList()
        second.forEach { inc ->
            val idx = out.indexOfFirst { it.name.equals(inc.name, ignoreCase = true) }
            if (idx >= 0) {
                val cur = out[idx]
                out[idx] = cur.copy(
                    address = inc.address.ifBlank { cur.address },
                    role = inc.role.ifBlank { cur.role },
                    arrestDate = inc.arrestDate.ifBlank { cur.arrestDate },
                    status = inc.status.ifBlank { cur.status },
                    jail = inc.jail.ifBlank { cur.jail }
                )
            } else {
                out.add(inc)
            }
        }
        return out.take(25)
    }

    private fun normalizeFirNo(raw: String): String =
        raw.trim()
            .replace(Regex("^FIR\\s*(?:No\\.?)?\\s*", RegexOption.IGNORE_CASE), "")
            .substringBefore("/")
            .trim()
            .removePrefix("0")
            .ifBlank { raw.trim() }
            .lowercase()

    private fun maxNullable(a: Long?, b: Long?): Long? = when {
        a == null -> b
        b == null -> a
        else -> maxOf(a, b)
    }

    private fun preferFsl(prev: String, incoming: String): String = when {
        incoming.isBlank() -> prev
        incoming.equals("N.R.", true) && prev.isNotBlank() && !prev.equals("N.R.", true) -> prev
        else -> incoming
    }

    private fun preferNonNil(prev: String, incoming: String): String = when {
        incoming.isBlank() || incoming.equals("Nil", true) || incoming.equals("N/A", true) -> prev
        else -> incoming
    }

    private suspend fun executeSinglePass(
        prompt: Content,
        fileName: String,
        fileTypeLabel: String
    ): AiImportPreview {
        val primaryBuffer = StringBuilder()
        try {
            val json = withTimeout(PRIMARY_TIMEOUT_MS) {
                collectStreamJsonInto(primaryModel, prompt, primaryBuffer)
            }
            if (json.isNotBlank()) {
                return AiImportJsonParser.parse(json, fileName, fileTypeLabel, "Gemini Document AI (Primary)")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; checking salvage before fallback", e)
            AiImportJsonParser.parsePartialOrNull(primaryBuffer.toString(), fileName, fileTypeLabel, "Gemini Document AI (Primary)")
                ?.let { return it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ResponseStoppedException) {
            Log.w(TAG, "Primary model hit MAX_TOKENS; checking salvage before fallback", e)
            AiImportJsonParser.parsePartialOrNull(primaryBuffer.toString(), fileName, fileTypeLabel, "Gemini Document AI (Primary)")
                ?.let { return it }
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }

        val fallbackBuffer = StringBuilder()
        return try {
            val fallbackJson = withTimeout(FALLBACK_TIMEOUT_MS) {
                collectStreamJsonInto(fallbackModel, prompt, fallbackBuffer)
            }
            if (fallbackJson.isBlank()) {
                throw IllegalStateException("AI returned an empty result. Please try again.")
            }
            AiImportJsonParser.parse(fallbackJson, fileName, fileTypeLabel, "Gemini Document AI (Fast)")
        } catch (e: ResponseStoppedException) {
            AiImportJsonParser.parsePartialOrNull(fallbackBuffer.toString(), fileName, fileTypeLabel, "Gemini Document AI (Fast)")
                ?: throw e
        }
    }

    private suspend fun collectStreamJsonInto(
        model: GenerativeModel,
        prompt: Content,
        buffer: StringBuilder
    ): String {
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString().trim()
    }

    private fun isTransientFailure(e: Throwable): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) {
                return false
            }
            return msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                msg.contains("unavailable") || msg.contains("resource_exhausted") ||
                msg.contains("overloaded") || msg.contains("high demand") || msg.contains("quota")
        }
        return false
    }
}
