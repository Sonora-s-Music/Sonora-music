package com.music.bitchord.ui.screens

internal fun parseSavedNameParts(savedName: String?): Pair<String, String>? {
    val normalized = savedName
        ?.trim()
        ?.split(Regex("\\s+"))
        ?.filter { it.isNotEmpty() }
        ?.joinToString(" ")
        .orEmpty()
    if (normalized.isEmpty()) return null
    val first = normalized.substringBefore(' ')
    return normalized to first
}

internal fun resolveHomeGreetingName(
    savedName: String?,
    fitsFullName: (String) -> Boolean,
): String? {
    val (full, first) = parseSavedNameParts(savedName) ?: return null
    if (full == first) return full
    return if (fitsFullName(full)) full else first
}
