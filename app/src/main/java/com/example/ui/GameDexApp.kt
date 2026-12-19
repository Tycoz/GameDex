package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.GameItem
import com.example.data.theme.AppThemeMode
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.notification.PriceChartingNotificationHelper
import com.example.ui.components.ExportCollectionSheet
import com.example.ui.components.GameDetailSheet
import com.example.ui.components.GameFormDialog
import com.example.ui.components.GameScraperSheet
import com.example.ui.components.ImportCollectionSheet
import com.example.ui.components.QrScanDialog
import com.example.ui.components.ScanMode
import com.example.ui.components.ThemeModeMenuSelector
import com.example.ui.components.hardware.HardwareDetailSheet
import com.example.ui.components.hardware.HardwareFormDialog
import com.example.util.AppShortcutAction
import com.example.worker.MonthlyPriceUpdateScheduler
import com.example.ui.tabs.CollectionTab
import com.example.ui.tabs.HardwareTab
import com.example.ui.tabs.StatsTab
import com.example.ui.tabs.WishlistTab
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.HardwareTeal
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDexApp(
    viewModel: GameDexViewModel,
    hardwareViewModel: HardwareViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    useAmoledBlack: Boolean = false,
    onUseAmoledBlackChange: (Boolean) -> Unit = {},
    useDynamicColors: Boolean = false,
    onUseDynamicColorsChange: (Boolean) -> Unit = {},
    pendingShortcutAction: AppShortcutAction? = null,
    onConsumeShortcutAction: () -> Unit = {}
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val collectionState by viewModel.filteredCollection.collectAsStateWithLifecycle()
    val wishlistState by viewModel.filteredWishlist.collectAsStateWithLifecycle()
    val collectionConsoleSummary by viewModel.collectionConsoleSummary.collectAsStateWithLifecycle()
    val wishlistConsoleSummary by viewModel.wishlistConsoleSummary.collectAsStateWithLifecycle()
    val allGamesForStats by viewModel.allGamesForStats.collectAsStateWithLifecycle()
    val valuationSnapshots by viewModel.valuationSnapshots.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedPlatform by viewModel.selectedPlatform.collectAsStateWithLifecycle()
    val selectedCompleteness by viewModel.selectedCompleteness.collectAsStateWithLifecycle()
    val selectedPlayStatus by viewModel.selectedPlayStatus.collectAsStateWithLifecycle()
    val selectedSpecialFilter by viewModel.selectedSpecialFilter.collectAsStateWithLifecycle()
    val selectedQualityAuditFilter by viewModel.selectedQualityAuditFilter.collectAsStateWithLifecycle()
    val qualityAuditCounts by viewModel.qualityAuditCounts.collectAsStateWithLifecycle()
    val loanedGamesCount by viewModel.loanedGamesCount.collectAsStateWithLifecycle()
    val forSaleGamesCount by viewModel.forSaleGamesCount.collectAsStateWithLifecycle()
    val soldGamesCount by viewModel.soldGamesCount.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()

    val selectedGameForDetail by viewModel.selectedGameForDetail.collectAsStateWithLifecycle()
    val gameForEditing by viewModel.gameForEditing.collectAsStateWithLifecycle()
    val isFormOpen by viewModel.isFormDialogOpen.collectAsStateWithLifecycle()
    val messageEvent by viewModel.messageEvent.collectAsStateWithLifecycle()
    val snackbarEvent by viewModel.snackbarEvent.collectAsStateWithLifecycle()
    val isPriceUpdating by viewModel.isPriceUpdating.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedGameIds by viewModel.selectedGameIds.collectAsStateWithLifecycle()

    val hardwareState by hardwareViewModel.filteredHardware.collectAsStateWithLifecycle()
    val allHardware by hardwareViewModel.allHardware.collectAsStateWithLifecycle()
    val hardwareSearchQuery by hardwareViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedHardwareCategory by hardwareViewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedHardwareForDetail by hardwareViewModel.selectedHardwareForDetail.collectAsStateWithLifecycle()
    val hardwareForEditing by hardwareViewModel.hardwareForEditing.collectAsStateWithLifecycle()
    val isHardwareFormOpen by hardwareViewModel.isHardwareFormOpen.collectAsStateWithLifecycle()
    val hardwareMessageEvent by hardwareViewModel.messageEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var userMenuExpanded by remember { mutableStateOf(false) }
    var isGlobalQrScanOpen by remember { mutableStateOf(false) }
    var scannerInitialMode by remember { mutableStateOf(ScanMode.BARCODE_OFFLINE) }
    var isExportSheetOpen by remember { mutableStateOf(false) }
    var isImportSheetOpen by remember { mutableStateOf(false) }
    var isScraperSheetOpen by remember { mutableStateOf(false) }
    var scraperInitialQuery by remember { mutableStateOf("") }

    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled */ }

    LaunchedEffect(Unit) {
        PriceChartingNotificationHelper.createNotificationChannel(context)
        MonthlyPriceUpdateScheduler.scheduleMonthlyPriceUpdate(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Handle consumable Android App Shortcut actions once authenticated
    LaunchedEffect(pendingShortcutAction) {
        when (pendingShortcutAction) {
            AppShortcutAction.SCAN_GAME -> {
                scannerInitialMode = ScanMode.BARCODE_OFFLINE
                isGlobalQrScanOpen = true
                onConsumeShortcutAction()
            }
            AppShortcutAction.ADD_WISHLIST -> {
                viewModel.setTab(2)
                viewModel.openNewGameForm(GameItem(isWishlist = true))
                onConsumeShortcutAction()
            }
            null -> Unit
        }
    }

    val currentUser = remember { runCatching { Firebase.auth.currentUser }.getOrNull() }
    val userDisplayName = currentUser?.displayName ?: currentUser?.email ?: "Collectionneur"
    val userInitial = userDisplayName.firstOrNull()?.uppercase() ?: "G"

    LaunchedEffect(messageEvent) {
        messageEvent?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(snackbarEvent) {
        snackbarEvent?.let { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                withDismissAction = event.actionLabel != null,
                duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onAction?.invoke()
            }
            viewModel.clearSnackbarEvent()
        }
    }

    LaunchedEffect(hardwareMessageEvent) {
        hardwareMessageEvent?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            hardwareViewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "GameDex",
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BrandPrimary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = "Logo",
                            tint = BrandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scannerInitialMode = ScanMode.BARCODE_OFFLINE
                            isGlobalQrScanOpen = true
                        },
                        modifier = Modifier.testTag("topbar_qr_scan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Scanner un code-barres ou une jaquette",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = {
                            scraperInitialQuery = ""
                            isScraperSheetOpen = true
                        },
                        modifier = Modifier.testTag("topbar_scraper_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = "Scraper les infos et jaquette",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        IconButton(
                            onClick = { userMenuExpanded = true },
                            modifier = Modifier.testTag("user_profile_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = BrandPrimary,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = userInitial,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = userMenuExpanded,
                            onDismissRequest = { userMenuExpanded = false },
                            modifier = Modifier.widthIn(min = 268.dp, max = 304.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = userDisplayName,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {}
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            DropdownMenuItem(
                                text = {
                                    Text("Importer une collection")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    userMenuExpanded = false
                                    isImportSheetOpen = true
                                },
                                modifier = Modifier.testTag("menu_import_csv")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("Exporter / Sauvegarder")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    userMenuExpanded = false
                                    isExportSheetOpen = true
                                },
                                modifier = Modifier.testTag("menu_export_csv")
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ThemeModeMenuSelector(
                                themeMode = themeMode,
                                onSelectThemeMode = { selectedMode ->
                                    onThemeModeChange(selectedMode)
                                },
                                useAmoledBlack = useAmoledBlack,
                                onUseAmoledBlackChange = onUseAmoledBlackChange,
                                useDynamicColors = useDynamicColors,
                                onUseDynamicColorsChange = onUseDynamicColorsChange
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            DropdownMenuItem(
                                text = {
                                    Text("Se déconnecter", color = MaterialTheme.colorScheme.error)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    userMenuExpanded = false
                                    onSignOut()
                                },
                                modifier = Modifier.testTag("menu_sign_out")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { viewModel.setTab(0) },
                    icon = { Icon(Icons.Default.SportsEsports, contentDescription = "Collection") },
                    label = { Text("Collection") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = BrandPrimary
                    ),
                    modifier = Modifier.testTag("nav_collection")
                )

                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { viewModel.setTab(1) },
                    icon = { Icon(Icons.Rounded.DevicesOther, contentDescription = "Matériel") },
                    label = { Text("Matériel") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = HardwareTeal
                    ),
                    modifier = Modifier.testTag("nav_hardware")
                )

                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { viewModel.setTab(2) },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Wishlist") },
                    label = { Text("Wishlist") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        indicatorColor = AmberGold
                    ),
                    modifier = Modifier.testTag("nav_wishlist")
                )

                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { viewModel.setTab(3) },
                    icon = { Icon(Icons.Default.PieChart, contentDescription = "Statistiques") },
                    label = { Text("Stats") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = BrandPrimary
                    ),
                    modifier = Modifier.testTag("nav_stats")
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(visible = currentTab == 0 || currentTab == 1 || currentTab == 2) {
                val fabContainerColor = when (currentTab) {
                    1 -> HardwareTeal
                    2 -> AmberGold
                    else -> BrandPrimary
                }
                val fabContentColor = if (currentTab == 2) Color.Black else Color.White
                val fabDescription = when (currentTab) {
                    1 -> "Ajouter un matériel"
                    2 -> "Ajouter un jeu à la Wishlist"
                    else -> "Ajouter un jeu"
                }
                FloatingActionButton(
                    onClick = {
                        when (currentTab) {
                            1 -> hardwareViewModel.openNewHardwareForm()
                            2 -> viewModel.openNewGameForm(GameItem(isWishlist = true))
                            else -> viewModel.openNewGameForm(GameItem(isWishlist = false))
                        }
                    },
                    containerColor = fabContainerColor,
                    contentColor = fabContentColor,
                    shape = CircleShape,
                    modifier = Modifier.testTag(if (currentTab == 1) "fab_add_hardware" else "fab_add_game")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = fabDescription
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentTab) {
                0 -> CollectionTab(
                    state = collectionState,
                    consoleSummary = collectionConsoleSummary,
                    searchQuery = searchQuery,
                    onSearchChange = viewModel::setSearchQuery,
                    selectedPlatform = selectedPlatform,
                    onPlatformSelect = viewModel::setSelectedPlatform,
                    selectedCompleteness = selectedCompleteness,
                    onCompletenessSelect = viewModel::setSelectedCompleteness,
                    sortOrder = sortOrder,
                    onSortSelect = viewModel::setSortOrder,
                    onGameClick = viewModel::openGameDetail,
                    onToggleWishlist = viewModel::toggleWishlist,
                    onImportClick = { isImportSheetOpen = true },
                    isSelectionMode = isSelectionMode,
                    selectedGameIds = selectedGameIds,
                    onToggleSelectionMode = { viewModel.setSelectionMode(!isSelectionMode) },
                    onToggleGameSelection = viewModel::toggleGameSelection,
                    onSelectAll = viewModel::selectAllGames,
                    onClearSelection = viewModel::clearSelection,
                    onBatchChangePlatform = viewModel::batchChangePlatformForSelectedGames,
                    selectedPlayStatus = selectedPlayStatus,
                    onPlayStatusSelect = viewModel::setSelectedPlayStatus,
                    selectedSpecialFilter = selectedSpecialFilter,
                    onSpecialFilterSelect = viewModel::setSelectedSpecialFilter,
                    selectedQualityAuditFilter = selectedQualityAuditFilter,
                    onQualityAuditFilterSelect = viewModel::setSelectedQualityAuditFilter,
                    qualityAuditCounts = qualityAuditCounts,
                    onResetAdvancedFilters = viewModel::resetAdvancedFilters,
                    onMarkGameReturned = viewModel::markGameReturned,
                    loanedCount = loanedGamesCount,
                    forSaleCount = forSaleGamesCount,
                    soldCount = soldGamesCount
                )
                1 -> HardwareTab(
                    state = hardwareState,
                    allHardware = allHardware,
                    searchQuery = hardwareSearchQuery,
                    onSearchChange = hardwareViewModel::setSearchQuery,
                    selectedCategory = selectedHardwareCategory,
                    onCategorySelect = hardwareViewModel::setSelectedCategory,
                    onHardwareClick = hardwareViewModel::openHardwareDetail,
                    onAddHardwareClick = { hardwareViewModel.openNewHardwareForm() }
                )
                2 -> WishlistTab(
                    state = wishlistState,
                    consoleSummary = wishlistConsoleSummary,
                    searchQuery = searchQuery,
                    onSearchChange = viewModel::setSearchQuery,
                    selectedPlatform = selectedPlatform,
                    onPlatformSelect = viewModel::setSelectedPlatform,
                    onGameClick = viewModel::openGameDetail,
                    onToggleWishlist = viewModel::toggleWishlist,
                    onUpdateMaxPrice = { game, maxPrice, alertEnabled ->
                        viewModel.updateWishlistMaxPrice(game, maxPrice, alertEnabled)
                    },
                    onEditGame = viewModel::openEditGameForm,
                    onAcquireWithEdit = { game ->
                        viewModel.openEditGameForm(game.copy(isWishlist = false))
                    },
                    onUpdateGameCover = { game, newCoverUrl ->
                        viewModel.saveGame(game.copy(coverUrl = newCoverUrl))
                    }
                )
                3 -> StatsTab(
                    allGames = allGamesForStats,
                    allHardware = allHardware,
                    valuationSnapshots = valuationSnapshots,
                    isPriceUpdating = isPriceUpdating,
                    onRefreshPrices = { viewModel.refreshAllGamePricesFromPriceCharting(context) }
                )
            }
        }
    }

    // Game Detail Modal Sheet
    selectedGameForDetail?.let { game ->
        GameDetailSheet(
            game = game,
            onDismiss = viewModel::closeGameDetail,
            onEdit = {
                viewModel.closeGameDetail()
                viewModel.openEditGameForm(it)
            },
            onToggleWishlist = viewModel::toggleWishlist,
            onDelete = viewModel::deleteGame,
            onUpdatePriceCharting = { g, onDone ->
                viewModel.updateSingleGamePriceFromPriceCharting(g) {
                    onDone()
                }
            },
            onUpdateMaxPrice = { g, maxPrice, alertEnabled ->
                viewModel.updateWishlistMaxPrice(g, maxPrice, alertEnabled)
            },
            onMarkReturned = viewModel::markGameReturned
        )
    }

    // Add / Edit Form Modal Sheet
    if (isFormOpen) {
        GameFormDialog(
            initialGame = gameForEditing,
            defaultIsWishlist = currentTab == 2,
            onDismiss = viewModel::closeFormDialog,
            onSave = viewModel::saveGame
        )
    }

    // Hardware Detail Modal Sheet
    selectedHardwareForDetail?.let { hw ->
        HardwareDetailSheet(
            item = hw,
            onDismiss = hardwareViewModel::closeHardwareDetail,
            onEdit = {
                hardwareViewModel.closeHardwareDetail()
                hardwareViewModel.openEditHardwareForm(it)
            },
            onDelete = hardwareViewModel::deleteHardware
        )
    }

    // Hardware Add / Edit Form Modal Sheet
    if (isHardwareFormOpen) {
        HardwareFormDialog(
            initialHardware = hardwareForEditing,
            onDismiss = hardwareViewModel::closeHardwareForm,
            onSave = hardwareViewModel::saveHardware
        )
    }

    // Global Barcode (Offline ML Kit) & Photo/AI Scanner Sheet
    if (isGlobalQrScanOpen) {
        QrScanDialog(
            onDismiss = { isGlobalQrScanOpen = false },
            onGameScanned = { scannedGame ->
                isGlobalQrScanOpen = false
                viewModel.openNewGameForm(scannedGame)
            },
            allGames = allGamesForStats,
            initialMode = scannerInitialMode,
            defaultIsWishlist = currentTab == 2,
            onOpenGameDetail = { game ->
                isGlobalQrScanOpen = false
                viewModel.openGameDetail(game)
            },
            onTransferWishlistToCollection = { game ->
                isGlobalQrScanOpen = false
                viewModel.toggleWishlist(game)
            },
            onRequestOnlineScrape = { barcode ->
                isGlobalQrScanOpen = false
                scraperInitialQuery = barcode
                isScraperSheetOpen = true
            }
        )
    }

    // CSV & PDF Insurance Export Sheet (Device / Google Drive)
    if (isExportSheetOpen) {
        ExportCollectionSheet(
            allGames = allGamesForStats,
            allHardware = allHardware,
            onDismiss = { isExportSheetOpen = false }
        )
    }

    // CSV & Complete ZIP Backup Import Sheet (Device / Google Drive / Text)
    if (isImportSheetOpen) {
        ImportCollectionSheet(
            existingGames = allGamesForStats,
            existingHardware = allHardware,
            onImportConfirmed = { gamesToImport, onDone ->
                viewModel.importGames(gamesToImport) { result ->
                    onDone(result.isSuccess)
                    if (result.isSuccess) {
                        isImportSheetOpen = false
                    }
                }
            },
            onZipRestoreConfirmed = { prepared, onProgress, onComplete ->
                viewModel.restoreZipBackup(
                    prepared = prepared,
                    onPersistHardwareItem = hardwareViewModel::importHardwareItem,
                    onProgress = onProgress,
                    onComplete = onComplete
                )
            },
            onDismiss = { isImportSheetOpen = false }
        )
    }

    // Game Scraper Sheet (Wikipedia & AI)
    if (isScraperSheetOpen) {
        GameScraperSheet(
            onDismiss = {
                isScraperSheetOpen = false
                scraperInitialQuery = ""
            },
            onAddScrapedGame = { scrapedGame ->
                viewModel.saveGame(scrapedGame)
            },
            onCustomizeGame = { scrapedGame ->
                viewModel.openNewGameForm(scrapedGame)
            },
            initialQuery = scraperInitialQuery
        )
    }
}

