package com.example.ui.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameItem
import com.example.data.model.PlayStatus
import com.example.data.preferences.CollectionViewMode
import com.example.data.preferences.CollectionViewPreferencesManager
import com.example.ui.SortOrder
import com.example.ui.UiState
import com.example.ui.components.CollectionAdvancedFiltersSheet
import com.example.ui.components.ConsoleFilterBottomSheet
import com.example.ui.components.ConsoleFilterPillButton
import com.example.ui.components.ConsoleFilterSummary
import com.example.ui.components.ConsolePickerSheet
import com.example.ui.components.GameCard
import com.example.ui.components.GameGridCard
import com.example.ui.components.ShimmerGameGridPlaceholder
import com.example.ui.components.ShimmerGameListPlaceholder
import com.example.ui.components.rememberCollapsibleHeaderScrollState
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.FairCondition
import com.example.ui.theme.HardwareTeal
import com.example.util.QualityAuditCounts
import com.example.util.QualityAuditFilter
import com.example.util.SpecialStatusFilter

private val COMPLETENESS_FILTERS = listOf("Toutes", "CIB", "Loose", "Boîte sans notice", "Neuf scellé")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionTab(
    state: UiState<List<GameItem>>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedPlatform: String,
    onPlatformSelect: (String) -> Unit,
    selectedCompleteness: String,
    onCompletenessSelect: (String) -> Unit,
    sortOrder: SortOrder,
    onSortSelect: (SortOrder) -> Unit,
    onGameClick: (GameItem) -> Unit,
    onToggleWishlist: (GameItem) -> Unit,
    consoleSummary: ConsoleFilterSummary? = null,
    onImportClick: () -> Unit = {},
    isSelectionMode: Boolean = false,
    selectedGameIds: Set<String> = emptySet(),
    onToggleSelectionMode: () -> Unit = {},
    onToggleGameSelection: (String) -> Unit = {},
    onSelectAll: (List<String>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onBatchChangePlatform: (String) -> Unit = {},
    selectedPlayStatus: PlayStatus? = null,
    onPlayStatusSelect: (PlayStatus?) -> Unit = {},
    selectedSpecialFilter: SpecialStatusFilter = SpecialStatusFilter.ACTIVE,
    onSpecialFilterSelect: (SpecialStatusFilter) -> Unit = {},
    selectedQualityAuditFilter: QualityAuditFilter? = null,
    onQualityAuditFilterSelect: (QualityAuditFilter?) -> Unit = {},
    qualityAuditCounts: QualityAuditCounts = QualityAuditCounts(),
    onResetAdvancedFilters: () -> Unit = {},
    onMarkGameReturned: (GameItem) -> Unit = {},
    loanedCount: Int = 0,
    forSaleCount: Int = 0,
    soldCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewPrefs = remember(context) { CollectionViewPreferencesManager(context) }
    var viewMode by remember(viewPrefs) { mutableStateOf(viewPrefs.getViewMode()) }
    var isSortMenuOpen by remember { mutableStateOf(false) }
    var isConsoleFilterSheetOpen by remember { mutableStateOf(false) }
    var isAdvancedFiltersSheetOpen by remember { mutableStateOf(false) }
    var isBatchConsolePickerOpen by remember { mutableStateOf(false) }

    val activeAdvancedFilterCount = (if (selectedPlayStatus != null) 1 else 0) +
        (if (selectedSpecialFilter != SpecialStatusFilter.ACTIVE) 1 else 0) +
        (if (selectedQualityAuditFilter != null) 1 else 0)

    val effectiveConsoleSummary = consoleSummary ?: remember(state, selectedCompleteness) {
        if (state is UiState.Success) {
            ConsoleFilterSummary.fromGames(state.data, selectedCompleteness)
        } else {
            ConsoleFilterSummary()
        }
    }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val isGridMode = viewMode == CollectionViewMode.GRID
    val headerScrollState = rememberCollapsibleHeaderScrollState(
        listState = listState,
        gridState = gridState,
        isGridActive = isGridMode
    )
    val isListEmpty = state !is UiState.Success || state.data.isEmpty()

    LaunchedEffect(isListEmpty) {
        if (isListEmpty) {
            headerScrollState.showHeader()
        }
    }

    val showHeaderRows = headerScrollState.isHeaderVisible || isListEmpty

    Column(modifier = modifier.fillMaxSize()) {
        // Search & Sort Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Rechercher dans la collection...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Recherche",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Effacer")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("collection_search_field"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Sort Menu Button
            Box {
                Surface(
                    onClick = { isSortMenuOpen = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 1.dp,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Trier la collection" }
                        .testTag("collection_sort_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = isSortMenuOpen,
                    onDismissRequest = { isSortMenuOpen = false }
                ) {
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = order.label,
                                    fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                    color = if (order == sortOrder) BrandPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                onSortSelect(order)
                                isSortMenuOpen = false
                            }
                        )
                    }
                }
            }
        }

        // Collapsible Filter Rows (hide when scrolling down, reappear when scrolling up)
        AnimatedVisibility(
            visible = showHeaderRows,
            enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(180))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Symmetrical Console Selector (flex-1) + Advanced Filters + View Mode Toggle (48dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConsoleFilterPillButton(
                        selectedPlatform = selectedPlatform,
                        summary = effectiveConsoleSummary,
                        onOpenSheet = { isConsoleFilterSheetOpen = true },
                        onClearFilter = { onPlatformSelect(ConsoleFilterSummary.ALL_PLATFORMS) },
                        accentColor = BrandPrimary,
                        activeContentColor = Color.White,
                        testTagPrefix = "collection",
                        fillWidth = true,
                        modifier = Modifier.weight(1f)
                    )

                    // Advanced Collector Filters Button (48dp touch target + active badge)
                    Box {
                        Surface(
                            onClick = { isAdvancedFiltersSheetOpen = true },
                            shape = RoundedCornerShape(12.dp),
                            color = if (activeAdvancedFilterCount > 0) BrandPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (activeAdvancedFilterCount > 0) BrandPrimary else MaterialTheme.colorScheme.outline
                            ),
                            shadowElevation = 1.dp,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .semantics { contentDescription = "Filtres avancés" }
                                .testTag("collection_advanced_filters_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = if (activeAdvancedFilterCount > 0) Color.White else BrandPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        if (activeAdvancedFilterCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$activeAdvancedFilterCount",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            val next = viewMode.toggled()
                            viewMode = next
                            viewPrefs.setViewMode(next)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shadowElevation = 1.dp,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = if (isGridMode) {
                                    "Passer en vue liste"
                                } else {
                                    "Passer en vue grille"
                                }
                            }
                            .testTag("collection_view_mode_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isGridMode) {
                                    Icons.AutoMirrored.Filled.ViewList
                                } else {
                                    Icons.Default.GridView
                                },
                                contentDescription = null,
                                tint = BrandPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Completeness filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    COMPLETENESS_FILTERS.forEach { comp ->
                        val isSelected = selectedCompleteness == comp
                        FilterChip(
                            selected = isSelected,
                            onClick = { onCompletenessSelect(comp) },
                            label = { Text(comp, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }

        // Active Advanced Filter Banner (always visible when an advanced filter is active)
        if (activeAdvancedFilterCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("active_advanced_filters_strip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedSpecialFilter != SpecialStatusFilter.ACTIVE) {
                        Surface(
                            color = BrandPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = selectedSpecialFilter.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    selectedPlayStatus?.let { playStatus ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Backlog : ${playStatus.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    selectedQualityAuditFilter?.let { qualityFilter ->
                        Surface(
                            color = FairCondition.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Audit : ${qualityFilter.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FairCondition,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onResetAdvancedFilters,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("btn_quick_reset_advanced_filters")
                ) {
                    Text(
                        text = "Réinitialiser",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandPrimary
                    )
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val gridColumns = when {
                        maxWidth >= 840.dp -> 4
                        maxWidth >= 600.dp -> 3
                        else -> 2
                    }
                    if (isGridMode) {
                        ShimmerGameGridPlaceholder(columns = gridColumns)
                    } else {
                        ShimmerGameListPlaceholder()
                    }
                }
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
                val games = state.data

                if (games.isEmpty()) {
                    EmptyCollectionState(
                        isFiltered = searchQuery.isNotBlank() ||
                            selectedPlatform != "Toutes" ||
                            selectedCompleteness != "Toutes" ||
                            activeAdvancedFilterCount > 0,
                        onImportClick = onImportClick
                    )
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(headerScrollState.nestedScrollConnection)
                    ) {
                        val gridColumns = when {
                            maxWidth >= 840.dp -> 4
                            maxWidth >= 600.dp -> 3
                            else -> 2
                        }

                        AnimatedContent(
                            targetState = isGridMode,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220)) +
                                    scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
                                    (fadeOut(animationSpec = tween(160)) +
                                        scaleOut(targetScale = 0.98f, animationSpec = tween(160)))
                            },
                            label = "collection_view_mode_transition"
                        ) { targetIsGrid ->
                            if (targetIsGrid) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(gridColumns),
                                    state = gridState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("collection_grid"),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 4.dp,
                                        bottom = if (isSelectionMode) 170.dp else 96.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    gridItems(
                                        items = games,
                                        key = { it.id.ifBlank { "${it.title}_${it.platform}_${it.completeness}" } }
                                    ) { game ->
                                        SwipeableLoanReturnWrapper(
                                            enabled = game.isLoaned && !isSelectionMode,
                                            compact = true,
                                            onMarkReturned = { onMarkGameReturned(game) }
                                        ) {
                                            GameGridCard(
                                                game = game,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        onToggleGameSelection(game.id)
                                                    } else {
                                                        onGameClick(game)
                                                    }
                                                },
                                                onToggleWishlist = { onToggleWishlist(game) },
                                                isSelectionMode = isSelectionMode,
                                                isSelected = selectedGameIds.contains(game.id),
                                                onSelectToggle = { onToggleGameSelection(game.id) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("collection_list"),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 4.dp,
                                        bottom = if (isSelectionMode) 170.dp else 96.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        games,
                                        key = { it.id.ifBlank { "${it.title}_${it.platform}_${it.completeness}" } }
                                    ) { game ->
                                        SwipeableLoanReturnWrapper(
                                            enabled = game.isLoaned && !isSelectionMode,
                                            compact = false,
                                            onMarkReturned = { onMarkGameReturned(game) }
                                        ) {
                                            GameCard(
                                                game = game,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        onToggleGameSelection(game.id)
                                                    } else {
                                                        onGameClick(game)
                                                    }
                                                },
                                                onToggleWishlist = { onToggleWishlist(game) },
                                                isSelectionMode = isSelectionMode,
                                                isSelected = selectedGameIds.contains(game.id),
                                                onSelectToggle = { onToggleGameSelection(game.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isSelectionMode) {
                            Card(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                                    .testTag("batch_selection_bar"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = BrandPrimary,
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = "${selectedGameIds.size}",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (selectedGameIds.size <= 1) "${selectedGameIds.size} jeu sélectionné" else "${selectedGameIds.size} jeux sélectionnés",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }

                                        val allVisibleSelected = remember(games, selectedGameIds) {
                                            games.isNotEmpty() && games.all { it.id in selectedGameIds }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = {
                                                    if (allVisibleSelected) {
                                                        onClearSelection()
                                                    } else {
                                                        onSelectAll(games.map { it.id })
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (allVisibleSelected) "Tout désél." else "Tout sélect.",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            IconButton(
                                                onClick = onToggleSelectionMode
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Fermer la sélection",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Button(
                                        onClick = { isBatchConsolePickerOpen = true },
                                        enabled = selectedGameIds.isNotEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("btn_batch_change_console"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BrandPrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SportsEsports,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Changer la console de jeux (${selectedGameIds.size})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isBatchConsolePickerOpen) {
        ConsolePickerSheet(
            selectedPlatformName = selectedPlatform,
            onDismiss = { isBatchConsolePickerOpen = false },
            onConsoleSelected = { console ->
                onBatchChangePlatform(console.name)
                isBatchConsolePickerOpen = false
            }
        )
    }

    if (isConsoleFilterSheetOpen) {
        ConsoleFilterBottomSheet(
            selectedPlatform = selectedPlatform,
            summary = effectiveConsoleSummary,
            activeCompletenessFilter = selectedCompleteness,
            onSelectPlatform = onPlatformSelect,
            onDismiss = { isConsoleFilterSheetOpen = false },
            accentColor = BrandPrimary
        )
    }

    if (isAdvancedFiltersSheetOpen) {
        CollectionAdvancedFiltersSheet(
            selectedPlayStatus = selectedPlayStatus,
            selectedSpecialFilter = selectedSpecialFilter,
            loanedCount = loanedCount,
            forSaleCount = forSaleCount,
            soldCount = soldCount,
            selectedQualityAuditFilter = selectedQualityAuditFilter,
            qualityAuditCounts = qualityAuditCounts,
            onSelectPlayStatus = onPlayStatusSelect,
            onSelectSpecialFilter = onSpecialFilterSelect,
            onSelectQualityAuditFilter = onQualityAuditFilterSelect,
            onReset = onResetAdvancedFilters,
            onDismiss = { isAdvancedFiltersSheetOpen = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableLoanReturnWrapper(
    enabled: Boolean,
    compact: Boolean,
    onMarkReturned: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        content()
        return
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                onMarkReturned()
            }
            // Keep card smoothly settled in place until Firestore updates (prevents stuck dismissed cards)
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(HardwareTeal)
                    .padding(horizontal = if (compact) 14.dp else 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AssignmentTurnedIn,
                        contentDescription = "Marquer comme rendu",
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 20.dp else 24.dp)
                    )
                    Text(
                        text = "Rendu",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 13.sp else 15.sp
                    )
                }
            }
        },
        content = { content() }
    )
}

@Composable
fun EmptyCollectionState(
    isFiltered: Boolean,
    onImportClick: () -> Unit = {}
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
            color = BrandPrimary.copy(alpha = 0.1f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = BrandPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isFiltered) "Aucun jeu ne correspond à vos filtres" else "Votre collection est encore vide",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isFiltered) "Essayez d'effacer la recherche ou de changer de plateforme." else "Commencez à ajouter vos jeux physiques avec le bouton + ou importez un fichier existant !",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        if (!isFiltered) {
            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onImportClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_collection_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importer CSV")
                }
            }
        }
    }
}
