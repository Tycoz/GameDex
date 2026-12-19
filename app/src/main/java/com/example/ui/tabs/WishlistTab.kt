package com.example.ui.tabs

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.data.model.GameItem
import com.example.data.model.detectedDeal
import com.example.data.model.maxTargetPrice
import com.example.ui.UiState
import com.example.ui.components.ConsoleFilterBottomSheet
import com.example.ui.components.ConsoleFilterPillButton
import com.example.ui.components.ConsoleFilterSummary
import com.example.ui.components.ShimmerGameListPlaceholder
import com.example.ui.components.WishlistCoverQuickEditSheet
import com.example.ui.components.WishlistGameCard
import com.example.ui.components.WishlistMaxPriceDialog
import com.example.ui.components.exporting.WishlistShareDialog
import com.example.ui.components.rememberCollapsibleHeaderScrollState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.DealTealDarkSubtext
import com.example.ui.theme.DealTealDarkText
import com.example.ui.theme.DealTealLightSubtext
import com.example.ui.theme.DealTealLightText
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistTab(
    state: UiState<List<GameItem>>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedPlatform: String,
    onPlatformSelect: (String) -> Unit,
    onGameClick: (GameItem) -> Unit,
    onToggleWishlist: (GameItem) -> Unit,
    onUpdateMaxPrice: (GameItem, Double, Boolean) -> Unit = { _, _, _ -> },
    onEditGame: (GameItem) -> Unit = onGameClick,
    onAcquireWithEdit: (GameItem) -> Unit = { game -> onEditGame(game.copy(isWishlist = false)) },
    onUpdateGameCover: (GameItem, String) -> Unit = { _, _ -> },
    consoleSummary: ConsoleFilterSummary? = null,
    modifier: Modifier = Modifier
) {
    var isConsoleFilterSheetOpen by remember { mutableStateOf(false) }
    var gameForPriceEdit by remember { mutableStateOf<GameItem?>(null) }
    var gameForCoverEdit by remember { mutableStateOf<GameItem?>(null) }
    var gameForAcquireConfirm by remember { mutableStateOf<GameItem?>(null) }
    var showWishlistShareDialog by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val dealPrimaryTextColor = if (isDark) DealTealDarkText else DealTealLightText
    val dealSecondaryTextColor = if (isDark) DealTealDarkSubtext else DealTealLightSubtext
    val context = LocalContext.current

    val effectiveConsoleSummary = consoleSummary ?: remember(state) {
        if (state is UiState.Success) {
            ConsoleFilterSummary.fromGames(state.data)
        } else {
            ConsoleFilterSummary()
        }
    }

    val listState = rememberLazyListState()
    val headerScrollState = rememberCollapsibleHeaderScrollState(listState)
    val isListEmpty = state !is UiState.Success || state.data.isEmpty()

    LaunchedEffect(isListEmpty) {
        if (isListEmpty) {
            headerScrollState.showHeader()
        }
    }

    val showHeaderRows = headerScrollState.isHeaderVisible || isListEmpty

    Column(modifier = modifier.fillMaxSize()) {
        // Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Rechercher dans la wishlist...", fontSize = 13.sp) },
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
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("wishlist_search_field"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                singleLine = true
            )
        }

        // Collapsible Console Filter Row (aligned 100% with search bar above and summary banner below)
        AnimatedVisibility(
            visible = showHeaderRows,
            enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(180))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleFilterPillButton(
                    selectedPlatform = selectedPlatform,
                    summary = effectiveConsoleSummary,
                    onOpenSheet = { isConsoleFilterSheetOpen = true },
                    onClearFilter = { onPlatformSelect(ConsoleFilterSummary.ALL_PLATFORMS) },
                    accentColor = BrandPrimary,
                    activeContentColor = Color.White,
                    testTagPrefix = "wishlist",
                    fillWidth = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(text = state.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val games = state.data
                val totalCostEstimate = remember(games) { games.sumOf { it.estimatedValue } }
                val detectedDeals = remember(games) { games.filter { it.detectedDeal != null } }

                AnimatedVisibility(
                    visible = showHeaderRows,
                    enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
                    exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(180))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Wishlist Budget Banner
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("wishlist_budget_banner"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Résumé des recherches",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AmberGold
                                        )
                                        Text(
                                            text = if (games.size <= 1) "${games.size} jeu recherché" else "${games.size} jeux recherchés",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Budget estimé",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = String.format(Locale.FRANCE, "%.2f €", totalCostEstimate),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = AmberGold
                                        )
                                    }
                                }

                                if (games.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FilledTonalButton(
                                        onClick = { showWishlistShareDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("wishlist_share_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = AmberGold.copy(alpha = 0.14f),
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            tint = AmberGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Partager ma Wishlist",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        if (detectedDeals.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("wishlist_deals_banner"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF09B1BA).copy(alpha = 0.12f)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF09B1BA).copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.NotificationsActive,
                                                contentDescription = null,
                                                tint = dealPrimaryTextColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "🔥 ${detectedDeals.size} bonne(s) affaire(s) sous votre prix max !",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = dealPrimaryTextColor
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    detectedDeals.take(3).forEach { gameWithDeal ->
                                        val deal = gameWithDeal.detectedDeal ?: return@forEach
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${gameWithDeal.title} (${gameWithDeal.platform})",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = String.format(
                                                        Locale.FRANCE,
                                                        "Trouvé à %.2f € sur %s (votre max: %.2f €)",
                                                        deal.price,
                                                        deal.platform,
                                                        gameWithDeal.maxTargetPrice
                                                    ),
                                                    fontSize = 11.sp,
                                                    color = dealSecondaryTextColor
                                                )
                                            }
                                            if (deal.url.startsWith("https://", ignoreCase = true) || deal.url.startsWith("http://", ignoreCase = true)) {
                                                Surface(
                                                    onClick = {
                                                        try {
                                                            val intent = Intent(Intent.ACTION_VIEW, deal.url.toUri()).apply {
                                                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                            }
                                                            context.startActivity(intent)
                                                        } catch (_: Exception) {
                                                            Toast.makeText(context, "Impossible d'ouvrir l'annonce.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (deal.platform == "Vinted") Color(0xFF09B1BA) else Color(0xFF0064D2)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.OpenInBrowser,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Voir", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (games.isEmpty()) {
                    EmptyWishlistState()
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(headerScrollState.nestedScrollConnection)
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("wishlist_list"),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(games, key = { it.id.ifBlank { "${it.title}_${it.platform}_${it.completeness}" } }) { game ->
                                SwipeableWishlistAcquireWrapper(
                                    onSwipeAcquire = { gameForAcquireConfirm = game }
                                ) {
                                    WishlistGameCard(
                                        game = game,
                                        onClick = { onGameClick(game) },
                                        onToggleWishlist = { onToggleWishlist(game) },
                                        onEditMaxPrice = { gameForPriceEdit = game },
                                        onEditCover = { gameForCoverEdit = game }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isConsoleFilterSheetOpen) {
        ConsoleFilterBottomSheet(
            selectedPlatform = selectedPlatform,
            summary = effectiveConsoleSummary,
            onSelectPlatform = onPlatformSelect,
            onDismiss = { isConsoleFilterSheetOpen = false },
            accentColor = BrandPrimary
        )
    }

    if (showWishlistShareDialog && state is UiState.Success) {
        WishlistShareDialog(
            wishlistGames = state.data,
            onDismiss = { showWishlistShareDialog = false }
        )
    }

    gameForPriceEdit?.let { targetGame ->
        WishlistMaxPriceDialog(
            game = targetGame,
            onDismiss = { gameForPriceEdit = null },
            onSave = { newMaxPrice, alertEnabled ->
                onUpdateMaxPrice(targetGame, newMaxPrice, alertEnabled)
                gameForPriceEdit = null
            }
        )
    }

    gameForCoverEdit?.let { targetGame ->
        WishlistCoverQuickEditSheet(
            game = targetGame,
            onDismiss = { gameForCoverEdit = null },
            onCoverUpdated = { newCoverUrl ->
                onUpdateGameCover(targetGame, newCoverUrl)
            },
            onOpenGameDetail = { onGameClick(targetGame) },
            onOpenEditForm = { onEditGame(targetGame) }
        )
    }

    gameForAcquireConfirm?.let { targetGame ->
        AlertDialog(
            onDismissRequest = { gameForAcquireConfirm = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldMint
                )
            },
            title = {
                Text(
                    text = "Acquérir ce jeu ?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Transférer « ${targetGame.title} » (${targetGame.platform}) de votre Wishlist vers votre Collection ? Vous pouvez aussi compléter le prix d'achat et l'état avant d'enregistrer."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        gameForAcquireConfirm = null
                        onToggleWishlist(targetGame)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
                    modifier = Modifier.testTag("btn_confirm_acquire_wishlist")
                ) {
                    Text("Acquérir", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { gameForAcquireConfirm = null },
                        modifier = Modifier.testTag("btn_cancel_acquire_wishlist")
                    ) {
                        Text("Annuler")
                    }
                    TextButton(
                        onClick = {
                            gameForAcquireConfirm = null
                            onAcquireWithEdit(targetGame)
                        },
                        modifier = Modifier.testTag("btn_edit_acquire_wishlist")
                    ) {
                        Text("Compléter")
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableWishlistAcquireWrapper(
    onSwipeAcquire: () -> Unit,
    content: @Composable () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                onSwipeAcquire()
            }
            // Return false so the card safely returns to rest if user cancels the confirmation dialog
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
                    .background(EmeraldMint)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Acquérir",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Acquérir",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        },
        content = { content() }
    )
}

@Composable
private fun EmptyWishlistState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AmberGold.copy(alpha = 0.15f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Votre Wishlist est vide",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Ajoutez les pépites rétro et modernes que vous recherchez pour suivre leur cote et préparer vos prochains achats en brocante ou salon !",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
