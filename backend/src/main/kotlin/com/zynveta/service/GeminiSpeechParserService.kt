package com.zynveta.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.zynveta.dto.ParsedTransactionDto
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import java.util.Base64

@Service
class GeminiSpeechParserService(
    @Value("\${zynveta.gemini.api-key}") private val apiKey: String,
    @Value("\${zynveta.gemini.model}") private val model: String,
    @Value("\${zynveta.gemini.base-url}") private val baseUrl: String,
    private val objectMapper: ObjectMapper
) {
    private val restTemplate = RestTemplate()

    private val systemInstruction = """
        You are Zynveta, an expert Kenyan retail bookkeeping parser for small dukas, hardware stores, and pharmacies.
        Parse English, Swahili, and Sheng code-switching accurately:
        - "deni", "kwa deni", "kwa mkopo" => paymentStatus CREDIT or PARTIAL.
        - "amelipa half" / "amelipa nusu" => amountPaidKes = totalAmountKes / 2, balanceDueKes = remainder.
        - "mifuko" = bags, "rwabe" = 200, "mia" = 100, "elfu" = 1000, "boda" = delivery expense.
        Return strict JSON matching the provided schema.
    """.trimIndent()

    fun parse(
        transcript: String?,
        inventoryContextJson: String?,
        audioBytes: ByteArray?,
        audioMimeType: String?
    ): ParsedTransactionDto {
        val parts = mutableListOf<Map<String, Any>>()
        val contextBlock = buildString {
            appendLine("Inventory Context JSON:")
            appendLine(inventoryContextJson ?: "[]")
            if (!transcript.isNullOrBlank()) {
                appendLine("Transcript: \"$transcript\"")
            } else {
                appendLine("Transcribe and extract the retail transaction from the attached audio.")
            }
        }
        parts.add(mapOf("text" to contextBlock))

        if (audioBytes != null && audioBytes.isNotEmpty()) {
            val base64Audio = Base64.getEncoder().encodeToString(audioBytes)
            parts.add(
                mapOf(
                    "inline_data" to mapOf(
                        "mime_type" to (audioMimeType ?: "audio/wav"),
                        "data" to base64Audio
                    )
                )
            )
        }

        val responseSchema = mapOf(
            "type" to "OBJECT",
            "required" to listOf(
                "intent", "items", "paymentStatus", "totalAmountKes",
                "amountPaidKes", "balanceDueKes", "notes"
            ),
            "properties" to mapOf(
                "intent" to mapOf(
                    "type" to "STRING",
                    "enum" to listOf("SALE", "RESTOCK", "CREDIT_PAYMENT", "EXPENSE")
                ),
                "items" to mapOf(
                    "type" to "ARRAY",
                    "items" to mapOf(
                        "type" to "OBJECT",
                        "required" to listOf("name", "quantity", "unit", "unitPriceKes", "lineTotalKes"),
                        "properties" to mapOf(
                            "name" to mapOf("type" to "STRING"),
                            "quantity" to mapOf("type" to "NUMBER"),
                            "unit" to mapOf("type" to "STRING"),
                            "unitPriceKes" to mapOf("type" to "INTEGER"),
                            "lineTotalKes" to mapOf("type" to "INTEGER")
                        )
                    )
                ),
                "paymentStatus" to mapOf(
                    "type" to "STRING",
                    "enum" to listOf("PAID", "CREDIT", "PARTIAL")
                ),
                "totalAmountKes" to mapOf("type" to "INTEGER"),
                "amountPaidKes" to mapOf("type" to "INTEGER"),
                "balanceDueKes" to mapOf("type" to "INTEGER"),
                "customerName" to mapOf("type" to "STRING", "nullable" to true),
                "notes" to mapOf("type" to "STRING"),
                "clarificationNeeded" to mapOf("type" to "STRING", "nullable" to true)
            )
        )

        val requestPayload = mapOf(
            "system_instruction" to mapOf("parts" to listOf(mapOf("text" to systemInstruction))),
            "contents" to listOf(mapOf("role" to "user", "parts" to parts)),
            "generationConfig" to mapOf(
                "responseMimeType" to "application/json",
                "responseSchema" to responseSchema,
                "temperature" to 0.1
            )
        )

        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON
            set("x-goog-api-key", apiKey)
        }
        val endpoint = "$baseUrl/models/$model:generateContent"
        val rawBody = restTemplate.postForObject(
            endpoint,
            HttpEntity(requestPayload, headers),
            String::class.java
        ) ?: throw IllegalStateException("Empty response from Gemini API")

        val root = objectMapper.readTree(rawBody)
        val jsonText = root.path("candidates")
            .path(0)
            .path("content")
            .path("parts")
            .path(0)
            .path("text")
            .asText()

        require(jsonText.isNotBlank()) { "Gemini returned empty structured JSON payload" }
        return objectMapper.readValue(jsonText, ParsedTransactionDto::class.java)
    }
}
