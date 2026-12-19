package com.example.data.model

import java.text.Normalizer
import java.util.Locale

enum class PlayStatus(val label: String) {
    NONE("Non défini"),
    TO_PLAY("À faire"),
    PLAYING("En cours"),
    COMPLETED("Terminé"),
    MASTERED("100 %"),
    ABANDONED("Abandonné");

    fun toLegacyStatusLabel(): String = when (this) {
        NONE, TO_PLAY -> "Non commencé"
        PLAYING -> "En cours"
        COMPLETED -> "Terminé"
        MASTERED -> "100%"
        ABANDONED -> "Abandonné"
    }

    companion object {
        fun fromString(raw: String?): PlayStatus {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return NONE
            entries.firstOrNull { it.name.equals(cleaned, ignoreCase = true) }?.let { return it }
            val normalized = normalizeToken(cleaned)
            return when {
                normalized == "non defini" || normalized == "none" || normalized == "aucun" -> NONE
                normalized == "a faire" || normalized == "to play" || normalized == "backlog" ||
                    normalized == "non commence" || normalized == "pas commence" -> TO_PLAY
                normalized == "en cours" || normalized == "playing" || normalized == "in progress" -> PLAYING
                normalized == "100" || normalized == "100 %" || normalized == "100%" ||
                    normalized == "mastered" || normalized == "platine" || normalized == "termine 100" ||
                    normalized == "termine a 100" -> MASTERED
                normalized == "termine" || normalized == "completed" || normalized == "fini" ||
                    normalized == "beaten" -> COMPLETED
                normalized == "abandonne" || normalized == "abandoned" || normalized == "dropped" -> ABANDONED
                else -> NONE
            }
        }

        fun fromLegacyStatus(legacyStatus: String?): PlayStatus {
            val normalized = normalizeToken(legacyStatus.orEmpty())
            return when {
                normalized == "en cours" -> PLAYING
                normalized == "100%" || normalized == "100 %" || normalized.contains("100") -> MASTERED
                normalized == "termine" || normalized == "fini" -> COMPLETED
                normalized == "abandonne" -> ABANDONED
                else -> NONE
            }
        }

        fun filterOptions(): List<PlayStatus> = listOf(
            TO_PLAY,
            PLAYING,
            COMPLETED,
            MASTERED,
            ABANDONED
        )
    }
}

enum class SaleStatus(val label: String) {
    KEEP("Conservé"),
    FOR_SALE_OR_TRADE("À vendre / À échanger"),
    SOLD("Vendu");

    companion object {
        fun fromString(raw: String?): SaleStatus {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return KEEP
            entries.firstOrNull { it.name.equals(cleaned, ignoreCase = true) }?.let { return it }
            val normalized = normalizeToken(cleaned)
            return when {
                normalized == "vendu" || normalized == "sold" -> SOLD
                normalized.contains("vendre") || normalized.contains("echanger") ||
                    normalized.contains("echange") || normalized == "for sale" ||
                    normalized == "trade" || normalized == "for sale or trade" ||
                    normalized == "doublon" -> FOR_SALE_OR_TRADE
                else -> KEEP
            }
        }
    }
}

enum class EditionType(val label: String) {
    STANDARD("Standard"),
    COLLECTOR("Collector"),
    PLATINUM("Platinum / Choix des Joueurs"),
    LIMITED_RUN("Limited Run / Tirage limité"),
    OTHER("Autre");

    companion object {
        fun fromString(raw: String?): EditionType {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return STANDARD
            entries.firstOrNull { it.name.equals(cleaned, ignoreCase = true) }?.let { return it }
            val normalized = normalizeToken(cleaned)
            return when {
                normalized.contains("collector") || normalized.contains("coffret") ||
                    normalized.contains("special") || normalized.contains("deluxe") -> COLLECTOR
                normalized.contains("platinum") || normalized.contains("choix des joueurs") ||
                    normalized.contains("player") || normalized.contains("essentials") ||
                    normalized.contains("greatest hits") || normalized.contains("classic") -> PLATINUM
                normalized.contains("limited") || normalized.contains("tirage") ||
                    normalized.contains("lrg") || normalized.contains("strictly") -> LIMITED_RUN
                normalized == "autre" || normalized == "other" -> OTHER
                else -> STANDARD
            }
        }
    }
}

object CollectorMetadataSuggestions {
    val PROVENANCE_SUGGESTIONS: List<String> = listOf(
        "Boutique",
        "Brocante",
        "Vinted",
        "eBay",
        "Leboncoin",
        "Cadeau",
        "Autre"
    )

    val STORAGE_LOCATION_SUGGESTIONS: List<String> = listOf(
        "Étagère",
        "Vitrine",
        "Carton",
        "Salon",
        "Bureau"
    )
}

private fun normalizeToken(value: String): String {
    val decomposed = Normalizer.normalize(value.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
    return decomposed
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace(Regex("[/_-]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}
