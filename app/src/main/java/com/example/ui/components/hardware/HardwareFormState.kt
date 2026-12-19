package com.example.ui.components.hardware

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.model.ConsolePlatform
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Stable
class HardwareFormState(
    initialHardware: HardwareItem?
) {
    val isEditing: Boolean = initialHardware != null && initialHardware.id.isNotBlank()
    private val baseId: String = initialHardware?.id.orEmpty()
    private val baseAddedAt: Long = initialHardware?.addedAt ?: System.currentTimeMillis()

    var name by mutableStateOf(initialHardware?.name.orEmpty())
    var category by mutableStateOf(initialHardware?.resolvedCategory ?: HardwareCategory.CONSOLE)
    var platform by mutableStateOf(initialHardware?.platform.orEmpty())
    var variant by mutableStateOf(initialHardware?.variant.orEmpty())
    var isLimitedEdition by mutableStateOf(initialHardware?.isLimitedEdition ?: false)
    var limitedEditionName by mutableStateOf(initialHardware?.limitedEditionName.orEmpty())

    var hasBox by mutableStateOf(initialHardware?.hasBox ?: false)
    var hasManual by mutableStateOf(initialHardware?.hasManual ?: false)
    var hasOriginalCables by mutableStateOf(initialHardware?.hasOriginalCables ?: false)
    var condition by mutableStateOf(initialHardware?.condition?.ifBlank { "Très bon" } ?: "Très bon")
    var region by mutableStateOf(initialHardware?.region?.ifBlank { "PAL" } ?: "PAL")

    var serialNumber by mutableStateOf(initialHardware?.serialNumber.orEmpty())
    var modifications by mutableStateOf(initialHardware?.modifications.orEmpty())

    var purchasePriceText by mutableStateOf(
        initialHardware?.purchasePrice?.takeIf { it > 0.0 }?.let { formatEditableAmount(it) }.orEmpty()
    )
    var estimatedValueText by mutableStateOf(
        initialHardware?.estimatedValue?.takeIf { it > 0.0 }?.let { formatEditableAmount(it) }.orEmpty()
    )
    var purchaseDate by mutableStateOf(initialHardware?.purchaseDate.orEmpty())
    var provenance by mutableStateOf(initialHardware?.provenance.orEmpty())
    var storageLocation by mutableStateOf(initialHardware?.storageLocation.orEmpty())
    var photoUri by mutableStateOf(initialHardware?.photoUri.orEmpty())
    var notes by mutableStateOf(initialHardware?.notes.orEmpty())

    var showValidationError by mutableStateOf(false)

    fun applyConsole(console: ConsolePlatform) {
        platform = console.name
    }

    fun setPurchaseDateToday() {
        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
        purchaseDate = formatter.format(Date())
    }

    fun validateAndBuildHardware(): HardwareItem? {
        if (name.isBlank()) {
            showValidationError = true
            return null
        }
        val parsedPurchase = parseOptionalAmount(purchasePriceText)
        val parsedEstimated = parseOptionalAmount(estimatedValueText)
        return HardwareItem(
            id = baseId,
            name = name.trim(),
            category = category.name,
            platform = platform.trim(),
            variant = variant.trim(),
            isLimitedEdition = isLimitedEdition,
            limitedEditionName = if (isLimitedEdition) limitedEditionName.trim() else "",
            hasBox = hasBox,
            hasManual = hasManual,
            hasOriginalCables = hasOriginalCables,
            condition = condition.trim().ifBlank { "Très bon" },
            serialNumber = serialNumber.trim(),
            modifications = modifications.trim(),
            region = region.trim().ifBlank { "PAL" },
            purchasePrice = parsedPurchase,
            estimatedValue = parsedEstimated,
            purchaseDate = purchaseDate.trim(),
            provenance = provenance.trim(),
            storageLocation = storageLocation.trim(),
            photoUri = photoUri.trim(),
            notes = notes.trim(),
            addedAt = baseAddedAt
        ).sanitizedForFirestore()
    }

    private fun parseOptionalAmount(raw: String): Double? {
        val cleaned = raw.trim().replace(',', '.').replace(" ", "")
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    private fun formatEditableAmount(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", value)
        }
    }
}

@Composable
fun rememberHardwareFormState(initialHardware: HardwareItem?): HardwareFormState {
    return remember(initialHardware?.id, initialHardware?.addedAt) {
        HardwareFormState(initialHardware)
    }
}
