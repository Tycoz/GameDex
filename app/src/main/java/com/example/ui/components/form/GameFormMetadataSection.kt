package com.example.ui.components.form

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FORM_COMPLETENESS_OPTIONS = listOf("CIB", "Loose", "Boîte sans notice", "Neuf scellé")

@Composable
internal fun GameFormMetadataSection(
    formState: GameFormState
) {
    // Completeness picker
    Text(
        "Complétude (Format physique)",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(4.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FORM_COMPLETENESS_OPTIONS.forEach { comp ->
            val isSelected = formState.completeness == comp
            FilterChip(
                selected = isSelected,
                onClick = { formState.completeness = comp },
                label = { Text(comp, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Format & Region Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = formState.format,
            onValueChange = { formState.format = it },
            label = { Text("Support") },
            placeholder = { Text("Cartouche / Disque") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = formState.region,
            onValueChange = { formState.region = it },
            label = { Text("Région") },
            placeholder = { Text("PAL / NTSC-U") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Year & Genre Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = formState.releaseYearText,
            onValueChange = { formState.releaseYearText = it },
            label = { Text("Année") },
            placeholder = { Text("1998") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = formState.genre,
            onValueChange = { formState.genre = it },
            label = { Text("Genre") },
            placeholder = { Text("Action / RPG") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Publisher & Barcode Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = formState.publisher,
            onValueChange = { formState.publisher = it },
            label = { Text("Éditeur") },
            placeholder = { Text("Nintendo / Capcom") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = formState.barcode,
            onValueChange = { formState.barcode = it },
            label = { Text("Code-barres / EAN") },
            placeholder = { Text("045496...") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
    }
}
