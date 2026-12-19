package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem
import com.example.data.repository.HardwareRepository
import com.example.util.HardwareAnalyticsUtil
import com.example.util.HardwareStatsSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dedicated ViewModel managing the Hardware Inventory domain
 * (Consoles, Controllers, Accessories): search, filtering, statistics, modal states, and Firestore CRUD.
 */
class HardwareViewModel(
    private val hardwareRepository: HardwareRepository? = null
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<HardwareCategory?>(null)
    val selectedCategory: StateFlow<HardwareCategory?> = _selectedCategory.asStateFlow()

    private val _selectedHardwareForDetail = MutableStateFlow<HardwareItem?>(null)
    val selectedHardwareForDetail: StateFlow<HardwareItem?> = _selectedHardwareForDetail.asStateFlow()

    private val _hardwareForEditing = MutableStateFlow<HardwareItem?>(null)
    val hardwareForEditing: StateFlow<HardwareItem?> = _hardwareForEditing.asStateFlow()

    private val _isHardwareFormOpen = MutableStateFlow(false)
    val isHardwareFormOpen: StateFlow<Boolean> = _isHardwareFormOpen.asStateFlow()

    private val _messageEvent = MutableStateFlow<String?>(null)
    val messageEvent: StateFlow<String?> = _messageEvent.asStateFlow()

    private val rawHardwareFlow: StateFlow<UiState<List<HardwareItem>>> = (
        hardwareRepository?.observeHardware() ?: flowOf(emptyList())
        )
        .map<List<HardwareItem>, UiState<List<HardwareItem>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message ?: "Échec de chargement du matériel")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = if (hardwareRepository == null) UiState.Success(emptyList()) else UiState.Loading
        )

    val allHardware: StateFlow<List<HardwareItem>> = rawHardwareFlow
        .map { state -> if (state is UiState.Success) state.data else emptyList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val filteredHardware: StateFlow<UiState<List<HardwareItem>>> = combine(
        rawHardwareFlow,
        _searchQuery,
        _selectedCategory
    ) { state, query, category ->
        when (state) {
            is UiState.Success -> UiState.Success(
                HardwareAnalyticsUtil.filterHardware(
                    items = state.data,
                    searchQuery = query,
                    selectedCategory = category
                )
            )
            is UiState.Error -> state
            is UiState.Loading -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = if (hardwareRepository == null) UiState.Success(emptyList()) else UiState.Loading
    )

    val hardwareStats: StateFlow<HardwareStatsSummary> = allHardware
        .map { items -> HardwareAnalyticsUtil.computeHardwareStats(items) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = HardwareAnalyticsUtil.computeHardwareStats(emptyList())
        )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: HardwareCategory?) {
        _selectedCategory.value = category
    }

    fun openHardwareDetail(item: HardwareItem) {
        _selectedHardwareForDetail.value = item
    }

    fun closeHardwareDetail() {
        _selectedHardwareForDetail.value = null
    }

    fun openNewHardwareForm(prefill: HardwareItem? = null) {
        _hardwareForEditing.value = prefill
        _isHardwareFormOpen.value = true
    }

    fun openEditHardwareForm(item: HardwareItem) {
        _hardwareForEditing.value = item
        _isHardwareFormOpen.value = true
    }

    fun closeHardwareForm() {
        _isHardwareFormOpen.value = false
        _hardwareForEditing.value = null
    }

    fun clearMessage() {
        _messageEvent.value = null
    }

    fun saveHardware(item: HardwareItem) {
        val repo = hardwareRepository ?: return
        viewModelScope.launch {
            if (item.id.isBlank()) {
                val result = repo.addHardware(item)
                if (result.isSuccess) {
                    _messageEvent.value = "${item.name} ajouté à votre inventaire matériel !"
                    closeHardwareForm()
                } else {
                    _messageEvent.value = "Erreur lors de l'ajout : ${result.exceptionOrNull()?.message}"
                }
            } else {
                val result = repo.updateHardware(item)
                if (result.isSuccess) {
                    _messageEvent.value = "${item.name} mis à jour avec succès."
                    closeHardwareForm()
                    if (_selectedHardwareForDetail.value?.id == item.id) {
                        _selectedHardwareForDetail.value = item
                    }
                } else {
                    _messageEvent.value = "Erreur lors de la modification : ${result.exceptionOrNull()?.message}"
                }
            }
        }
    }

    fun deleteHardware(hardwareId: String) {
        val repo = hardwareRepository ?: return
        viewModelScope.launch {
            val result = repo.deleteHardware(hardwareId)
            if (result.isSuccess) {
                _messageEvent.value = "Matériel supprimé."
                closeHardwareDetail()
            } else {
                _messageEvent.value = "Erreur lors de la suppression."
            }
        }
    }

    /**
     * Persists a single restored hardware item (used during complete ZIP backup restoration).
     */
    suspend fun importHardwareItem(item: HardwareItem): Result<String> {
        val repo = hardwareRepository
            ?: return Result.failure(IllegalStateException("Inventaire matériel indisponible."))
        return repo.addHardware(item)
    }

    companion object {
        fun factory(hardwareRepository: HardwareRepository?): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HardwareViewModel(hardwareRepository) as T
                }
            }
        }
    }
}
