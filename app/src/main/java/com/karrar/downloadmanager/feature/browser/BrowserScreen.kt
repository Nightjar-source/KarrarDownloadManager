package com.karrar.downloadmanager.feature.browser

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.karrar.downloadmanager.R

/**
 * Internal, read-only browser for browsing to a PUBLIC page and then handing
 * the current URL to the on-device engine with a floating download button.
 *
 * Security posture is unchanged: no cookie sharing with the extractor, no
 * login persistence, no DRM, no anti-bot/age-gate bypass. Cookies collected in
 * this WebView are NOT passed to `YoutubeDL`; only the final public URL is. The
 * engine still refuses content the site restricts. No external backend server.
 */
@Composable
fun BrowserScreen(
    startUrl: String,
    onHome: () -> Unit,
    onDownloadCurrentUrl: (String) -> Unit,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var address by remember { mutableStateOf(startUrl.ifBlank { "https://www.google.com" }) }
    var currentUrl by remember { mutableStateOf(address) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(onClick = { webViewRef?.let { if (it.canGoBack()) it.goBack() } }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.browser_back))
                    }
                    IconButton(onClick = { webViewRef?.let { if (it.canGoForward()) it.goForward() } }) {
                        Icon(Icons.Filled.ArrowForward, contentDescription = stringResource(R.string.browser_forward))
                    }
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.browser_reload))
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        label = { Text(stringResource(R.string.browser_address)) },
                    )
                    IconButton(
                        onClick = {
                            val target = address.trim().let { a ->
                                when {
                                    a.startsWith("http://", true) || a.startsWith("https://", true) -> a
                                    a.isBlank() -> "https://www.google.com"
                                    else -> "https://$a"
                                }
                            }
                            webViewRef?.loadUrl(target)
                        },
                    ) { Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.browser_go)) }
                }
            }

            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        @SuppressLint("SetJavaScriptEnabled")
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        // No credential persistence, no engine cookie sharing.
                        settings.saveFormData = false
                        CookieManager.getInstance().setAcceptCookie(true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String?) {
                                currentUrl = url ?: currentUrl
                                address = url ?: address
                                canGoBack = view.canGoBack()
                                canGoForward = view.canGoForward()
                            }
                        }
                        loadUrl(address)
                        webViewRef = this
                    }
                },
                update = { webViewRef = it },
            )
        }

        ExtendedFloatingActionButton(
            onClick = { onDownloadCurrentUrl(currentUrl.ifBlank { address }) },
            shape = RoundedCornerShape(50),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            icon = { Icon(Icons.Filled.Download, contentDescription = null) },
            text = { Text(stringResource(R.string.browser_download)) },
        )
    }
}
