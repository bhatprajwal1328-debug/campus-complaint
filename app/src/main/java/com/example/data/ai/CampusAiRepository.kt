package com.example.data.ai

import android.util.Log
import com.example.data.model.AiSource
import com.example.data.model.AiTriageResult
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.PublicComplaintDto
import com.example.data.model.SimilarityCluster
import com.example.data.model.SimilarityMatch
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.sqrt

private const val TAG = "CampusAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class CampusAiRepository {

    private val triageSchema = Schema.obj(
        properties = mapOf(
            "suggestedCategory" to Schema.enumeration(
                values = ComplaintCategory.entries.map { it.label },
                description = "Best matching campus complaint category"
            ),
            "suggestedPriority" to Schema.enumeration(
                values = listOf("low", "medium", "high", "urgent"),
                description = "Recommended urgency level"
            ),
            "confidence" to Schema.double(description = "Confidence score between 0.0 and 1.0"),
            "summary" to Schema.string(description = "Concise one-sentence triage summary"),
            "matches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "complaintId" to Schema.string(description = "ID of similar existing complaint"),
                        "similarityScore" to Schema.double(description = "Similarity score 0.0 to 1.0"),
                        "reason" to Schema.string(description = "Why these reports match")
                    )
                ),
                description = "Existing campus complaints that appear to describe the same incident"
            )
        )
    )

    private fun triageConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = triageSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTriageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = triageConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTriageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = triageConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val clusterSchema = Schema.obj(
        properties = mapOf(
            "clusters" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "primaryComplaintId" to Schema.string(),
                        "summary" to Schema.string(),
                        "duplicates" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "complaintId" to Schema.string(),
                                    "similarityScore" to Schema.double(),
                                    "reason" to Schema.string()
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private fun clusterConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = clusterSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryClusterModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = clusterConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackClusterModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = clusterConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // =========================================================================
    // 1. Live Gemini Triage + Similarity Check (with Offline Fallback)
    // =========================================================================

    suspend fun analyzeComplaintDraft(
        title: String,
        description: String,
        location: String,
        existingComplaints: List<PublicComplaintDto>
    ): AiTriageResult = withContext(Dispatchers.Default) {
        val candidates = existingComplaints
            .filter { it.duplicateOfId == null }
            .take(25)

        val candidateBlock = candidates.joinToString("\n") { c ->
            "- id=${c.id} | ticket=${c.ticketCode} | loc=${c.location} | cat=${c.category} | status=${c.status} | title=${c.title} | desc=${c.description.take(120)}"
        }

        val prompt = buildString {
            appendLine("You are the CampusPulse Smart Campus Complaint Triage AI.")
            appendLine("Analyze this new student complaint draft and classify it, assess priority, summarize it in 1 concise sentence, and detect any existing open complaints describing the same underlying campus issue (similarityScore >= 0.55).")
            appendLine()
            appendLine("NEW DRAFT:")
            appendLine("Title: $title")
            appendLine("Location: $location")
            appendLine("Description: $description")
            appendLine()
            if (candidateBlock.isNotBlank()) {
                appendLine("EXISTING CAMPUS COMPLAINTS:")
                appendLine(candidateBlock)
            } else {
                appendLine("EXISTING CAMPUS COMPLAINTS: None")
            }
        }

        try {
            val jsonString = runWithFallback(primaryTriageModel, fallbackTriageModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                throw IllegalStateException("Gemini returned empty JSON.")
            }

            val json = JSONObject(jsonString)
            val category = ComplaintCategory.fromLabel(json.optString("suggestedCategory"))
            val priority = ComplaintPriority.fromDb(json.optString("suggestedPriority"))
            val confidence = json.optDouble("confidence", 0.85).coerceIn(0.0, 1.0)
            val summary = json.optString("summary").ifBlank {
                "Classified under ${category.label} with ${priority.label} priority."
            }

            val candidateById = candidates.associateBy { it.id }
            val matchesArray = json.optJSONArray("matches")
            val matches = buildList {
                if (matchesArray != null) {
                    for (i in 0 until matchesArray.length()) {
                        val obj = matchesArray.optJSONObject(i) ?: continue
                        val cid = obj.optString("complaintId")
                        val existing = candidateById[cid] ?: continue
                        val score = obj.optDouble("similarityScore", 0.0).coerceIn(0.0, 1.0)
                        if (score >= 0.50) {
                            add(
                                SimilarityMatch(
                                    complaintId = existing.id,
                                    ticketCode = existing.ticketCode,
                                    title = existing.title,
                                    location = existing.location,
                                    status = ComplaintStatus.fromDb(existing.status),
                                    similarityScore = score,
                                    reason = obj.optString("reason", "Similar campus issue at ${existing.location}.")
                                )
                            )
                        }
                    }
                }
            }.sortedByDescending { it.similarityScore }

            AiTriageResult(
                suggestedCategory = category,
                suggestedPriority = priority,
                confidence = confidence,
                summary = summary,
                similarMatches = matches,
                source = AiSource.GEMINI_CLOUD
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini triage unavailable, activating offline smart engine fallback", e)
            offlineTriageFallback(title, description, location, candidates)
        }
    }

    // =========================================================================
    // 2. Admin AI Similarity Clustering (with Offline Fallback)
    // =========================================================================

    suspend fun detectDuplicateClusters(
        complaints: List<ComplaintDto>
    ): List<SimilarityCluster> = withContext(Dispatchers.Default) {
        val unlinked = complaints.filter { it.duplicateOfId == null }.take(30)
        if (unlinked.size < 2) return@withContext emptyList()

        val complaintLines = unlinked.joinToString("\n") { c ->
            "- id=${c.id} | ticket=${c.ticketCode} | loc=${c.location} | cat=${c.category} | status=${c.status} | title=${c.title} | desc=${c.description.take(140)}"
        }

        val prompt = """
            Analyze these unlinked campus complaints and identify clusters where 2 or more complaints refer to the same physical or technical incident so administrators can stack duplicates onto a primary ticket.
            Only return clusters that have at least 1 duplicate with similarityScore >= 0.60.

            COMPLAINTS:
            $complaintLines
        """.trimIndent()

        try {
            val jsonString = runWithFallback(primaryClusterModel, fallbackClusterModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) throw IllegalStateException("Empty JSON")

            val byId = unlinked.associateBy { it.id }
            val json = JSONObject(jsonString)
            val clustersJson = json.optJSONArray("clusters") ?: return@withContext emptyList()

            buildList {
                for (i in 0 until clustersJson.length()) {
                    val clusterObj = clustersJson.optJSONObject(i) ?: continue
                    val primaryId = clusterObj.optString("primaryComplaintId")
                    val primary = byId[primaryId] ?: continue
                    val summary = clusterObj.optString("summary", "Related incident reports in ${primary.location}.")
                    val dupsJson = clusterObj.optJSONArray("duplicates") ?: continue
                    val matches = buildList {
                        for (j in 0 until dupsJson.length()) {
                            val d = dupsJson.optJSONObject(j) ?: continue
                            val dupId = d.optString("complaintId")
                            val dup = byId[dupId] ?: continue
                            if (dup.id == primary.id) continue
                            val score = d.optDouble("similarityScore", 0.0).coerceIn(0.0, 1.0)
                            if (score >= 0.55) {
                                add(
                                    SimilarityMatch(
                                        complaintId = dup.id,
                                        ticketCode = dup.ticketCode,
                                        title = dup.title,
                                        location = dup.location,
                                        status = ComplaintStatus.fromDb(dup.status),
                                        similarityScore = score,
                                        reason = d.optString("reason", "Matching issue pattern & location.")
                                    )
                                )
                            }
                        }
                    }
                    if (matches.isNotEmpty()) {
                        add(
                            SimilarityCluster(
                                primaryComplaint = primary,
                                relatedComplaints = matches.sortedByDescending { it.similarityScore },
                                summary = summary,
                                source = AiSource.GEMINI_CLOUD
                            )
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini similarity clustering failed, using offline cosine fallback", e)
            offlineClusterFallback(unlinked)
        }
    }

    // =========================================================================
    // Deterministic Offline Smart Engine Fallback
    // =========================================================================

    private fun offlineTriageFallback(
        title: String,
        description: String,
        location: String,
        existing: List<PublicComplaintDto>
    ): AiTriageResult {
        val text = "$title $description".lowercase()
        val category = inferCategoryOffline(text)
        val priority = inferPriorityOffline(text)
        val queryTokens = tokenize("$title $description $location")

        val matches = existing.mapNotNull { c ->
            val candidateTokens = tokenize("${c.title} ${c.description} ${c.location}")
            var sim = cosineSimilarity(queryTokens, candidateTokens)
            if (c.location.equals(location, ignoreCase = true) && location.isNotBlank()) {
                sim = (sim + 0.18).coerceAtMost(0.99)
            }
            if (c.category.equals(category.label, ignoreCase = true)) {
                sim = (sim + 0.08).coerceAtMost(0.99)
            }
            if (sim >= 0.45) {
                SimilarityMatch(
                    complaintId = c.id,
                    ticketCode = c.ticketCode,
                    title = c.title,
                    location = c.location,
                    status = ComplaintStatus.fromDb(c.status),
                    similarityScore = sim,
                    reason = if (c.location.equals(location, ignoreCase = true)) {
                        "Matching keywords in ${c.location}"
                    } else {
                        "Strong semantic keyword overlap"
                    }
                )
            } else {
                null
            }
        }.sortedByDescending { it.similarityScore }.take(3)

        return AiTriageResult(
            suggestedCategory = category,
            suggestedPriority = priority,
            confidence = 0.78,
            summary = "Offline triage classified this report as ${category.label} (${priority.label} priority).",
            similarMatches = matches,
            source = AiSource.OFFLINE_FALLBACK
        )
    }

    private fun offlineClusterFallback(complaints: List<ComplaintDto>): List<SimilarityCluster> {
        val consumed = mutableSetOf<String>()
        val clusters = mutableListOf<SimilarityCluster>()

        for (i in complaints.indices) {
            val primary = complaints[i]
            if (primary.id in consumed) continue
            val primaryTokens = tokenize("${primary.title} ${primary.description} ${primary.location}")
            val matches = mutableListOf<SimilarityMatch>()

            for (j in i + 1 until complaints.size) {
                val candidate = complaints[j]
                if (candidate.id in consumed) continue
                val candTokens = tokenize("${candidate.title} ${candidate.description} ${candidate.location}")
                var score = cosineSimilarity(primaryTokens, candTokens)
                if (primary.location == candidate.location) score = (score + 0.15).coerceAtMost(0.98)
                if (primary.category == candidate.category) score = (score + 0.08).coerceAtMost(0.98)

                if (score >= 0.55) {
                    consumed.add(candidate.id)
                    matches.add(
                        SimilarityMatch(
                            complaintId = candidate.id,
                            ticketCode = candidate.ticketCode,
                            title = candidate.title,
                            location = candidate.location,
                            status = ComplaintStatus.fromDb(candidate.status),
                            similarityScore = score,
                            reason = "Similar ${candidate.category} report at ${candidate.location}"
                        )
                    )
                }
            }

            if (matches.isNotEmpty()) {
                consumed.add(primary.id)
                clusters.add(
                    SimilarityCluster(
                        primaryComplaint = primary,
                        relatedComplaints = matches.sortedByDescending { it.similarityScore },
                        summary = "${matches.size + 1} overlapping ${primary.category} reports around ${primary.location}.",
                        source = AiSource.OFFLINE_FALLBACK
                    )
                )
            }
        }
        return clusters
    }

    private fun inferCategoryOffline(text: String): ComplaintCategory = when {
        listOf("wifi", "wi-fi", "internet", "network", "router", "projector", "lab pc", "portal", "server").any { it in text } ->
            ComplaintCategory.IT_WIFI
        listOf("wire", "electric", "power", "outage", "light", "bulb", "fan", "ac ", "air condition", "socket", "switch").any { it in text } ->
            ComplaintCategory.ELECTRICAL
        listOf("leak", "pipe", "water", "tap", "flush", "drain", "sink", "toilet", "bathroom").any { it in text } ->
            ComplaintCategory.PLUMBING
        listOf("hostel", "dorm", "mess", "cafeteria", "food", "dining", "canteen", "bed", "roommate").any { it in text } ->
            ComplaintCategory.HOSTEL_DINING
        listOf("clean", "trash", "garbage", "smell", "hygiene", "pest", "dustbin", "sweep").any { it in text } ->
            ComplaintCategory.SANITATION
        listOf("security", "gate", "camera", "cctv", "lock", "theft", "guard", "unsafe", "harass").any { it in text } ->
            ComplaintCategory.SECURITY
        listOf("bus", "shuttle", "parking", "bicycle", "bike", "transport").any { it in text } ->
            ComplaintCategory.TRANSPORT
        listOf("exam", "grade", "classroom", "lecture", "schedule", "library", "lab").any { it in text } ->
            ComplaintCategory.ACADEMICS
        listOf("door", "window", "wall", "roof", "bench", "chair", "elevator", "lift", "stair", "floor").any { it in text } ->
            ComplaintCategory.INFRASTRUCTURE
        else -> ComplaintCategory.OTHER
    }

    private fun inferPriorityOffline(text: String): ComplaintPriority = when {
        listOf("fire", "spark", "shock", "hazard", "emergency", "flood", "urgent", "unsafe", "collapsed", "broken glass").any { it in text } ->
            ComplaintPriority.URGENT
        listOf("outage", "no water", "no power", "down", "blocked", "severe", "security", "lock broken").any { it in text } ->
            ComplaintPriority.HIGH
        listOf("minor", "cosmetic", "suggestion", "slow", "paint").any { it in text } ->
            ComplaintPriority.LOW
        else -> ComplaintPriority.MEDIUM
    }

    private fun tokenize(text: String): Map<String, Int> {
        val stopWords = setOf("the", "and", "for", "with", "that", "this", "from", "have", "been", "are", "was", "not", "near", "block")
        val counts = mutableMapOf<String, Int>()
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stopWords }
            .forEach { token -> counts[token] = (counts[token] ?: 0) + 1 }
        return counts
    }

    private fun cosineSimilarity(a: Map<String, Int>, b: Map<String, Int>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var dot = 0.0
        var magA = 0.0
        var magB = 0.0
        for ((k, v) in a) {
            magA += v * v
            val bv = b[k] ?: 0
            dot += v * bv
        }
        for ((_, v) in b) {
            magB += v * v
        }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom == 0.0) 0.0 else (dot / denom).coerceIn(0.0, 1.0)
    }
}
