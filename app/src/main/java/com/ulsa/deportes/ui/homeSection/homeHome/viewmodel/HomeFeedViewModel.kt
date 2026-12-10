// Qué hace: carga los partidos y las noticias de Home al mismo tiempo.
// Por qué lo creé: Home enseñaba datos de ejemplo; ahora usa los mismos datos que sus pestañas.
package com.ulsa.deportes.ui.homeSection.homeHome.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchResponse
import com.ulsa.deportes.ui.matchesSection.matches.network.MatchesApi
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardResponse
import com.ulsa.deportes.ui.newsSection.newsCards.network.NewsCardsApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeFeedState(
    val matches: List<MatchResponse> = emptyList(),
    val news: List<NewsCardResponse> = emptyList(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false
)

class HomeFeedViewModel(private val matchesApi: MatchesApi, private val newsApi: NewsCardsApi) : ViewModel() {
    private val _state = MutableStateFlow(HomeFeedState())
    val state: StateFlow<HomeFeedState> = _state.asStateFlow()

    // No cargo en init: la vista me llama cada vez que entro a Home, así salen los partidos y noticias recién creados.

    fun load() = viewModelScope.launch {
        _state.value = _state.value.copy(isLoading = true, hasError = false)
        // Las dos al mismo tiempo; si una falla, la otra igual se enseña.
        val matches = async { runCatching { matchesApi.getMatches() } }
        val news = async { runCatching { newsApi.getCards() } }
        val m = matches.await()
        val n = news.await()
        _state.value = HomeFeedState(
            matches = m.getOrDefault(emptyList()),
            news = n.getOrDefault(emptyList()),
            isLoading = false,
            hasError = m.isFailure || n.isFailure
        )
    }

    class Factory(private val m: MatchesApi, private val n: NewsCardsApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeFeedViewModel(m, n) as T
    }
}
