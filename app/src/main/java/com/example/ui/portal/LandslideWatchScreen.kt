package com.example.ui.portal

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.state.LANDSLIDE_WATCH_PORTAL_URL
import com.example.ui.state.WebErrorInfo
import com.example.util.NetworkUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandslideWatchScreen(
  viewModel: LandslideWatchViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

  val fileChooserLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
    pendingFileCallback?.onReceiveValue(uris)
    pendingFileCallback = null
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  val backgroundColorArgb = MaterialTheme.colorScheme.background.toArgb()

  DisposableEffect(lifecycleOwner, webViewRef) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
        Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      pendingFileCallback?.onReceiveValue(null)
      pendingFileCallback = null
      webViewRef?.apply {
        stopLoading()
        destroy()
      }
      webViewRef = null
    }
  }

  val handleBackNavigation: () -> Unit = {
    val webView = webViewRef
    if (uiState.error != null && webView != null && webView.canGoBack()) {
      viewModel.prepareReload()
      webView.goBack()
    } else if (webView != null && webView.canGoBack()) {
      webView.goBack()
    }
  }

  BackHandler(enabled = uiState.canGoBack) {
    handleBackNavigation()
  }

  val triggerRefresh: () -> Unit = {
    val webView = webViewRef
    val failingUrl = uiState.error?.failingUrl
    viewModel.prepareReload()
    if (webView != null) {
      if (uiState.error != null && !failingUrl.isNullOrBlank()) {
        webView.loadUrl(failingUrl)
      } else if (webView.url.isNullOrBlank()) {
        webView.loadUrl(LANDSLIDE_WATCH_PORTAL_URL)
      } else {
        webView.reload()
      }
    }
  }

  val triggerHomePortal: () -> Unit = {
    viewModel.prepareHomeLoad()
    webViewRef?.loadUrl(LANDSLIDE_WATCH_PORTAL_URL)
  }

  val animatedProgress by animateFloatAsState(
    targetValue = (uiState.progress / 100f).coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
    label = "webview_progress",
  )

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Column {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          navigationIcon = {
            if (uiState.canGoBack) {
              IconButton(
                onClick = handleBackNavigation,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = stringResource(R.string.cd_back),
                )
              }
            }
          },
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (!uiState.canGoBack) {
                Image(
                  painter = painterResource(id = R.drawable.landslide_watch_icon),
                  contentDescription = stringResource(R.string.cd_app_emblem),
                  modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp)),
                )
              }
              Column {
                Text(
                  text = stringResource(R.string.app_name),
                  style = MaterialTheme.typography.titleLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = stringResource(R.string.portal_subtitle),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          },
          actions = {
            RefreshIconButton(
              isLoading = uiState.isLoading,
              onClick = triggerRefresh,
            )
          },
        )
        if (uiState.isLoading && uiState.error == null) {
          LinearProgressIndicator(
            progress = { animatedProgress.coerceAtLeast(0.08f) },
            modifier = Modifier
              .fillMaxWidth()
              .height(3.dp)
              .testTag("loading_progress_bar"),
            color = MaterialTheme.colorScheme.primaryContainer,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
          )
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(MaterialTheme.colorScheme.background),
    ) {
      AndroidView(
        modifier = Modifier
          .fillMaxSize()
          .testTag("portal_webview"),
        factory = { viewContext ->
          createConfiguredWebView(
            context = viewContext,
            backgroundColorArgb = backgroundColorArgb,
            onPageStarted = { url, canGoBack ->
              viewModel.onPageStarted(url, canGoBack)
            },
            onProgressChanged = { progress, canGoBack ->
              viewModel.onProgressChanged(progress, canGoBack)
            },
            onPageFinished = { url, canGoBack ->
              viewModel.onPageFinished(url, canGoBack)
            },
            onMainFrameError = { errorInfo, canGoBack ->
              viewModel.onMainFrameError(errorInfo, canGoBack)
            },
            onHistoryUpdated = { canGoBack ->
              viewModel.onHistoryUpdated(canGoBack)
            },
            onShowFileChooser = { callback, params ->
              pendingFileCallback?.onReceiveValue(null)
              pendingFileCallback = callback
              val intent = try {
                params?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                  addCategory(Intent.CATEGORY_OPENABLE)
                  type = "*/*"
                }
              } catch (_: Exception) {
                Intent(Intent.ACTION_GET_CONTENT).apply {
                  addCategory(Intent.CATEGORY_OPENABLE)
                  type = "*/*"
                }
              }
              try {
                fileChooserLauncher.launch(intent)
                true
              } catch (_: ActivityNotFoundException) {
                pendingFileCallback?.onReceiveValue(null)
                pendingFileCallback = null
                false
              }
            },
          ).also { createdWebView ->
            webViewRef = createdWebView
            createdWebView.loadUrl(LANDSLIDE_WATCH_PORTAL_URL)
          }
        },
        update = { webView ->
          webView.setBackgroundColor(backgroundColorArgb)
        },
      )

      AnimatedVisibility(
        visible = !uiState.hasLoadedOnce && uiState.isLoading && uiState.error == null,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(250)),
      ) {
        InitialLoadingOverlay()
      }

      AnimatedVisibility(
        visible = uiState.error != null,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(200)),
      ) {
        uiState.error?.let { errorInfo ->
          PortalErrorOverlay(
            errorInfo = errorInfo,
            showHomeButton = errorInfo.failingUrl != LANDSLIDE_WATCH_PORTAL_URL,
            onRetry = triggerRefresh,
            onHome = triggerHomePortal,
          )
        }
      }
    }
  }
}

@Composable
private fun RefreshIconButton(
  isLoading: Boolean,
  onClick: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
  val rotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "refresh_rotation",
  )

  IconButton(
    onClick = onClick,
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag("refresh_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.Refresh,
      contentDescription = stringResource(R.string.cd_refresh),
      modifier = if (isLoading) Modifier.rotate(rotation) else Modifier,
    )
  }
}

@Composable
private fun InitialLoadingOverlay() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("initial_loading_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 360.dp)
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.size(84.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Image(
            painter = painterResource(id = R.drawable.landslide_watch_icon),
            contentDescription = stringResource(R.string.cd_app_emblem),
            modifier = Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(18.dp)),
          )
        }
      }

      CircularProgressIndicator(
        modifier = Modifier.size(36.dp),
        color = MaterialTheme.colorScheme.primary,
        strokeWidth = 3.5.dp,
      )

      Text(
        text = stringResource(R.string.loading_portal),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )

      Text(
        text = stringResource(R.string.loading_portal_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun PortalErrorOverlay(
  errorInfo: WebErrorInfo,
  showHomeButton: Boolean,
  onRetry: () -> Unit,
  onHome: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(24.dp)
      .testTag("error_container"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 420.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.size(80.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (errorInfo.isOffline) Icons.Rounded.WifiOff else Icons.Rounded.CloudOff,
            contentDescription = stringResource(R.string.cd_error_icon),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
          )
        }
      }

      Text(
        text = stringResource(R.string.error_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )

      Text(
        text = stringResource(
          if (errorInfo.isOffline) R.string.error_offline_message else R.string.error_load_message,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      if (errorInfo.description.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        ) {
          Text(
            text = stringResource(R.string.error_detail_format, errorInfo.code, errorInfo.description),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = onRetry,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("retry_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_retry),
          style = MaterialTheme.typography.labelLarge,
        )
      }

      if (showHomeButton) {
        OutlinedButton(
          onClick = onHome,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("home_portal_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_home),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(
  context: Context,
  backgroundColorArgb: Int,
  onPageStarted: (String?, Boolean) -> Unit,
  onProgressChanged: (Int, Boolean) -> Unit,
  onPageFinished: (String?, Boolean) -> Unit,
  onMainFrameError: (WebErrorInfo, Boolean) -> Unit,
  onHistoryUpdated: (Boolean) -> Unit,
  onShowFileChooser: (ValueCallback<Array<Uri>>?, WebChromeClient.FileChooserParams?) -> Boolean,
): WebView {
  return WebView(context).apply {
    layoutParams = ViewGroup.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT,
    )
    setBackgroundColor(backgroundColorArgb)
    overScrollMode = WebView.OVER_SCROLL_IF_CONTENT_SCROLLS

    val webView = this
    CookieManager.getInstance().apply {
      setAcceptCookie(true)
      setAcceptThirdPartyCookies(webView, true)
    }

    settings.apply {
      javaScriptEnabled = true
      domStorageEnabled = true
      databaseEnabled = true
      allowContentAccess = true
      allowFileAccess = false
      loadsImagesAutomatically = true
      useWideViewPort = true
      loadWithOverviewMode = true
      builtInZoomControls = true
      displayZoomControls = false
      javaScriptCanOpenWindowsAutomatically = true
      setSupportMultipleWindows(false)
      mediaPlaybackRequiresUserGesture = false
      cacheMode = WebSettings.LOAD_DEFAULT
      mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
    }

    setDownloadListener { url, _, _, _, _ ->
      val parsed = Uri.parse(url)
      openExternalUri(context, parsed)
    }

    webViewClient = object : WebViewClient() {
      override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: WebResourceRequest?,
      ): Boolean {
        val uri = request?.url ?: return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        return if (scheme == "http" || scheme == "https") {
          false
        } else {
          openExternalUri(context, uri)
          true
        }
      }

      override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        onPageStarted(url, view?.canGoBack() == true)
      }

      override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        onPageFinished(url, view?.canGoBack() == true)
      }

      override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?,
      ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame != true || error == null) return
        val desc = error.description?.toString().orEmpty()
        if (desc.contains("ERR_ABORTED", ignoreCase = true)) return

        onMainFrameError(
          WebErrorInfo(
            code = error.errorCode,
            description = desc,
            failingUrl = request.url?.toString() ?: LANDSLIDE_WATCH_PORTAL_URL,
            isOffline = !NetworkUtils.isNetworkConnected(context),
          ),
          view?.canGoBack() == true,
        )
      }

      override fun onReceivedHttpError(
        view: WebView?,
        request: WebResourceRequest?,
        errorResponse: WebResourceResponse?,
      ) {
        super.onReceivedHttpError(view, request, errorResponse)
        if (request?.isForMainFrame != true || errorResponse == null) return
        if (errorResponse.statusCode >= 500) {
          onMainFrameError(
            WebErrorInfo(
              code = errorResponse.statusCode,
              description = errorResponse.reasonPhrase.ifBlank { "Server unavailable" },
              failingUrl = request.url?.toString() ?: LANDSLIDE_WATCH_PORTAL_URL,
              isOffline = !NetworkUtils.isNetworkConnected(context),
            ),
            view?.canGoBack() == true,
          )
        }
      }

      override fun doUpdateVisitedHistory(
        view: WebView?,
        url: String?,
        isReload: Boolean,
      ) {
        super.doUpdateVisitedHistory(view, url, isReload)
        onHistoryUpdated(view?.canGoBack() == true)
      }
    }

    webChromeClient = object : WebChromeClient() {
      override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        onProgressChanged(newProgress, view?.canGoBack() == true)
      }

      override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?,
      ): Boolean {
        return onShowFileChooser(filePathCallback, fileChooserParams)
      }
    }
  }
}

private fun openExternalUri(context: Context, uri: Uri) {
  val intent = Intent(Intent.ACTION_VIEW, uri).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(
      context,
      context.getString(R.string.no_browser_available),
      Toast.LENGTH_SHORT,
    ).show()
  }
}
