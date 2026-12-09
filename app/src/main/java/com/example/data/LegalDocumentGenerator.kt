package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object LegalDocumentGenerator {
    private const val ONE_DAY_MS = 86_400_000L

    fun calculate180DayChallan(dateStr: String, referenceMillis: Long = System.currentTimeMillis()): ChallanDeadlineInfo {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val regDate = fmt.parse(dateStr.trim()) ?: return ChallanDeadlineInfo(0, 180, "N/A")
            val cal = Calendar.getInstance().apply {
                time = regDate
                add(Calendar.DAY_OF_YEAR, 180)
            }
            val dueMillis = cal.timeInMillis
            val daysPassed = (referenceMillis - regDate.time) / ONE_DAY_MS
            val daysLeft = (dueMillis - referenceMillis) / ONE_DAY_MS
            ChallanDeadlineInfo(
                daysPassed = daysPassed,
                daysLeft = daysLeft,
                dueDate = fmt.format(Date(dueMillis))
            )
        } catch (_: Exception) {
            ChallanDeadlineInfo(0, 180, "N/A")
        }
    }

    fun generateHcStatusReport(petition: HcPetition, linkedCase: FirCase?): String {
        val recoveryText = if (linkedCase != null && linkedCase.grossGms > 0) {
            "${linkedCase.grossGms} grams of ${linkedCase.drugType} (${linkedCase.qtyType} Quantity)"
        } else {
            "Commercial Quantity Contraband"
        }
        val ioText = linkedCase?.io?.ifBlank { null } ?: "Investigating Officer, ANTF Ferozepur Range"
        val fslText = linkedCase?.fslDate?.ifBlank { null } ?: "Received from RTFSL Bathinda"

        return buildString {
            appendLine("IN THE HON'BLE HIGH COURT FOR THE STATES OF PUNJAB AND HARYANA AT CHANDIGARH")
            appendLine()
            appendLine("${petition.crmNo} (Diary No: ${petition.diary.ifBlank { "N/A" }})")
            appendLine("Next Date of Hearing: ${petition.nextDate} | ${petition.court}")
            appendLine()
            appendLine("${petition.petitioner}  ...Petitioner")
            appendLine("Versus")
            appendLine("State of Punjab  ...Respondent")
            appendLine()
            appendLine("STATUS REPORT BY WAY OF AFFIDAVIT OF DEPUTY SUPERINTENDENT OF POLICE, ANTI-NARCOTICS TASK FORCE (ANTF), FEROZEPUR RANGE, FEROZEPUR ON BEHALF OF RESPONDENT STATE OF PUNJAB")
            appendLine()
            appendLine("RESPECTFULLY SHOWETH:")
            appendLine("1. That the present petition (${petition.category}) has been filed by the petitioner ${petition.petitioner} (through Counsel ${petition.advocate.ifBlank { "Ld. Counsel" }}) seeking relief in ${petition.fir}, registered under ${petition.sections}.")
            appendLine("2. That during investigation conducted by $ioText, recovery of $recoveryText was effected in strict compliance with mandatory safeguards under Sections 42, 50, 52-A, and 57 of the NDPS Act, 1985.")
            appendLine("3. That the contraband recovered falls within the ambit of Commercial Quantity, attracting the statutory bar under Section 37 of the NDPS Act, 1985.")
            appendLine("4. That the FSL Report ($fslText) confirms the presence of narcotic contraband. The petitioner is actively involved in illicit drug trafficking and if released on bail, is likely to abscond or indulge in similar offences.")
            appendLine()
            appendLine("PRAYER:")
            appendLine("It is, therefore, respectfully prayed that the present petition may kindly be dismissed in the interest of justice.")
            appendLine()
            appendLine("DEPONENT")
            appendLine("Deputy Superintendent of Police,")
            appendLine("Anti-Narcotics Task Force, Ferozepur Range, Ferozepur")
        }
    }

    fun generateDdcStatement(cases: List<FirCase>): String {
        val ready = cases.filter { it.ddcStatus == "DDC Ready" }
        return buildString {
            appendLine("OFFICE OF THE SUPERINTENDENT OF POLICE, ANTI-NARCOTICS TASK FORCE (ANTF), FEROZEPUR RANGE")
            appendLine("STATEMENT OF CASE PROPERTY READY FOR DRUG DISPOSAL COMMITTEE (UNDER NDPS RULES, 2022)")
            appendLine("========================================================================================")
            appendLine()
            if (ready.isEmpty()) {
                appendLine("No pending cases marked DDC Ready at this time.")
            } else {
                ready.forEachIndexed { idx, c ->
                    appendLine("${idx + 1}. FIR No. ${c.firNo} Dated ${c.date}, ${c.ps} (Local PS: ${c.localPs}) | IO: ${c.io}")
                    appendLine("   Drug: ${c.drugType} | Gross: ${c.grossGms}g | Sample: ${c.sampleGms}g | Net Pending Disposal: ${c.netPendingGms}g | FSL Date: ${c.fslDate}")
                }
            }
            appendLine()
            appendLine("========================================================================================")
            appendLine("Submitted for convening Range / High-Level Drug Disposal Committee.")
            appendLine("Superintendent of Police, ANTF Ferozepur Range")
        }
    }

    data class ParsedEDiaryEntry(
        val crmNo: String,
        val petitioner: String,
        val fir: String,
        val nextDate: String,
        val court: String,
        val status: String,
        val category: String
    )

    fun parseEDiaryRawText(rawText: String): List<ParsedEDiaryEntry> {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val caseRegex = Regex(
            "\\b(CRM-M-\\d+-\\d{4}|CRM-\\d+-\\d{4}|CRWP-\\d+-\\d{4}|CRA-S-\\d+-\\d{4}|CRR-\\d+-\\d{4}|CWP-\\d+-\\d{4}|INCOMP-\\d+-\\d{4}|SLP\\(CRL\\)-\\d+-\\d{4})\\b",
            RegexOption.IGNORE_CASE
        )
        val firRegex = Regex("FIR\\s*(?:No\\.?)?\\s*(\\d+/[0-9A-Za-z\\-]+)", RegexOption.IGNORE_CASE)
        val dateRegex = Regex("(?:Next Date|Hearing|Listed on|Date)[:\\s\\-]+(\\d{1,2}[-/]\\d{1,2}[-/]\\d{2,4})", RegexOption.IGNORE_CASE)
        val courtRegex = Regex("(Court\\s*(?:No\\.?)?\\s*\\d+(?:\\s*/\\s*Sr\\.?\\s*\\d+)?)", RegexOption.IGNORE_CASE)
        val partyRegex = Regex("Party\\s+([A-Z\\s@]+)", RegexOption.IGNORE_CASE)

        val entries = mutableMapOf<String, ParsedEDiaryEntry>()
        lines.forEachIndexed { idx, line ->
            val match = caseRegex.find(line) ?: return@forEachIndexed
            val crmNo = match.groupValues[1].uppercase(Locale.US)
            val chunk = lines.subList(idx, minOf(lines.size, idx + 6)).joinToString(" | ")

            val firMatch = firRegex.find(chunk)
            val dateMatch = dateRegex.find(chunk)
            val courtMatch = courtRegex.find(chunk)
            val isDisposed = Regex("disposed|dismissed|allowed|withdrawn", RegexOption.IGNORE_CASE).containsMatchIn(chunk)
            val statusStr = when {
                Regex("bail allowed", RegexOption.IGNORE_CASE).containsMatchIn(chunk) -> "Disposed - Bail Allowed"
                isDisposed -> "Disposed - Dismissed"
                dateMatch != null -> "Listed"
                else -> "Pending"
            }

            val pipeParts = line.split("|").map { it.trim() }
            val petitioner = when {
                pipeParts.size > 1 && !caseRegex.containsMatchIn(pipeParts[1]) && pipeParts[1].isNotBlank() -> pipeParts[1]
                else -> partyRegex.find(chunk)?.groupValues?.getOrNull(1)?.trim() ?: "Petitioner (eDiary)"
            }

            entries[crmNo] = ParsedEDiaryEntry(
                crmNo = crmNo,
                petitioner = petitioner.take(150),
                fir = firMatch?.let { "FIR ${it.groupValues[1]}" } ?: "Linked FIR",
                nextDate = dateMatch?.groupValues?.get(1) ?: "Pending",
                court = courtMatch?.groupValues?.get(1) ?: "High Court Chandigarh",
                status = statusStr,
                category = if (crmNo.startsWith("CRWP")) "Criminal Writ Petition" else "Regular Bail"
            )
        }
        return entries.values.toList()
    }
}
