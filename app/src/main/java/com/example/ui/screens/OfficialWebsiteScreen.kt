package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.example.R
import com.example.share.KuralShareTemplate
import com.example.share.ShareOutcome
import com.example.share.SocialShareEngine
import com.example.ui.components.SocialShareBottomSheet
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

const val OFFICIAL_WEBSITE_URL = KuralShareTemplate.OFFICIAL_WEBSITE_URL
private const val OFFICIAL_WEBSITE_HOST = KuralShareTemplate.OFFICIAL_WEBSITE_HOST

private fun isNetworkAvailable(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
        true
    }
}

/**
 * Classifies WebView navigation URLs so only the official HTTPS host loads in-app,
 * other http/https links launch safely in the system browser, and unsafe schemes are blocked.
 */
internal enum class WebsiteNavigationDecision {
    LOAD_IN_WEBVIEW,
    OPEN_EXTERNAL_BROWSER,
    BLOCK
}

internal fun classifyWebsiteUrl(rawUrl: String): WebsiteNavigationDecision {
    val parsed = try {
        Uri.parse(rawUrl)
    } catch (_: Exception) {
        return WebsiteNavigationDecision.BLOCK
    }
    val scheme = parsed.scheme?.lowercase() ?: return WebsiteNavigationDecision.BLOCK
    val host = parsed.host?.lowercase()
    return when {
        scheme == "https" && !host.isNullOrBlank() &&
            (host == OFFICIAL_WEBSITE_HOST || host.endsWith(".$OFFICIAL_WEBSITE_HOST")) -> {
            WebsiteNavigationDecision.LOAD_IN_WEBVIEW
        }
        (scheme == "https" || scheme == "http") && !host.isNullOrBlank() -> {
            WebsiteNavigationDecision.OPEN_EXTERNAL_BROWSER
        }
        else -> WebsiteNavigationDecision.BLOCK
    }
}

private fun openUrlSafelyInBrowser(context: Context, url: String): Boolean {
    val uri = try {
        url.toUri()
    } catch (_: Exception) {
        return false
    }
    val scheme = uri.scheme?.lowercase()
    if (scheme != "https" && scheme != "http") return false
    return try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            context.getString(R.string.website_no_browser_error),
            Toast.LENGTH_SHORT
        ).show()
        false
    } catch (_: SecurityException) {
        Toast.makeText(
            context,
            context.getString(R.string.website_no_browser_error),
            Toast.LENGTH_SHORT
        ).show()
        false
    }
}

private fun copyWebsiteLink(context: Context, url: String) {
    val outcome = SocialShareEngine.copyText(context, url, "Website URL")
    val msg = if (outcome is ShareOutcome.Copied) {
        context.getString(R.string.website_link_copied)
    } else {
        context.getString(R.string.msg_share_error)
    }
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficialWebsiteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val olaColors = LocalOlaichuvadiColors.current
    val websiteUrl = stringResource(R.string.official_website_url)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isOffline by remember { mutableStateOf(!isNetworkAvailable(context)) }
    var isLoading by remember { mutableStateOf(!isOffline) }
    var progressPercent by remember { mutableIntStateOf(0) }
    var errorMessage by remember {
        mutableStateOf(
            if (isOffline) context.getString(R.string.website_offline_desc) else null
        )
    }
    var currentUrl by remember { mutableStateOf(websiteUrl) }
    var canGoBackInWeb by remember { mutableStateOf(false) }
    var showAttributionDialog by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }

    // Android back navigation stays inside WebView history before leaving the screen
    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            errorMessage = null
            wv.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                webChromeClient = null
                webViewClient = WebViewClient()
                destroy()
            }
            webViewRef = null
        }
    }

    fun reloadLiveWebsite(clearCacheFirst: Boolean = false) {
        val online = isNetworkAvailable(context)
        isOffline = !online
        if (!online) {
            isLoading = false
            progressPercent = 0
            errorMessage = context.getString(R.string.website_offline_desc)
            return
        }
        errorMessage = null
        isLoading = true
        progressPercent = 10
        webViewRef?.let { wv ->
            if (clearCacheFirst) {
                wv.clearCache(true)
            }
            val target = currentUrl.takeIf {
                classifyWebsiteUrl(it) == WebsiteNavigationDecision.LOAD_IN_WEBVIEW
            } ?: websiteUrl
            wv.loadUrl(target)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.website_screen_title),
                            fontFamily = TamilSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.official_website_host),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            val wv = webViewRef
                            if (wv != null && wv.canGoBack()) {
                                errorMessage = null
                                wv.goBack()
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("website_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { reloadLiveWebsite(clearCacheFirst = true) },
                        modifier = Modifier.testTag("website_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.website_refresh),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { copyWebsiteLink(context, currentUrl) },
                        modifier = Modifier.testTag("website_copy_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.website_copy_link),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showShareSheet = true },
                        modifier = Modifier.testTag("website_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.website_share_link),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { openUrlSafelyInBrowser(context, currentUrl) },
                        modifier = Modifier.testTag("website_open_browser_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = stringResource(R.string.website_open_browser),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showAttributionDialog = true },
                        modifier = Modifier.testTag("website_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.website_info_button),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.website_attribution_copyright),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.about_location_value),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (canGoBackInWeb) {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    errorMessage = null
                                    webViewRef?.goBack()
                                },
                                modifier = Modifier.testTag("website_bottom_back_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_back),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = isLoading && errorMessage == null) {
                LinearProgressIndicator(
                    progress = { (progressPercent / 100f).coerceIn(0.05f, 1f) },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .testTag("website_progress_bar")
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("official_website_webview"),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            configureSecureLiveWebView(this)
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progressPercent = newProgress
                                    isLoading = newProgress in 1..99
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString() ?: return true
                                    return when (classifyWebsiteUrl(url)) {
                                        WebsiteNavigationDecision.LOAD_IN_WEBVIEW -> false
                                        WebsiteNavigationDecision.OPEN_EXTERNAL_BROWSER -> {
                                            openUrlSafelyInBrowser(ctx, url)
                                            true
                                        }
                                        WebsiteNavigationDecision.BLOCK -> true
                                    }
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    super.onPageStarted(view, url, favicon)
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                    }
                                    errorMessage = null
                                    isLoading = true
                                    canGoBackInWeb = view?.canGoBack() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                    }
                                    isLoading = false
                                    progressPercent = 100
                                    canGoBackInWeb = view?.canGoBack() == true
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        errorMessage = ctx.getString(R.string.website_error_desc)
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    super.onReceivedHttpError(view, request, errorResponse)
                                    if (request?.isForMainFrame == true &&
                                        (errorResponse?.statusCode ?: 0) >= 400
                                    ) {
                                        isLoading = false
                                        errorMessage = ctx.getString(R.string.website_error_desc)
                                    }
                                }

                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    // Never bypass TLS certificate errors
                                    handler?.cancel()
                                    isLoading = false
                                    errorMessage = ctx.getString(R.string.website_ssl_error_desc)
                                }
                            }
                            webViewRef = this
                            // Load live official website directly when network is available
                            if (!isOffline) {
                                loadUrl(websiteUrl)
                            }
                        }
                    }
                )

                // Subtle loading badge during initial connection
                if (isLoading && progressPercent < 35 && errorMessage == null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                            .testTag("website_loading_overlay")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.website_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Graceful connection error overlay
                errorMessage?.let { message ->
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("website_error_state")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(
                                    if (isOffline) R.string.website_offline_title
                                    else R.string.website_error_title
                                ),
                                fontFamily = TamilSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = { reloadLiveWebsite(clearCacheFirst = true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("website_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.website_retry))
                                }
                                OutlinedButton(
                                    onClick = { openUrlSafelyInBrowser(context, websiteUrl) },
                                    modifier = Modifier.testTag("website_error_browser_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.website_open_browser))
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            HorizontalDivider(color = olaColors.hairline)
                            Spacer(modifier = Modifier.height(14.dp))
                            WebsiteAttributionDetailsBlock(websiteUrl = websiteUrl)
                        }
                    }
                }
            }
        }
    }

    if (showAttributionDialog) {
        AlertDialog(
            onDismissRequest = { showAttributionDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.website_info_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    WebsiteAttributionDetailsBlock(websiteUrl = websiteUrl)
                    Text(
                        text = stringResource(R.string.website_live_updates_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAttributionDialog = false },
                    modifier = Modifier.testTag("website_info_close_button")
                ) {
                    Text(text = stringResource(R.string.audio_close_sheet))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAttributionDialog = false
                        openUrlSafelyInBrowser(context, websiteUrl)
                    }
                ) {
                    Text(text = stringResource(R.string.website_open_browser))
                }
            }
        )
    }

    if (showShareSheet) {
        SocialShareBottomSheet(
            kural = null,
            websiteUrl = currentUrl,
            onDismiss = { showShareSheet = false },
            onFeedback = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureSecureLiveWebView(webView: WebView) {
    webView.settings.apply {
        // Required by the public reading website to load JSON collections & search interactively
        javaScriptEnabled = true
        // Required for localStorage bookmarks on the public reading website
        domStorageEnabled = true
        // Harden against local file/content access and mixed HTTP resources
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        setSupportMultipleWindows(false)
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        cacheMode = WebSettings.LOAD_DEFAULT
    }
}

@Composable
private fun WebsiteAttributionDetailsBlock(websiteUrl: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AttributionLine(
            label = stringResource(R.string.website_attribution_project_label),
            value = stringResource(R.string.about_project_name)
        )
        AttributionLine(
            label = stringResource(R.string.website_attribution_creator_label),
            value = stringResource(R.string.about_creator_value)
        )
        AttributionLine(
            label = stringResource(R.string.website_attribution_location_label),
            value = "${stringResource(R.string.about_location_value)}\n${stringResource(R.string.website_attribution_location_en)}"
        )
        AttributionLine(
            label = stringResource(R.string.website_attribution_url_label),
            value = websiteUrl
        )
        Text(
            text = stringResource(R.string.website_attribution_copyright),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AttributionLine(
    label: String,
    value: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
