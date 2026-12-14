package com.example.ui.portal

import androidx.lifecycle.ViewModel
import com.example.ui.state.LANDSLIDE_WATCH_PORTAL_URL
import com.example.ui.state.WebErrorInfo
import com.example.ui.state.WebPortalUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LandslideWatchViewModel : ViewModel() {

  private val _uiState = MutableStateFlow(WebPortalUiState())
  val uiState: StateFlow<WebPortalUiState> = _uiState.asStateFlow()

  fun onPageStarted(url: String?, canGoBack: Boolean) {
    _uiState.update { state ->
      state.copy(
        currentUrl = url ?: state.currentUrl,
        isLoading = true,
        progress = if (state.progress in 1..99) state.progress else 10,
        canGoBack = canGoBack,
        error = null,
      )
    }
  }

  fun onProgressChanged(newProgress: Int, canGoBack: Boolean) {
    _uiState.update { state ->
      val clamped = newProgress.coerceIn(0, 100)
      val loadedOnce = state.hasLoadedOnce || (clamped >= 35 && state.error == null)
      state.copy(
        progress = clamped,
        isLoading = clamped < 100,
        hasLoadedOnce = loadedOnce,
        canGoBack = canGoBack,
      )
    }
  }

  fun onPageFinished(url: String?, canGoBack: Boolean) {
    _uiState.update { state ->
      state.copy(
        currentUrl = url ?: state.currentUrl,
        isLoading = false,
        progress = 100,
        hasLoadedOnce = if (state.error == null) true else state.hasLoadedOnce,
        canGoBack = canGoBack,
      )
    }
  }

  fun onMainFrameError(errorInfo: WebErrorInfo, canGoBack: Boolean) {
    _uiState.update { state ->
      state.copy(
        isLoading = false,
        progress = 0,
        canGoBack = canGoBack,
        error = errorInfo,
      )
    }
  }

  fun onHistoryUpdated(canGoBack: Boolean) {
    _uiState.update { it.copy(canGoBack = canGoBack) }
  }

  fun prepareReload() {
    _uiState.update { state ->
      state.copy(
        isLoading = true,
        progress = 10,
        error = null,
      )
    }
  }

  fun prepareHomeLoad() {
    _uiState.update { state ->
      state.copy(
        currentUrl = LANDSLIDE_WATCH_PORTAL_URL,
        isLoading = true,
        progress = 10,
        error = null,
      )
    }
  }
}
