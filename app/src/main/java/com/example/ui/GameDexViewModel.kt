package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.PriceChartingScraper
import com.example.data.model.CollectionValuationSnapshot
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.data.model.PlayStatus
import com.example.data.model.priceAlert
import com.example.data.model.withPriceAlert
import com.example.data.pricecharting.PriceChartingPreferenceManager
import com.example.data.repository.GameRepository
import com.example.ui.components.ConsoleFilterSummary
import com.example.util.CollectionAnalyticsUtil
import com.example.util.CollectionFilterCriteria
import com.example.util.CurrencyFormatUtil
import com.example.util.PreparedZipRestore
import com.example.util.QualityAuditCounts
import com.example.util.QualityAuditFilter
import com.example.util.SpecialStatusFilter
import com.example.util.ZipRestoreSummary
import com.example.widget.WidgetSnapshotPreferences
import com.example.worker.MonthlyPriceUpdateWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class GameDexSnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

enum class SortOrder(val label: String) {
    TITLE_ASC("Titre (A-Z)"),
    VALUE_DESC("Valeur (€) ↓"),
    RATING_DESC("Note (★) ↓"),
    YEAR_DESC("Année de sortie ↓"),
    RECENT_ADDED("Derniers ajouts")
}

class GameDexViewModel(
    private val repository: GameRepository,
    appContext: Context? = null
) : ViewModel() {

    private val applicationContext: Context? = appContext?.applicationContext

    // Tab Selection: 0 = Collection, 1 = Matériel, 2 = Wishlist, 3 = Statistiques
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // Search and Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPlatform = MutableStateFlow("Toutes")
    val selectedPlatform: StateFlow<String> = _selectedPlatform.asStateFlow()

    private val _selectedCompleteness = MutableStateFlow("Toutes")
    val selectedCompleteness: StateFlow<String> = _selectedCompleteness.asStateFlow()

    private val _selectedPlayStatus = MutableStateFlow<PlayStatus?>(null)
    val selectedPlayStatus: StateFlow<PlayStatus?> = _selectedPlayStatus.asStateFlow()

    private val _selectedSpecialFilter = MutableStateFlow(SpecialStatusFilter.ACTIVE)
    val selectedSpecialFilter: StateFlow<SpecialStatusFilter> = _selectedSpecialFilter.asStateFlow()

    private val _selectedQualityAuditFilter = MutableStateFlow<QualityAuditFilter?>(null)
    val selectedQualityAuditFilter: StateFlow<QualityAuditFilter?> = _selectedQualityAuditFilter.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.TITLE_ASC)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    // Dialog & Detail states
    private val _selectedGameForDetail = MutableStateFlow<GameItem?>(null)
    val selectedGameForDetail: StateFlow<GameItem?> = _selectedGameForDetail.asStateFlow()

    private val _gameForEditing = MutableStateFlow<GameItem?>(null)
    val gameForEditing: StateFlow<GameItem?> = _gameForEditing.asStateFlow()

    private val _isFormDialogOpen = MutableStateFlow(false)
    val isFormDialogOpen: StateFlow<Boolean> = _isFormDialogOpen.asStateFlow()

    private val _messageEvent = MutableStateFlow<String?>(null)
    val messageEvent: StateFlow<String?> = _messageEvent.asStateFlow()

    private val _snackbarEvent = MutableStateFlow<GameDexSnackbarEvent?>(null)
    val snackbarEvent: StateFlow<GameDexSnackbarEvent?> = _snackbarEvent.asStateFlow()

    private val _isPriceUpdating = MutableStateFlow(false)
    val isPriceUpdating: StateFlow<Boolean> = _isPriceUpdating.asStateFlow()

    // Multi-selection state for batch actions
    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedGameIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedGameIds: StateFlow<Set<String>> = _selectedGameIds.asStateFlow()

    // Raw streams from Firestore
    private val rawCollectionFlow = repository.observeGames(isWishlist = false)
        .map<List<GameItem>, UiState<List<GameItem>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message ?: "Échec de chargement de la collection")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val rawWishlistFlow = repository.observeGames(isWishlist = true)
        .map<List<GameItem>, UiState<List<GameItem>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message ?: "Échec de chargement de la wishlist")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    // Raw stream of all games (null until first Firestore emission completes)
    private val rawAllGames: StateFlow<List<GameItem>?> = repository.observeAllGames()
        .map<List<GameItem>, List<GameItem>?> { it }
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val allGamesForStats: StateFlow<List<GameItem>> = rawAllGames
        .map { it.orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Monthly valuation history from Firestore (null until first emission completes)
    private val rawValuationSnapshots: StateFlow<List<CollectionValuationSnapshot>?> =
        repository.observeValuationSnapshots()
            .map<List<CollectionValuationSnapshot>, List<CollectionValuationSnapshot>?> { it }
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    val valuationSnapshots: StateFlow<List<CollectionValuationSnapshot>> = rawValuationSnapshots
        .map { it.orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private var lastSyncedSnapshotSignature: String? = null

    init {
        // Automatically create and keep the current month's valuation snapshot synchronized
        // whenever owned games are added, edited, deleted, imported, or moved to/from Wishlist.
        viewModelScope.launch {
            combine(rawAllGames, rawValuationSnapshots) { games, snapshots ->
                games to snapshots
            }.collect { (games, snapshots) ->
                if (games == null || snapshots == null) return@collect
                val ownedGames = games.filter { it.isActiveCollectionGame }
                val currentMonthKey = CollectionValuationSnapshot.formatMonthKey()
                val existingCurrent = snapshots.firstOrNull { it.monthKey == currentMonthKey }
                if (ownedGames.isEmpty() && existingCurrent == null) return@collect

                val desiredSnapshot = CollectionValuationSnapshot.fromGames(ownedGames)
                val signature = buildSnapshotSyncSignature(desiredSnapshot)
                if (desiredSnapshot.hasSameMetricsAs(existingCurrent)) {
                    lastSyncedSnapshotSignature = signature
                    return@collect
                }
                if (lastSyncedSnapshotSignature == signature) return@collect

                val saveResult = repository.saveValuationSnapshot(desiredSnapshot)
                if (saveResult.isSuccess) {
                    lastSyncedSnapshotSignature = signature
                }
            }
        }

        // Keep the lightweight home screen widget cache synchronized whenever the collection evolves.
        val widgetContext = applicationContext
        if (widgetContext != null) {
            viewModelScope.launch {
                rawAllGames.collect { games ->
                    if (games == null) return@collect
                    WidgetSnapshotPreferences.updateFromGamesAndRefreshWidget(widgetContext, games)
                }
            }
        }
    }

    private fun buildSnapshotSyncSignature(snapshot: CollectionValuationSnapshot): String {
        return "${snapshot.monthKey}|${snapshot.gameCount}|${snapshot.totalInvested}|${snapshot.totalEstimatedValue}"
    }

    private val collectionFilterCriteria: StateFlow<CollectionFilterCriteria> = combine(
        combine(_searchQuery, _selectedPlatform, _selectedCompleteness, _sortOrder) { query, platform, completeness, sort ->
            CollectionFilterCriteria(
                searchQuery = query,
                platform = platform,
                completeness = completeness,
                sortOrder = sort
            )
        },
        _selectedPlayStatus,
        _selectedSpecialFilter,
        _selectedQualityAuditFilter
    ) { base, playStatus, specialFilter, qualityAuditFilter ->
        base.copy(
            playStatus = playStatus,
            specialStatus = specialFilter,
            qualityAuditFilter = qualityAuditFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CollectionFilterCriteria()
    )

    // Live counts for collector special filters and quality audit
    val loanedGamesCount: StateFlow<Int> = rawCollectionFlow
        .map { state -> if (state is UiState.Success) state.data.count { it.isLoaned } else 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val forSaleGamesCount: StateFlow<Int> = rawCollectionFlow
        .map { state -> if (state is UiState.Success) state.data.count { it.isForSaleOrTrade } else 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val soldGamesCount: StateFlow<Int> = rawCollectionFlow
        .map { state -> if (state is UiState.Success) state.data.count { it.isSold } else 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val qualityAuditCounts: StateFlow<QualityAuditCounts> = rawCollectionFlow
        .map { state ->
            if (state is UiState.Success) {
                CollectionAnalyticsUtil.computeQualityAuditCounts(state.data)
            } else {
                QualityAuditCounts()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), QualityAuditCounts())

    // Filtered & Sorted Collection Flow (excludes SOLD by default unless SpecialStatusFilter.SOLD is chosen)
    val filteredCollection: StateFlow<UiState<List<GameItem>>> = combine(
        rawCollectionFlow,
        collectionFilterCriteria
    ) { state, criteria ->
        when (state) {
            is UiState.Success -> {
                val filtered = CollectionAnalyticsUtil.filterAndSortCollection(state.data, criteria)
                UiState.Success(filtered)
            }
            is UiState.Error -> state
            is UiState.Loading -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    // Filtered & Sorted Wishlist Flow (Wishlist tab has no completeness selector, so keep completeness unrestricted)
    val filteredWishlist: StateFlow<UiState<List<GameItem>>> = combine(
        rawWishlistFlow,
        _searchQuery,
        _selectedPlatform,
        _sortOrder
    ) { state, query, platform, sort ->
        when (state) {
            is UiState.Success -> {
                val filtered = applyFiltersAndSort(state.data, query, platform, "Toutes", sort)
                UiState.Success(filtered)
            }
            is UiState.Error -> state
            is UiState.Loading -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    // Dynamic console counts for Collection (aligned with active special filter, play status, quality audit, and completeness)
    val collectionConsoleSummary: StateFlow<ConsoleFilterSummary> = combine(
        rawCollectionFlow,
        _selectedCompleteness,
        _selectedPlayStatus,
        _selectedSpecialFilter,
        _selectedQualityAuditFilter
    ) { state, completeness, playStatus, specialFilter, qualityAudit ->
        when (state) {
            is UiState.Success -> {
                val scoped = CollectionAnalyticsUtil
                    .filterBySpecialStatus(state.data, specialFilter)
                    .let { list ->
                        if (playStatus == null) list else list.filter { it.resolvedPlayStatus == playStatus }
                    }
                    .let { list ->
                        if (qualityAudit == null) {
                            list
                        } else {
                            list.filter { CollectionAnalyticsUtil.matchesQualityAuditFilter(it, qualityAudit) }
                        }
                    }
                ConsoleFilterSummary.fromGames(scoped, completeness)
            }
            else -> ConsoleFilterSummary()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ConsoleFilterSummary()
    )

    // Dynamic console counts for Wishlist (independent of selected platform)
    val wishlistConsoleSummary: StateFlow<ConsoleFilterSummary> = rawWishlistFlow
        .map { state ->
            when (state) {
                is UiState.Success -> ConsoleFilterSummary.fromGames(state.data)
                else -> ConsoleFilterSummary()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ConsoleFilterSummary()
        )

    private fun applyFiltersAndSort(
        list: List<GameItem>,
        query: String,
        platform: String,
        completeness: String,
        sort: SortOrder
    ): List<GameItem> {
        val trimmedQuery = query.trim()
        val hasQuery = trimmedQuery.isNotEmpty()
        val hasPlatformFilter = platform != "Toutes"
        val hasCompletenessFilter = completeness != "Toutes"

        val filtered = if (!hasQuery && !hasPlatformFilter && !hasCompletenessFilter) {
            list
        } else {
            list.filter { game ->
                val matchesQuery = !hasQuery ||
                    game.title.contains(trimmedQuery, ignoreCase = true) ||
                    game.platform.contains(trimmedQuery, ignoreCase = true) ||
                    game.publisher.contains(trimmedQuery, ignoreCase = true) ||
                    game.barcode.contains(trimmedQuery, ignoreCase = true)
                val matchesPlatform = !hasPlatformFilter || game.platform.equals(platform, ignoreCase = true)
                val matchesCompleteness = !hasCompletenessFilter || game.completeness.equals(completeness, ignoreCase = true)
                matchesQuery && matchesPlatform && matchesCompleteness
            }
        }

        if (filtered.size <= 1) return filtered
        return when (sort) {
            SortOrder.TITLE_ASC -> filtered.sortedWith(TITLE_ASC_COMPARATOR)
            SortOrder.VALUE_DESC -> filtered.sortedByDescending { it.estimatedValue }
            SortOrder.RATING_DESC -> filtered.sortedByDescending { it.rating }
            SortOrder.YEAR_DESC -> filtered.sortedByDescending { it.releaseYear }
            SortOrder.RECENT_ADDED -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun setTab(index: Int) {
        _currentTab.value = index
        if (_isSelectionMode.value) {
            setSelectionMode(false)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedPlatform(platform: String) {
        _selectedPlatform.value = platform
    }

    fun setSelectedCompleteness(completeness: String) {
        _selectedCompleteness.value = completeness
    }

    fun setSelectedPlayStatus(status: PlayStatus?) {
        _selectedPlayStatus.value = status
    }

    fun setSelectedSpecialFilter(filter: SpecialStatusFilter) {
        _selectedSpecialFilter.value = filter
    }

    fun setSelectedQualityAuditFilter(filter: QualityAuditFilter?) {
        _selectedQualityAuditFilter.value = filter
    }

    fun resetAdvancedFilters() {
        _selectedPlayStatus.value = null
        _selectedSpecialFilter.value = SpecialStatusFilter.ACTIVE
        _selectedQualityAuditFilter.value = null
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun openGameDetail(game: GameItem) {
        _selectedGameForDetail.value = game
    }

    fun closeGameDetail() {
        _selectedGameForDetail.value = null
    }

    fun openNewGameForm(prefill: GameItem? = null) {
        _gameForEditing.value = prefill
        _isFormDialogOpen.value = true
    }

    fun openEditGameForm(game: GameItem) {
        _gameForEditing.value = game
        _isFormDialogOpen.value = true
    }

    fun closeFormDialog() {
        _isFormDialogOpen.value = false
        _gameForEditing.value = null
    }

    fun clearMessage() {
        _messageEvent.value = null
    }

    fun clearSnackbarEvent() {
        _snackbarEvent.value = null
    }

    fun saveGame(game: GameItem) {
        viewModelScope.launch {
            if (game.id.isBlank()) {
                val result = repository.addGame(game)
                if (result.isSuccess) {
                    val label = if (game.isWishlist) "ajouté à votre wishlist" else "ajouté à votre collection"
                    _messageEvent.value = "${game.title} $label !"
                    closeFormDialog()
                } else {
                    _messageEvent.value = "Erreur lors de l'ajout: ${result.exceptionOrNull()?.message}"
                }
            } else {
                val result = repository.updateGame(game)
                if (result.isSuccess) {
                    _messageEvent.value = "${game.title} mis à jour avec succès."
                    closeFormDialog()
                    if (_selectedGameForDetail.value?.id == game.id) {
                        _selectedGameForDetail.value = game
                    }
                } else {
                    _messageEvent.value = "Erreur lors de la modification: ${result.exceptionOrNull()?.message}"
                }
            }
        }
    }

    fun updateWishlistMaxPrice(game: GameItem, newMaxPrice: Double, alertEnabled: Boolean? = null) {
        val safeMax = if (newMaxPrice.isFinite()) newMaxPrice.coerceAtLeast(0.0) else 0.0
        val existingAlert = game.priceAlert
        val updatedAlert = existingAlert.copy(
            maxTargetPrice = safeMax,
            isEnabled = (alertEnabled ?: existingAlert.isEnabled) && safeMax > 0.0
        )
        val updatedGame = game.withPriceAlert(updatedAlert)
        saveGame(updatedGame)
    }

    fun markGameReturned(game: GameItem) {
        if (game.id.isBlank()) return
        val previousLoanedTo = game.loanedTo
        val previousLoanedDate = game.loanedDate
        val updated = game.copy(loanedTo = "", loanedDate = "")
        viewModelScope.launch {
            val result = repository.updateGame(updated)
            if (result.isSuccess) {
                if (_selectedGameForDetail.value?.id == game.id) {
                    _selectedGameForDetail.value = updated
                }
                _snackbarEvent.value = GameDexSnackbarEvent(
                    message = "${game.title} marqué comme rendu !",
                    actionLabel = if (previousLoanedTo.isNotBlank()) "Annuler" else null,
                    onAction = if (previousLoanedTo.isNotBlank()) {
                        {
                            restoreGameLoan(
                                game = updated,
                                loanedTo = previousLoanedTo,
                                loanedDate = previousLoanedDate
                            )
                        }
                    } else {
                        null
                    }
                )
            } else {
                _messageEvent.value = "Erreur lors de la mise à jour du prêt."
            }
        }
    }

    private fun restoreGameLoan(game: GameItem, loanedTo: String, loanedDate: String) {
        if (game.id.isBlank()) return
        val restored = game.copy(loanedTo = loanedTo, loanedDate = loanedDate)
        viewModelScope.launch {
            val result = repository.updateGame(restored)
            if (result.isSuccess) {
                if (_selectedGameForDetail.value?.id == game.id) {
                    _selectedGameForDetail.value = restored
                }
                _messageEvent.value = "Prêt de ${game.title} rétabli ($loanedTo)."
            } else {
                _messageEvent.value = "Impossible d'annuler le retour du prêt."
            }
        }
    }

    fun deleteGame(gameId: String) {
        viewModelScope.launch {
            val result = repository.deleteGame(gameId)
            if (result.isSuccess) {
                _messageEvent.value = "Jeu supprimé."
                closeGameDetail()
            } else {
                _messageEvent.value = "Erreur lors de la suppression."
            }
        }
    }

    fun toggleWishlist(game: GameItem) {
        viewModelScope.launch {
            val result = repository.toggleWishlist(game.id, game.isWishlist)
            if (result.isSuccess) {
                val newStatus = if (game.isWishlist) "déplacé dans votre collection" else "déplacé dans votre wishlist"
                _messageEvent.value = "${game.title} $newStatus !"
                closeGameDetail()
            } else {
                _messageEvent.value = "Erreur lors du déplacement."
            }
        }
    }

    fun importGames(games: List<GameItem>, onComplete: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val result = repository.importGamesBatch(games)
            if (result.isSuccess) {
                val count = result.getOrNull() ?: games.size
                _messageEvent.value = "$count jeu(x) importé(s) avec succès !"
            } else {
                _messageEvent.value = "Erreur lors de l'import : ${result.exceptionOrNull()?.localizedMessage}"
            }
            onComplete(result)
        }
    }

    fun restoreZipBackup(
        prepared: PreparedZipRestore,
        onPersistHardwareItem: (suspend (HardwareItem) -> Result<String>)? = null,
        onProgress: (current: Int, total: Int, label: String) -> Unit = { _, _, _ -> },
        onComplete: (Result<ZipRestoreSummary>) -> Unit
    ) {
        viewModelScope.launch {
            val totalOps = (if (prepared.newGamesToCreate.isNotEmpty()) 1 else 0) +
                prepared.existingGamesToUpdate.size +
                (if (onPersistHardwareItem != null) prepared.newHardwareToCreate.size else 0)
            val safeTotal = totalOps.coerceAtLeast(1)
            var doneOps = 0
            var importedGamesCount = 0
            var updatedExistingCount = 0
            var importedHardwareCount = 0
            var firstError: Throwable? = null

            if (prepared.newGamesToCreate.isNotEmpty()) {
                onProgress(doneOps, safeTotal, "Ajout de ${prepared.newGamesToCreate.size} jeu(x)...")
                val batchRes = repository.importGamesBatch(prepared.newGamesToCreate)
                if (batchRes.isSuccess) {
                    importedGamesCount = batchRes.getOrNull() ?: prepared.newGamesToCreate.size
                } else if (firstError == null) {
                    firstError = batchRes.exceptionOrNull()
                }
                doneOps++
                onProgress(doneOps, safeTotal, "Jeux ajoutés.")
            }

            for (existingGame in prepared.existingGamesToUpdate) {
                onProgress(doneOps, safeTotal, "Mise à jour jaquette : ${existingGame.title}")
                val updateRes = repository.updateGame(existingGame)
                if (updateRes.isSuccess) {
                    updatedExistingCount++
                } else if (firstError == null) {
                    firstError = updateRes.exceptionOrNull()
                }
                doneOps++
                onProgress(doneOps, safeTotal, existingGame.title)
            }

            if (onPersistHardwareItem != null && prepared.newHardwareToCreate.isNotEmpty()) {
                for (hw in prepared.newHardwareToCreate) {
                    onProgress(doneOps, safeTotal, "Restauration matériel : ${hw.name}")
                    val hwRes = onPersistHardwareItem(hw)
                    if (hwRes.isSuccess) {
                        importedHardwareCount++
                    } else if (firstError == null) {
                        firstError = hwRes.exceptionOrNull()
                    }
                    doneOps++
                    onProgress(doneOps, safeTotal, hw.name)
                }
            }

            val anythingSucceeded = importedGamesCount > 0 || updatedExistingCount > 0 || importedHardwareCount > 0
            if (firstError != null && !anythingSucceeded) {
                _messageEvent.value = "Erreur lors de la restauration ZIP : ${firstError.localizedMessage}"
                onComplete(Result.failure(firstError))
            } else {
                val summary = ZipRestoreSummary(
                    importedGames = importedGamesCount,
                    restoredCovers = prepared.restoredCoversCount,
                    updatedExistingGames = updatedExistingCount,
                    importedHardware = importedHardwareCount,
                    restoredHardwarePhotos = prepared.restoredHardwarePhotosCount
                )
                _messageEvent.value = buildString {
                    append("Sauvegarde ZIP restaurée : $importedGamesCount jeu(x) ajouté(s)")
                    if (summary.restoredCovers > 0) {
                        append(", ${summary.restoredCovers} jaquette(s) restaurée(s)")
                    }
                    if (updatedExistingCount > 0) {
                        append(", $updatedExistingCount fiche(s) mise(s) à jour")
                    }
                    if (importedHardwareCount > 0) {
                        append(", $importedHardwareCount matériel(s)")
                    }
                    append(".")
                }
                onComplete(Result.success(summary))
            }
        }
    }

    fun refreshAllGamePricesFromPriceCharting(context: Context) {
        if (_isPriceUpdating.value) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isPriceUpdating.value = true
            _messageEvent.value = "Actualisation des cotes PriceCharting en cours..."
            try {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val games = repository.observeGames(isWishlist = false).first()
                            .filter { it.isActiveCollectionGame }
                        var updatedCount = 0
                        var oldValueTotal = 0.0
                        var newValueTotal = 0.0
                        val finalOwnedGames = ArrayList<GameItem>(games.size)

                        for (game in games) {
                            oldValueTotal += game.estimatedValue
                            var effectiveGame = game
                            val priceData = PriceChartingScraper.scrapePriceCharting(game.title, game.platform)
                            if (priceData != null) {
                                val newPrice = MonthlyPriceUpdateWorker.selectPriceForGame(game, priceData)
                                if (kotlin.math.abs(newPrice - game.estimatedValue) >= 0.10) {
                                    val updatedGame = game.withUpdatedPriceChartingValuation(newPrice)
                                    val updateRes = repository.updateGame(updatedGame)
                                    if (updateRes.isSuccess) {
                                        updatedCount++
                                        newValueTotal += newPrice
                                        effectiveGame = updatedGame
                                    } else {
                                        newValueTotal += game.estimatedValue
                                    }
                                } else {
                                    newValueTotal += game.estimatedValue
                                }
                            } else {
                                newValueTotal += game.estimatedValue
                            }
                            finalOwnedGames.add(effectiveGame)
                        }

                        if (finalOwnedGames.isNotEmpty()) {
                            val monthlySnapshot = CollectionValuationSnapshot.fromGames(finalOwnedGames)
                            repository.saveValuationSnapshot(monthlySnapshot)
                        }

                        PriceChartingPreferenceManager.recordSuccessfulUpdate(
                            context = appContext,
                            gamesUpdated = updatedCount,
                            oldValueTotal = oldValueTotal,
                            newValueTotal = newValueTotal
                        )
                        Result.success(updatedCount to (newValueTotal - oldValueTotal))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }

                if (result.isSuccess) {
                    val (count, diff) = result.getOrThrow()
                    val diffStr = CurrencyFormatUtil.formatSignedEuro(diff)
                    _messageEvent.value = "Actualisation terminée : $count jeu(x) mis à jour ($diffStr) !"
                } else {
                    _messageEvent.value = "Erreur lors de l'actualisation PriceCharting : ${result.exceptionOrNull()?.localizedMessage}"
                }
            } finally {
                _isPriceUpdating.value = false
            }
        }
    }

    fun updateSingleGamePriceFromPriceCharting(game: GameItem, onComplete: ((Result<Double>) -> Unit)? = null) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val priceData = PriceChartingScraper.scrapePriceCharting(game.title, game.platform)
                        ?: return@withContext Result.failure(Exception("Aucune cote trouvée sur PriceCharting pour \"${game.title}\"."))

                    val newPrice = MonthlyPriceUpdateWorker.selectPriceForGame(game, priceData)
                    val updatedGame = game.withUpdatedPriceChartingValuation(newPrice)
                    val updateRes = repository.updateGame(updatedGame)
                    if (updateRes.isFailure) {
                        return@withContext Result.failure(
                            updateRes.exceptionOrNull() ?: Exception("Échec de mise à jour Firestore.")
                        )
                    }
                    Result.success(updatedGame to newPrice)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }

            if (result.isSuccess) {
                val (updatedGame, price) = result.getOrThrow()
                if (_selectedGameForDetail.value?.id == updatedGame.id) {
                    _selectedGameForDetail.value = updatedGame
                }
                _messageEvent.value = "Cote de \"${game.title}\" mise à jour : ${CurrencyFormatUtil.formatEuro(price)} (PriceCharting)"
                onComplete?.invoke(Result.success(price))
            } else {
                val err = result.exceptionOrNull() ?: Exception("Erreur inconnue")
                _messageEvent.value = "Erreur PriceCharting : ${err.localizedMessage}"
                onComplete?.invoke(Result.failure(err))
            }
        }
    }

    private fun GameItem.withUpdatedPriceChartingValuation(newPrice: Double): GameItem {
        val tag = "[Cote PriceCharting: ${String.format(java.util.Locale.FRANCE, "%.2f", newPrice)} €]"
        val updatedNotes = if (PRICE_CHARTING_NOTE_REGEX.containsMatchIn(notes)) {
            notes.replace(PRICE_CHARTING_NOTE_REGEX, tag).trim()
        } else {
            val trimmed = notes.trim()
            if (trimmed.isEmpty()) {
                tag
            } else {
                val maxBaseLen = (GameItem.MAX_NOTES_LENGTH - tag.length - 1).coerceAtLeast(0)
                val base = trimmed.take(maxBaseLen).trimEnd()
                if (base.isEmpty()) tag else "$base\n$tag"
            }
        }.take(GameItem.MAX_NOTES_LENGTH)
        return copy(estimatedValue = newPrice, notes = updatedNotes)
    }

    companion object {
        private val PRICE_CHARTING_NOTE_REGEX = Regex("\\[Cote PriceCharting[^\\]]*\\]")
        private val TITLE_ASC_COMPARATOR: Comparator<GameItem> =
            compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }

        fun factory(
            repository: GameRepository,
            appContext: Context? = null
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameDexViewModel(repository, appContext) as T
                }
            }
        }
    }

    fun setSelectionMode(enabled: Boolean) {
        _isSelectionMode.value = enabled
        if (!enabled) {
            _selectedGameIds.value = emptySet()
        }
    }

    fun toggleGameSelection(gameId: String) {
        if (gameId.isBlank()) return
        var nowNonEmpty = false
        _selectedGameIds.update { current ->
            val updated = if (current.contains(gameId)) current - gameId else current + gameId
            nowNonEmpty = updated.isNotEmpty()
            updated
        }
        if (nowNonEmpty && !_isSelectionMode.value) {
            _isSelectionMode.value = true
        }
    }

    fun selectAllGames(gameIds: List<String>) {
        _selectedGameIds.value = gameIds.filter { it.isNotBlank() }.toSet()
        if (_selectedGameIds.value.isNotEmpty()) {
            _isSelectionMode.value = true
        }
    }

    fun clearSelection() {
        _selectedGameIds.value = emptySet()
    }

    fun batchChangePlatformForSelectedGames(newPlatform: String, onComplete: ((Result<Int>) -> Unit)? = null) {
        val ids = _selectedGameIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val result = repository.updatePlatformForGames(ids, newPlatform)
            if (result.isSuccess) {
                val count = result.getOrNull() ?: ids.size
                _messageEvent.value = "$count jeu(x) déplacé(s) sur \"$newPlatform\" !"
                _selectedGameIds.value = emptySet()
                _isSelectionMode.value = false
            } else {
                _messageEvent.value = "Erreur lors du changement de console : ${result.exceptionOrNull()?.localizedMessage}"
            }
            onComplete?.invoke(result)
        }
    }
}
