package com.example.ui.components.form

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameCatalog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary

@Composable
internal fun GameFormGradingAndValuationSection(
    formState: GameFormState,
    onSubmit: () -> Unit
) {
    // Discogs-like Grading Matrix
    Text(
        "Gradation de l'exemplaire (État)",
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(8.dp))

    GradingSelector(
        label = "État de la Boîte",
        current = formState.boxCondition,
        onSelect = { formState.boxCondition = it }
    )
    Spacer(modifier = Modifier.height(6.dp))
    GradingSelector(
        label = "État de la Notice",
        current = formState.manualCondition,
        onSelect = { formState.manualCondition = it }
    )
    Spacer(modifier = Modifier.height(6.dp))
    GradingSelector(
        label = "Support (Disque/Cartouche)",
        current = formState.mediaCondition,
        onSelect = { formState.mediaCondition = it }
    )

    Spacer(modifier = Modifier.height(16.dp))

    // Pricing & Valuation Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = formState.estimatedValueText,
            onValueChange = { formState.estimatedValueText = it },
            label = { Text("Cote estimée (€)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .weight(1f)
                .testTag("form_estimated_value_input"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = formState.purchasePriceText,
            onValueChange = { formState.purchasePriceText = it },
            label = { Text("Prix payé (€)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Rating Stars (0..5)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Note personnelle :", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row {
            (1..5).forEach { star ->
                IconButton(
                    onClick = { formState.rating = if (formState.rating == star) 0 else star },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "$star étoiles",
                        tint = if (star <= formState.rating) AmberGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Notes / Shelf Storage
    OutlinedTextField(
        value = formState.notes,
        onValueChange = { formState.notes = it },
        label = { Text("Notes personnelles & Emplacement étagère") },
        placeholder = { Text("Ex: Étagère A3, version française, blister d'origine...") },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        minLines = 2,
        maxLines = 4
    )

    Spacer(modifier = Modifier.height(24.dp))

    // Submit Button
    Button(
        onClick = onSubmit,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("form_submit_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = when {
                formState.isEditingExisting -> "Mettre à jour"
                formState.isWishlist -> "Ajouter à la Wishlist"
                else -> "Enregistrer dans GameDex"
            },
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GradingSelector(
    label: String,
    current: String,
    onSelect: (String) -> Unit
) {
    Column {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GameCatalog.conditions.forEach { cond ->
                val isSelected = current == cond
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(cond) },
                    label = { Text(cond, fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandPrimary.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}
