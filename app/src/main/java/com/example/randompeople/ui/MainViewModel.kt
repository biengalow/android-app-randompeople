package com.example.randompeople.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.randompeople.data.ApiClient
import com.example.randompeople.data.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

data class UiState(
    val users: List<User> = emptyList(),
    val allUsers: List<User> = emptyList(),
    val favorites: List<User> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val searchQuery: String = "",
    val isDarkTheme: Boolean = false,
    val selectedCountry: String = "Все",
    val selectedGender: String = "Все",
    val minAge: Int = 0,
    val maxAge: Int = 100,
    val showFavoritesOnly: Boolean = false,
    val availableCountries: List<String> = emptyList(),
    val availableGenders: List<String> = listOf("Все", "male", "female")
)

class MainViewModel : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    init {
        loadUsers()
    }

    fun loadUsers() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)

            val result = withRetry(3, 1000L) {
                ApiClient.api.getUsers()
            }

            if (result != null) {
                val countries = result.results.map { it.location.country }.distinct()
                _state.value = _state.value.copy(
                    isLoading = false,
                    users = result.results,
                    allUsers = result.results,
                    page = 1,
                    availableCountries = listOf("Все") + countries
                )
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "Не удалось загрузить данные."
                )
            }
        }
    }

    fun loadMoreUsers() {
        if (_state.value.isLoadingMore || _state.value.isLoading) return

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoadingMore = true, error = null)

            val currentPage = _state.value.page
            val nextPage = currentPage + 1

            val result = withRetry(3, 1000L) {
                ApiClient.api.getUsers(nextPage)
            }

            if (result != null) {
                val currentUsers = _state.value.allUsers
                val newUsers = currentUsers + result.results
                val countries = newUsers.map { it.location.country }.distinct()

                _state.value = _state.value.copy(
                    isLoadingMore = false,
                    users = newUsers,
                    allUsers = newUsers,
                    page = nextPage,
                    availableCountries = listOf("Все") + countries
                )
            } else {
                _state.value = _state.value.copy(
                    isLoadingMore = false,
                    error = "Не удалось загрузить больше данных."
                )
            }
        }
    }

    fun search(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        applyFilters()
    }

    fun setCountry(country: String) {
        _state.value = _state.value.copy(selectedCountry = country)
        applyFilters()
    }

    fun setGender(gender: String) {
        _state.value = _state.value.copy(selectedGender = gender)
        applyFilters()
    }

    fun setAgeRange(min: Int, max: Int) {
        _state.value = _state.value.copy(minAge = min, maxAge = max)
        applyFilters()
    }

    fun toggleFavorite(user: User) {
        val currentFavorites = _state.value.favorites
        val isFavorite = currentFavorites.any { it.email == user.email }

        val newFavorites = if (isFavorite) {
            currentFavorites.filter { it.email != user.email }
        } else {
            currentFavorites + user
        }

        _state.value = _state.value.copy(favorites = newFavorites)
        applyFilters()
    }

    fun isFavorite(user: User): Boolean {
        return _state.value.favorites.any { it.email == user.email }
    }

    fun toggleFavoritesFilter() {
        _state.value = _state.value.copy(
            showFavoritesOnly = !_state.value.showFavoritesOnly
        )
        applyFilters()
    }

    fun toggleTheme() {
        _state.value = _state.value.copy(
            isDarkTheme = !_state.value.isDarkTheme
        )
    }

    private fun applyFilters() {
        val state = _state.value
        var filtered = state.allUsers

        // Фильтр по избранному
        if (state.showFavoritesOnly) {
            filtered = filtered.filter { user ->
                state.favorites.any { fav -> fav.email == user.email }
            }
        }

        // Поиск по имени
        if (state.searchQuery.isNotEmpty()) {
            filtered = filtered.filter { user ->
                "${user.name.first} ${user.name.last}".contains(state.searchQuery, ignoreCase = true)
            }
        }

        // Фильтр по стране
        if (state.selectedCountry != "Все") {
            filtered = filtered.filter { it.location.country == state.selectedCountry }
        }

        // Фильтр по полу
        if (state.selectedGender != "Все") {
            filtered = filtered.filter { it.gender == state.selectedGender }
        }

        // Фильтр по возрасту
        filtered = filtered.filter { it.dob.age in state.minAge..state.maxAge }

        _state.value = state.copy(users = filtered)
    }

    private suspend fun <T> withRetry(retries: Int, delayMillis: Long, block: suspend () -> T): T? {
        var lastException: Exception? = null
        repeat(retries) { attempt ->
            try {
                return block()
            } catch (e: Exception) {
                lastException = e
                delay(delayMillis * (attempt + 1))
            }
        }
        return null
    }
}