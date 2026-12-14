package com.example.ui.state

const val LANDSLIDE_WATCH_PORTAL_URL =
  "https://landslide-monitoring-and-predict-nepallandslidemonitor-9kuucw.streamlit.app/"

data class WebErrorInfo(
  val code: Int,
  val description: String,
  val failingUrl: String,
  val isOffline: Boolean,
)

data class WebPortalUiState(
  val currentUrl: String = LANDSLIDE_WATCH_PORTAL_URL,
  val isLoading: Boolean = true,
  val progress: Int = 0,
  val hasLoadedOnce: Boolean = false,
  val canGoBack: Boolean = false,
  val error: WebErrorInfo? = null,
)
