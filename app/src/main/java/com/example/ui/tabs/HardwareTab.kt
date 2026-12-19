package com.example.ui.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem
import com.example.ui.UiState
import com.example.ui.components.ShimmerGameListPlaceholder
import com.example.ui.components.hardware.HardwareCard
import com.example.ui.components.hardware.hardwareCategoryIcon
import com.example.ui.components.rememberCollapsibleHeaderScrollState
import com.example.ui.theme.HardwareTeal
import com.example.ui.theme.HardwareTealLight
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun HardwareTab(
    state: UiState<List<HardwareItem>>,
    allHardware: List<HardwareItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: HardwareCategory?,
    onCategorySelect: (HardwareCategory?) -> Unit,
    onHardwareClick: (HardwareItem) -> Unit,
    onAddHardwareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val tealAccent = if (isDark) HardwareTealLight else HardwareTeal
    val listState = rememberLazyListState()
    val headerScrollState = rememberCollapsibleHeaderScrollState(listState = listState)
    val isListEmpty = state !is UiState.Success || state.data.isEmpty()

    LaunchedEffect(isListEmpty) {
        if (isListEmpty) {
            headerScrollState.showHeader()
        }
    }

    val showHeaderRows = headerScrollState.isHeaderVisible || isListEmpty

    val totalCount = allHardware.size
    val consolesCount = allHardware.count { it.resolvedCategory == HardwareCategory.CONSOLE }
    val controllersCount = allHardware.count { it.resolvedCategory == HardwareCategory.CONTROLLER }
    val accessoriesCount = allHardware.count { it.resolvedCategory == HardwareCategory.ACCESSORY }

    Column(modifier = modifier.fillMaxSize()) {
        // Instant Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Rechercher console, série, mod...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Recherche matériel",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Effacer la recherche")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("hardware_search_field"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = tealAccent
                ),
                singleLine = true
            )
        }

        // Collapsible Category Filter Row with dynamic counters
        AnimatedVisibility(
            visible = showHeaderRows,
            enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(180))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onCategorySelect(null) },
                    label = { Text("Tout ($totalCount)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HardwareTeal,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("hardware_filter_all")
                )

                HardwareCategory.entries.forEach { cat ->
                    val count = when (cat) {
                        HardwareCategory.CONSOLE -> consolesCount
                        HardwareCategory.CONTROLLER -> controllersCount
                        HardwareCategory.ACCESSORY -> accessoriesCount
                    }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onCategorySelect(cat) },
                        leadingIcon = {
                            Icon(
                                imageVector = hardwareCategoryIcon(cat),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "${cat.pluralLabel} ($count)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HardwareTeal,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("hardware_filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                ShimmerGameListPlaceholder(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 14.sp
                    )
                }
            }
            is UiState.Success -> {
                val items = state.data
                if (items.isEmpty()) {
                    EmptyHardwareState(
                        isFiltered = searchQuery.isNotBlank() || selectedCategory != null,
                        tealAccent = tealAccent,
                        onAddHardwareClick = onAddHardwareClick
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(headerScrollState.nestedScrollConnection)
                            .testTag("hardware_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = items,
                            key = { it.id.ifBlank { "${it.name}_${it.serialNumber}_${it.addedAt}" } }
                        ) { hardware ->
                            HardwareCard(
                                item = hardware,
                                onClick = { onHardwareClick(hardware) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHardwareState(
    isFiltered: Boolean,
    tealAccent: Color,
    onAddHardwareClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = HardwareTeal.copy(alpha = 0.14f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.DevicesOther,
                    contentDescription = null,
                    tint = tealAccent,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isFiltered) {
                "Aucun matériel ne correspond à vos filtres"
            } else {
                "Votre inventaire matériel est vide"
            },
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isFiltered) {
                "Essayez de modifier votre recherche ou de changer de catégorie."
            } else {
                "Cataloguez vos consoles, manettes et accessoires avec leurs numéros de série, modifications et cotes."
            },
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        if (!isFiltered) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAddHardwareClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HardwareTeal,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_hardware_add_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ajouter un matériel", fontWeight = FontWeight.Bold)
            }
        }
    }
}
