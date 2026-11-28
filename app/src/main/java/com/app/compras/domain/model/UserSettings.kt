package com.app.compras.domain.model

enum class FontChoice { SYSTEM, SANS, SERIF }

data class UserSettings(
    val tutorialCompleted: Boolean = false,
    val fontScale: Float = 1f,
    val fontChoice: FontChoice = FontChoice.SYSTEM,
)

data class UserProfile(val displayName: String = "")
