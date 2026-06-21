package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content?
)

// --- Custom Parsed Models for Our UI ---

@JsonClass(generateAdapter = true)
data class AIQuizQuestion(
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class AIQuizResponse(
    val questions: List<AIQuizQuestion>
)

@JsonClass(generateAdapter = true)
data class AILessonSection(
    val heading: String,
    val body: String
)

@JsonClass(generateAdapter = true)
data class AILessonResponse(
    val title: String,
    val introduction: String,
    val sections: List<AILessonSection>,
    val summary: String,
    val studyTips: List<String>
)
