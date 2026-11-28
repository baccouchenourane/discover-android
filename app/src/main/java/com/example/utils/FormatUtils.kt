package com.example.utils

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

private val drawableIdCache = ConcurrentHashMap<String, Int>()

/**
 * Formate une durée en secondes au format `MM:SS`.
 */
fun formatSeconds(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}

/**
 * Formate une durée en secondes en minutes arrondies à l'entier supérieur (ex. `15 min`).
 */
fun formatDurationMinutes(seconds: Int): String {
    val m = (seconds + 59) / 60
    return "$m min"
}

/**
 * Résout et met en cache l'identifiant drawable Android d'une ressource visuelle.
 */
fun resolveDrawableId(context: Context, resName: String): Int {
    val cacheKey = "${context.packageName}:$resName"
    drawableIdCache[cacheKey]?.let { return it }

    val cleanName = resName.removeSuffix(".jpg").removeSuffix(".png").removeSuffix(".webp")
    val id = context.resources.getIdentifier(cleanName, "drawable", context.packageName)
    val resolved = if (id != 0) {
        id
    } else {
        when {
            cleanName.contains("voyager") -> context.resources.getIdentifier("cover_nasa_voyager", "drawable", context.packageName)
            cleanName.contains("dark_side") || cleanName.contains("euclid") || cleanName.contains("roman") || cleanName.contains("nasa") ->
                context.resources.getIdentifier("cover_nasa_dark_side", "drawable", context.packageName)
            cleanName.contains("psychology") -> context.resources.getIdentifier("cover_psychology", "drawable", context.packageName)
            cleanName.contains("science") -> context.resources.getIdentifier("cover_science", "drawable", context.packageName)
            cleanName.contains("philosophy") -> context.resources.getIdentifier("cover_philosophy", "drawable", context.packageName)
            cleanName.contains("history") || cleanName.contains("alexandria") -> context.resources.getIdentifier("cover_history", "drawable", context.packageName)
            else -> context.resources.getIdentifier("cover_psychology", "drawable", context.packageName)
        }
    }
    if (resolved != 0) {
        drawableIdCache[cacheKey] = resolved
    }
    return resolved
}
