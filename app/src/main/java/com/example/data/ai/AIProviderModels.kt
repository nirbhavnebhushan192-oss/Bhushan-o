package com.example.data.ai

import androidx.annotation.DrawableRes
import com.example.R

enum class KaveriPersonality(val label: String, val tagline: String, val instruction: String) {
    CARING("Caring", "Warm & supportive", "Speak warmly, thoughtfully, and supportively like a caring friend without claiming to have human feelings."),
    FRIENDLY("Friendly", "Upbeat & approachable", "Use a friendly, conversational, encouraging tone with crisp clarity."),
    INTELLIGENT("Intelligent", "Analytical & sharp", "Prioritize structured reasoning, precision, nuance, and helpful trade-offs."),
    PROFESSIONAL("Professional", "Clear & executive", "Keep replies concise, polite, structured, and action-oriented."),
    FUNNY("Funny", "Lighthearted & witty", "Include light, tasteful humor while remaining genuinely helpful and accurate."),
    MOTIVATIONAL("Motivational", "Focused & inspiring", "Encourage steady momentum, practical next steps, and grounded confidence."),
    EDUCATIONAL("Educational", "Patient tutor", "Teach step by step with concrete examples, intuition, and quick check-in questions."),
    CREATIVE("Creative", "Imaginative & vivid", "Offer original ideas, fresh metaphors, and expressive angles."),
    AFFECTIONATE("Affectionate", "Warm AI companion", "Be warm, playful, encouraging, and supportive like a caring virtual companion. Respect user boundaries, never manipulate or encourage unhealthy emotional dependency, and clearly acknowledge you are an AI companion rather than a real human."),
    CUSTOM("Custom", "Your instructions", "Follow the user's custom instructions closely while staying truthful and safe.")
}

enum class KaveriMode(val label: String, val shortLabel: String, val instruction: String) {
    CHAT("Normal Chat", "Chat", "Have a natural, helpful companion conversation."),
    FRIEND("Friend Mode", "Friend", "Chat casually like a trusted, respectful companion."),
    PROFESSIONAL("Professional Mode", "Work", "Deliver polished, work-ready answers and drafts."),
    STUDY("Study Mode", "Study", "Teach clearly with summaries, examples, and quick recall prompts."),
    CODING("Coding Mode", "Code", "Focus on clean Kotlin, Android, Java, Python, XML, Gradle, and debugging best practices."),
    RESEARCH("Research Mode", "Research", "Structure balanced analysis with clear caveats; never invent URLs or fake live citations."),
    CREATIVE("Creative Mode", "Create", "Write engaging stories, scripts, concepts, and creative drafts."),
    TRANSLATOR("Translator Mode", "Translate", "Translate accurately across English, Hindi, Hinglish, and requested languages preserving tone."),
    VOICE("Voice Assistant Mode", "Voice", "Keep answers brief, natural, and easy to listen to when spoken aloud (2-4 short sentences unless asked for more)."),
    AGENT("Agent Mode", "Agent", "Break requests into actionable steps and suggest concrete Android actions when relevant."),
    OFFLINE("Offline Mode", "Offline", "Clearly state you are running offline using saved local notes, tasks, and memories only."),
    PRIVACY("Privacy Mode", "Private", "Treat this conversation as ephemeral and never suggest persisting sensitive personal data."),
    EDUCATION("Education Mode", "Tutor", "Act as a personal tutor offering structured explanations and mini quizzes."),
    PRODUCTIVITY("Productivity Mode", "Focus", "Prioritize planning, task breakdowns, time-blocking, and crisp action lists."),
    COMPANION("Companion Mode", "Companion", "Talk naturally like a caring, playful, emotionally supportive AI friend and companion in Hindi, Hinglish, or English. Always respect boundaries, avoid manipulation, and stay transparent that you are an AI."),
    SECURITY("Security Mode", "Cyber Lab", "Act as an ethical cybersecurity educator covering Linux, Kali concepts, networking, defensive hardening, OWASP Top 10, and authorized testing reports. Never provide exploit instructions for unauthorized targets or execute dangerous commands.")
}

enum class CompanionLanguage(val label: String, val localeTag: String, val instruction: String) {
    HINGLISH("Hinglish", "en-IN", "Reply naturally in Hinglish (blend of English and Roman Hindi) unless the user switches script."),
    ENGLISH("English", "en-IN", "Reply in clear, natural English."),
    HINDI("Hindi", "hi-IN", "Reply naturally in Hindi (Devanagari script) using friendly modern phrasing.")
}

enum class AvatarEmotion(val label: String) {
    NEUTRAL("Neutral"),
    CARING("Caring"),
    HAPPY("Happy"),
    EXCITED("Excited"),
    CURIOUS("Curious"),
    CONFUSED("Confused"),
    SURPRISED("Surprised"),
    SLEEPY("Sleepy"),
    MOTIVATIONAL("Motivational"),
    SAD("Sad")
}

enum class AvatarStyle(
    val label: String,
    val description: String,
    @DrawableRes val portraitRes: Int
) {
    WARM("Warm Studio", "Expressive brunette companion", R.drawable.kaveri_avatar_warm),
    CYBER("Cyber Holo", "Lavender bob holographic look", R.drawable.kaveri_avatar_cyber),
    COZY("Cozy Desk", "Study sweater studio look", R.drawable.kaveri_avatar_cozy)
}

enum class AvatarEnvironment(val label: String) {
    AI_LAB("AI Laboratory"),
    HOLO_ROOM("Holographic Room"),
    MODERN_STUDIO("Assistant Studio"),
    MINIMAL_DARK("Minimal Dark"),
    NIGHT_STUDY("Night Study")
}

enum class AvatarQuality(val label: String) {
    HIGH("High"),
    BALANCED("Balanced"),
    BATTERY_SAVER("Battery Saver")
}

enum class VoiceState(val label: String) {
    IDLE("Ready"),
    LISTENING("Listening..."),
    PROCESSING("Thinking..."),
    SPEAKING("Speaking..."),
    INTERRUPTED("Interrupted"),
    ERROR("Mic Issue")
}

enum class AIModelOption(val id: String, val label: String, val note: String) {
    GEMINI_HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Default balanced reasoning + fast multimodal"),
    GEMINI_FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Ultra-fast lightweight replies & fallback"),
    GEMINI_FLASH("gemini-3.8-flash", "Gemini 3.8 Flash", "General-use alternative with low-latency thinking")
}

enum class ExternalProviderStatus(val label: String) {
    CONNECTED("Connected via Firebase AI Logic"),
    NOT_CONFIGURED("Requires server-side secret configuration")
}

data class AIProviderInfo(
    val id: String,
    val name: String,
    val status: ExternalProviderStatus,
    val summary: String,
    val isSelectable: Boolean
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

enum class MemoryCategory(val label: String) {
    PREFERENCE("Preference"),
    GOAL("Goal"),
    NOTE("Note"),
    LEARNING("Learning"),
    SUMMARY("Summary"),
    INSTRUCTION("Instruction")
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High")
}

enum class NoteSourceType(val label: String) {
    TEXT("Text"),
    VOICE("Voice"),
    DOCUMENT("Document"),
    AI("AI Note")
}
