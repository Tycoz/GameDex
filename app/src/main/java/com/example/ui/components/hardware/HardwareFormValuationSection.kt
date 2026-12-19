package com.example.ui.components.hardware

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CollectorMetadataSuggestions
import com.example.ui.theme.HardwareTeal
import com.example.ui.theme.HardwareTealLight
import com.example.ui.theme.LocalIsDarkTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HardwareFormValuationSection(
    formState: HardwareFormState
) {
    val isDark = LocalIsDarkTheme.current
    val tealAccent = if (isDark) HardwareTealLight else HardwareTeal

    // Serial Number & Modifications
    OutlinedTextField(
        value = formState.serialNumber,
        onValueChange = { formState.serialNumber = it },
        label = { Text("Numéro de série (Assurance / Garantie)") },
        placeholder = { Text("ex. XAJ70012345678") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.QrCode2,
                contentDescription = null,
                tint = tealAccent,
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hardware_input_serial"),
        shape = RoundedCornerShape(12.dp),
        singleLine = true
    )

    Spacer(modifier = Modifier.height(10.dp))

    OutlinedTextField(
        value = formState.modifications,
        onValueChange = { formState.modifications = it },
        label = { Text("Modifications matérielles / logicielles") },
        placeholder = { Text("ex. Écran IPS, HDMI mod, ODE, CFW ARK-4...") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = null,
                tint = tealAccent,
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hardware_input_modifications"),
        shape = RoundedCornerShape(12.dp),
        minLines = 2,
        maxLines = 4
    )

    Spacer(modifier = Modifier.height(14.dp))

    // Valuation Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = formState.purchasePriceText,
            onValueChange = { formState.purchasePriceText = it },
            label = { Text("Prix d'achat (€)") },
            placeholder = { Text("150.00") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .weight(1f)
                .testTag("hardware_input_purchase_price"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = formState.estimatedValueText,
            onValueChange = { formState.estimatedValueText = it },
            label = { Text("Cote estimée (€)") },
            placeholder = { Text("220.00") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .weight(1f)
                .testTag("hardware_input_estimated_value"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Purchase Date Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = formState.purchaseDate,
            onValueChange = { formState.purchaseDate = it },
            label = { Text("Date d'achat (JJ/MM/AAAA)") },
            modifier = Modifier
                .weight(1f)
                .testTag("hardware_input_purchase_date"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
        OutlinedButton(
            onClick = { formState.setPurchaseDateToday() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("hardware_btn_date_today")
        ) {
            Icon(
                imageVector = Icons.Default.Today,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Aujourd'hui", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Provenance + Suggestions
    OutlinedTextField(
        value = formState.provenance,
        onValueChange = { formState.provenance = it },
        label = { Text("Provenance (ex. Brocante, Vinted, Boutique)") },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hardware_input_provenance"),
        shape = RoundedCornerShape(12.dp),
        singleLine = true
    )
    Spacer(modifier = Modifier.height(4.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        CollectorMetadataSuggestions.PROVENANCE_SUGGESTIONS.forEach { suggestion ->
            SuggestionChip(
                onClick = { formState.provenance = suggestion },
                label = { Text(suggestion, fontSize = 11.sp) }
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Storage Location + Suggestions
    OutlinedTextField(
        value = formState.storageLocation,
        onValueChange = { formState.storageLocation = it },
        label = { Text("Emplacement de rangement") },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hardware_input_storage"),
        shape = RoundedCornerShape(12.dp),
        singleLine = true
    )
    Spacer(modifier = Modifier.height(4.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        CollectorMetadataSuggestions.STORAGE_LOCATION_SUGGESTIONS.forEach { suggestion ->
            SuggestionChip(
                onClick = { formState.storageLocation = suggestion },
                label = { Text(suggestion, fontSize = 11.sp) }
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Notes
    OutlinedTextField(
        value = formState.notes,
        onValueChange = { formState.notes = it },
        label = { Text("Notes personnelles") },
        placeholder = { Text("Remarques sur l'état, pile interne, facture...") },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hardware_input_notes"),
        shape = RoundedCornerShape(12.dp),
        minLines = 2,
        maxLines = 5
    )
}
