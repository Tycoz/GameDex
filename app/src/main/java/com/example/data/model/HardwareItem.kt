package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.Normalizer
import java.util.Locale

enum class HardwareCategory(
    val label: String,
    val pluralLabel: String
) {
    CONSOLE("Console", "Consoles"),
    CONTROLLER("Manette", "Manettes"),
    ACCESSORY("Accessoire", "Accessoires");

    companion object {
        fun fromString(raw: String?): HardwareCategory {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return CONSOLE
            entries.firstOrNull { it.name.equals(cleaned, ignoreCase = true) }?.let { return it }
            val normalized = Normalizer.normalize(cleaned.lowercase(Locale.ROOT), Normalizer.Form.NFD)
                .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                .trim()
            return when {
                normalized.startsWith("manette") || normalized.contains("controller") ||
                    normalized.contains("pad") || normalized.contains("joy") -> CONTROLLER
                normalized.startsWith("accessoire") || normalized.contains("accessory") ||
                    normalized.contains("peripherique") || normalized.contains("cable") -> ACCESSORY
                else -> CONSOLE
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class HardwareItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = HardwareCategory.CONSOLE.name,
    val platform: String = "",
    val variant: String = "",
    val isLimitedEdition: Boolean = false,
    val limitedEditionName: String = "",
    val hasBox: Boolean = false,
    val hasManual: Boolean = false,
    val hasOriginalCables: Boolean = false,
    val condition: String = "Très bon",
    val serialNumber: String = "",
    val modifications: String = "",
    val region: String = "PAL",
    val purchasePrice: Double? = null,
    val estimatedValue: Double? = null,
    val purchaseDate: String = "",
    val provenance: String = "",
    val storageLocation: String = "",
    val photoUri: String = "",
    val notes: String = "",
    val addedAt: Long = System.currentTimeMillis()
) {
    @get:Exclude
    val resolvedCategory: HardwareCategory
        get() = HardwareCategory.fromString(category)

    @get:Exclude
    val isModded: Boolean
        get() = modifications.isNotBlank()

    @get:Exclude
    val completenessLabels: List<String>
        get() = buildList {
            if (hasBox) add("Boîte")
            if (hasManual) add("Notice")
            if (hasOriginalCables) add("Câbles d'origine")
        }

    fun toCreateMap(): Map<String, Any> {
        val sanitized = sanitizedForFirestore()
        val map = mutableMapOf<String, Any>(
            "name" to sanitized.name,
            "category" to sanitized.category,
            "platform" to sanitized.platform,
            "variant" to sanitized.variant,
            "isLimitedEdition" to sanitized.isLimitedEdition,
            "limitedEditionName" to sanitized.limitedEditionName,
            "hasBox" to sanitized.hasBox,
            "hasManual" to sanitized.hasManual,
            "hasOriginalCables" to sanitized.hasOriginalCables,
            "condition" to sanitized.condition,
            "serialNumber" to sanitized.serialNumber,
            "modifications" to sanitized.modifications,
            "region" to sanitized.region,
            "purchaseDate" to sanitized.purchaseDate,
            "provenance" to sanitized.provenance,
            "storageLocation" to sanitized.storageLocation,
            "photoUri" to sanitized.photoUri,
            "notes" to sanitized.notes,
            "addedAt" to sanitized.addedAt
        )
        sanitized.purchasePrice?.let { map["purchasePrice"] = it }
        sanitized.estimatedValue?.let { map["estimatedValue"] = it }
        return map
    }

    fun toUpdateMap(): Map<String, Any> {
        val sanitized = sanitizedForFirestore()
        val map = mutableMapOf<String, Any>(
            "name" to sanitized.name,
            "category" to sanitized.category,
            "platform" to sanitized.platform,
            "variant" to sanitized.variant,
            "isLimitedEdition" to sanitized.isLimitedEdition,
            "limitedEditionName" to sanitized.limitedEditionName,
            "hasBox" to sanitized.hasBox,
            "hasManual" to sanitized.hasManual,
            "hasOriginalCables" to sanitized.hasOriginalCables,
            "condition" to sanitized.condition,
            "serialNumber" to sanitized.serialNumber,
            "modifications" to sanitized.modifications,
            "region" to sanitized.region,
            "purchaseDate" to sanitized.purchaseDate,
            "provenance" to sanitized.provenance,
            "storageLocation" to sanitized.storageLocation,
            "photoUri" to sanitized.photoUri,
            "notes" to sanitized.notes
        )
        val safePurchase = sanitized.purchasePrice
        map["purchasePrice"] = safePurchase ?: FieldValue.delete()
        val safeEstimated = sanitized.estimatedValue
        map["estimatedValue"] = safeEstimated ?: FieldValue.delete()
        return map
    }

    fun sanitizedForFirestore(): HardwareItem {
        val safeCategory = HardwareCategory.fromString(category).name
        val safePurchase = purchasePrice?.takeIf { it.isFinite() }?.coerceAtLeast(0.0)
        val safeEstimated = estimatedValue?.takeIf { it.isFinite() }?.coerceAtLeast(0.0)
        val safeLimitedName = if (isLimitedEdition) {
            limitedEditionName.trim().take(MAX_SHORT_TEXT_LENGTH)
        } else {
            ""
        }
        return copy(
            name = name.trim().ifBlank { "Matériel sans nom" }.take(MAX_NAME_LENGTH),
            category = safeCategory,
            platform = platform.trim().take(MAX_PLATFORM_LENGTH),
            variant = variant.trim().take(MAX_SHORT_TEXT_LENGTH),
            limitedEditionName = safeLimitedName,
            condition = condition.trim().ifBlank { "Très bon" }.take(MAX_TINY_TEXT_LENGTH),
            serialNumber = serialNumber.trim().take(MAX_SERIAL_LENGTH),
            modifications = modifications.trim().take(MAX_MODS_LENGTH),
            region = region.trim().ifBlank { "PAL" }.take(MAX_TINY_TEXT_LENGTH),
            purchasePrice = safePurchase,
            estimatedValue = safeEstimated,
            purchaseDate = purchaseDate.trim().take(MAX_TINY_TEXT_LENGTH),
            provenance = provenance.trim().take(MAX_SHORT_TEXT_LENGTH),
            storageLocation = storageLocation.trim().take(MAX_SHORT_TEXT_LENGTH),
            photoUri = photoUri.trim().take(MAX_PHOTO_URI_LENGTH),
            notes = notes.trim().take(MAX_NOTES_LENGTH),
            addedAt = addedAt.coerceAtLeast(1L)
        )
    }

    companion object {
        const val MAX_NAME_LENGTH = 150
        const val MAX_PLATFORM_LENGTH = 60
        const val MAX_SHORT_TEXT_LENGTH = 100
        const val MAX_TINY_TEXT_LENGTH = 30
        const val MAX_SERIAL_LENGTH = 80
        const val MAX_MODS_LENGTH = 300
        const val MAX_NOTES_LENGTH = 1000
        const val MAX_PHOTO_URI_LENGTH = 500

        val CONDITION_OPTIONS: List<String> = listOf(
            "Neuf",
            "Très bon",
            "Bon",
            "Correct",
            "Pour pièces"
        )

        val REGION_OPTIONS: List<String> = listOf(
            "PAL",
            "NTSC-U",
            "NTSC-J",
            "Region Free"
        )
    }
}
