package com.example.data.ai

object EmotionClassifier {
    fun classify(text: String, isThinking: Boolean = false, isListening: Boolean = false): AvatarEmotion {
        if (isThinking) return AvatarEmotion.CURIOUS
        if (isListening) return AvatarEmotion.CARING
        val lower = text.lowercase()
        return when {
            listOf("awesome", "hurray", "congrats", "brilliant", "excited", "yay", "shabaash", "wah").any { it in lower } ->
                AvatarEmotion.EXCITED
            listOf("sorry", "sad", "tough", "difficult", "upset", "dukh", "chinta mat").any { it in lower } ->
                AvatarEmotion.SAD
            listOf("you've got this", "keep going", "step by step", "proud", "focus", "believe", "mehnat").any { it in lower } ->
                AvatarEmotion.MOTIVATIONAL
            listOf("whoa", "surprising", "unexpected", "wow").any { it in lower } ->
                AvatarEmotion.SURPRISED
            listOf("not sure", "unclear", "ambiguous", "hmm", "let me double-check", "confus").any { it in lower } ->
                AvatarEmotion.CONFUSED
            listOf("good night", "sleep", "rest well", "neend", "so jao").any { it in lower } ->
                AvatarEmotion.SLEEPY
            listOf("?", "curious", "what do you think", "shall we", "interesting").any { it in lower } ->
                AvatarEmotion.CURIOUS
            listOf("happy", "great", "glad", "love to help", "sure!", "smile", "khush").any { it in lower } ->
                AvatarEmotion.HAPPY
            listOf("here for you", "take care", "gentle", "warm", "welcome", "namaste", "good morning").any { it in lower } ->
                AvatarEmotion.CARING
            else -> AvatarEmotion.NEUTRAL
        }
    }
}
