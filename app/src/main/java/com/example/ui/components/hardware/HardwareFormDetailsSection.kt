package com.example.ui.components.hardware

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HardwareItem
import com.example.ui.theme.HardwareTeal

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HardwareFormDetailsSection(
    formState: HardwareFormState
) {
    Text(
        text = "Complétude",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            CompletenessCheckboxRow(
                label = "Boîte d'origine",
                checked = formState.hasBox,
                onCheckedChange = { formState.hasBox = it },
                tag = "hardware_check_box"
            )
            CompletenessCheckboxRow(
                label = "Notice / Documentation",
                checked = formState.hasManual,
                onCheckedChange = { formState.hasManual = it },
                tag = "hardware_check_manual"
            )
            CompletenessCheckboxRow(
                label = "Câbles / Alimentation d'origine",
                checked = formState.hasOriginalCables,
                onCheckedChange = { formState.hasOriginalCables = it },
                tag = "hardware_check_cables"
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = "État physique",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HardwareItem.CONDITION_OPTIONS.forEach { option ->
            FilterChip(
                selected = formState.condition.equals(option, ignoreCase = true),
                onClick = { formState.condition = option },
                label = { Text(option, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HardwareTeal,
                    selectedLabelColor = Color.White
                )
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        text = "Région",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HardwareItem.REGION_OPTIONS.forEach { reg ->
            FilterChip(
                selected = formState.region.equals(reg, ignoreCase = true),
                onClick = { formState.region = reg },
                label = { Text(reg, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HardwareTeal,
                    selectedLabelColor = Color.White
                )
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    HardwareFormValuationSection(formState = formState)
}

@Composable
private fun CompletenessCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = HardwareTeal)
        )
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
