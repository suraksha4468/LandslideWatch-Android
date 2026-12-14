package com.example

import com.example.ui.portal.LandslideWatchViewModel
import com.example.ui.state.LANDSLIDE_WATCH_PORTAL_URL
import com.example.ui.state.WebErrorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun viewModel_tracksLoadingProgressAndInitialOverlay() {
    val vm = LandslideWatchViewModel()
    assertEquals(LANDSLIDE_WATCH_PORTAL_URL, vm.uiState.value.currentUrl)
    assertTrue(vm.uiState.value.isLoading)
    assertFalse(vm.uiState.value.hasLoadedOnce)

    vm.onProgressChanged(newProgress = 50, canGoBack = false)
    assertTrue(vm.uiState.value.isLoading)
    assertTrue(vm.uiState.value.hasLoadedOnce)
    assertEquals(50, vm.uiState.value.progress)

    vm.onPageFinished(LANDSLIDE_WATCH_PORTAL_URL, canGoBack = true)
    assertFalse(vm.uiState.value.isLoading)
    assertTrue(vm.uiState.value.canGoBack)
    assertEquals(100, vm.uiState.value.progress)
  }

  @Test
  fun viewModel_handlesMainFrameErrorAndRetryReset() {
    val vm = LandslideWatchViewModel()
    val error = WebErrorInfo(
      code = -2,
      description = "net::ERR_NAME_NOT_RESOLVED",
      failingUrl = LANDSLIDE_WATCH_PORTAL_URL,
      isOffline = true,
    )
    vm.onMainFrameError(error, canGoBack = false)
    assertFalse(vm.uiState.value.isLoading)
    assertEquals(error, vm.uiState.value.error)

    vm.prepareReload()
    assertTrue(vm.uiState.value.isLoading)
    assertNull(vm.uiState.value.error)
  }

  @Test
  fun viewModel_prepareHomeLoadRestoresPortalUrl() {
    val vm = LandslideWatchViewModel()
    vm.onPageStarted("https://example.com/subpage", canGoBack = true)
    assertEquals("https://example.com/subpage", vm.uiState.value.currentUrl)

    vm.prepareHomeLoad()
    assertEquals(LANDSLIDE_WATCH_PORTAL_URL, vm.uiState.value.currentUrl)
    assertTrue(vm.uiState.value.isLoading)
    assertNull(vm.uiState.value.error)
  }
}
