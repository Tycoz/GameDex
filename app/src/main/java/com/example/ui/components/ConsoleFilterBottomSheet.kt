package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameItem
import com.example.ui.theme.BrandPrimary

/**
 * Aggregated count of games for a single console present in the user's collection/wishlist.
 */
data class ConsoleCount(
    val name: String,
    val count: Int
)

/**
 * Precomputed summary of available consoles and their dynamic game counts
 * (already intersected with any active completeness filter, but not restricted by selectedPlatform).
 */
data class ConsoleFilterSummary(
    val totalCount: Int = 0,
    val consoleCounts: List<ConsoleCount> = emptyList()
) {
    fun countFor(platform: String): Int {
        if (platform == ALL_PLATFORMS) return totalCount
        return consoleCounts.firstOrNull { it.name.equals(platform, ignoreCase = true) }?.count ?: 0
    }

    companion object {
        const val ALL_PLATFORMS = "Toutes"

        fun fromGames(
            games: List<GameItem>,
            completenessFilter: String = ALL_PLATFORMS
        ): ConsoleFilterSummary {
            val hasCompleteness = completenessFilter != ALL_PLATFORMS
            val matching = if (hasCompleteness) {
                games.filter { it.completeness.equals(completenessFilter, ignoreCase = true) }
            } else {
                games
            }

            val grouped = linkedMapOf<String, Pair<String, Int>>()
            for (game in matching) {
                val trimmed = game.platform.trim()
                if (trimmed.isEmpty()) continue
                val key = trimmed.lowercase()
                val existing = grouped[key]
                if (existing == null) {
                    grouped[key] = trimmed to 1
                } else {
                    grouped[key] = existing.first to (existing.second + 1)
                }
            }

            val sortedConsoles = grouped.values
                .map { (name, count) -> ConsoleCount(name = name, count = count) }
                .sortedWith(
                    compareByDescending<ConsoleCount> { it.count }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                )

            return ConsoleFilterSummary(
                totalCount = matching.size,
                consoleCounts = sortedConsoles
            )
        }
    }
}

/**
 * Single pill trigger button replacing the horizontal console chips bar.
 * - Default state: surface background, subtle outline border, gamepad icon, "Toutes les consoles (X)", down chevron.
 * - Active state: primary accent background, white text, "[Console] (Y)", and 1-tap reset "✕" button.
 */
@Composable
fun ConsoleFilterPillButton(
    selectedPlatform: String,
    summary: ConsoleFilterSummary,
    onOpenSheet: () -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = BrandPrimary,
    activeContentColor: Color = Color.White,
    testTagPrefix: String = "collection",
    fillWidth: Boolean = false
) {
    val isActive = selectedPlatform != ConsoleFilterSummary.ALL_PLATFORMS
    val count = summary.countFor(selectedPlatform)
    val labelText = if (isActive) {
        "$selectedPlatform ($count)"
    } else {
        "Toutes les consoles ($count)"
    }

    val containerColor = if (isActive) accentColor else MaterialTheme.colorScheme.surface
    val contentColor = if (isActive) activeContentColor else MaterialTheme.colorScheme.onSurface
    val borderStroke = if (isActive) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }

    Surface(
        onClick = onOpenSheet,
        shape = CircleShape,
        color = containerColor,
        border = borderStroke,
        shadowElevation = if (isActive) 2.dp else 1.dp,
        tonalElevation = if (isActive) 0.dp else 1.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("${testTagPrefix}_console_filter_button")
    ) {
        Row(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(
                    start = 14.dp,
                    end = if (isActive) 2.dp else 12.dp
                ),
            horizontalArrangement = if (fillWidth) Arrangement.SpaceBetween else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = fillWidth)
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = if (isActive) activeContentColor else accentColor,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = labelText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(if (isActive) 2.dp else 6.dp))

            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Réinitialiser le filtre console",
                            onClick = onClearFilter
                        )
                        .semantics {
                            contentDescription = "Réinitialiser le filtre console"
                        }
                        .testTag("${testTagPrefix}_clear_console_filter"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(activeContentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = activeContentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Ouvrir le filtre des consoles",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Bottom Sheet modal allowing the user to filter their collection/wishlist by console.
 * Shows "Toutes les consoles" first, followed by each console present with its dynamic game count.
 * Displays a quick search bar automatically when more than 6 consoles are present.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleFilterBottomSheet(
    selectedPlatform: String,
    summary: ConsoleFilterSummary,
    activeCompletenessFilter: String? = null,
    onSelectPlatform: (String) -> Unit,
    onDismiss: () -> Unit,
    accentColor: Color = BrandPrimary
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val showQuickSearch = summary.consoleCounts.size > 6

    val filteredConsoles = remember(summary.consoleCounts, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            summary.consoleCounts
        } else {
            summary.consoleCounts.filter { it.name.contains(q, ignoreCase = true) }
        }
    }

    val showAllOption = remember(searchQuery) {
        val q = searchQuery.trim()
        q.isEmpty() || "toutes les consoles".contains(q, ignoreCase = true)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .testTag("console_filter_bottom_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Filtrer par console",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!activeCompletenessFilter.isNullOrBlank() &&
                        activeCompletenessFilter != ConsoleFilterSummary.ALL_PLATFORMS
                    ) {
                        Text(
                            text = "Compteurs pour l'état : $activeCompletenessFilter",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("console_filter_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fermer le filtre des consoles",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick search field when more than 6 consoles are present
            if (showQuickSearch) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text("Rechercher une console...", fontSize = 13.sp)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Effacer la recherche",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("console_filter_search_field")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .testTag("console_filter_options_list"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showAllOption) {
                    item(key = "all_consoles_option") {
                        val isAllSelected = selectedPlatform == ConsoleFilterSummary.ALL_PLATFORMS
                        ConsoleFilterOptionRow(
                            label = "Toutes les consoles",
                            count = summary.totalCount,
                            isSelected = isAllSelected,
                            dotColor = accentColor,
                            accentColor = accentColor,
                            isAllRow = true,
                            onClick = {
                                onSelectPlatform(ConsoleFilterSummary.ALL_PLATFORMS)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("console_filter_option_all")
                        )
                    }
                }

                if (filteredConsoles.isEmpty() && searchQuery.isNotBlank()) {
                    item(key = "no_console_match") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Aucune console ne correspond à \"$searchQuery\"",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredConsoles,
                        key = { it.name.lowercase() }
                    ) { console ->
                        val isSelected = selectedPlatform.equals(console.name, ignoreCase = true)
                        val platformColor = remember(console.name) { getPlatformColor(console.name) }
                        ConsoleFilterOptionRow(
                            label = console.name,
                            count = console.count,
                            isSelected = isSelected,
                            dotColor = platformColor,
                            accentColor = accentColor,
                            isAllRow = false,
                            onClick = {
                                onSelectPlatform(console.name)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("console_filter_option_${console.name}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleFilterOptionRow(
    label: String,
    count: Int,
    isSelected: Boolean,
    dotColor: Color,
    accentColor: Color,
    isAllRow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rowBg = if (isSelected) {
        accentColor.copy(alpha = 0.12f)
    } else {
        Color.Transparent
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (isAllRow) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected || isAllRow) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) {
                        accentColor
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = count.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }

                if (isSelected) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Sélectionné",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
