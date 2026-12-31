package com.enginex.remote.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebConsoleScreen(
    state: AppUiState,
    vm: MainViewModel
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Web Console :8080, 1 = RMX Studio :17840
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val targetUrl = remember(state.ip, mode) {
        when (mode) {
            1 -> "http://${state.ip}:17840/"
            else -> "http://${state.ip}:8080/"
        }
    }

    LaunchedEffect(state.ip, state.connected) {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        vm.api.cookieJar.rawCookiesForHost(state.ip).forEach { raw ->
            cm.setCookie("http://${state.ip}:8080", raw)
        }
        cm.flush()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactilePad(
                label = "Web Console :8080",
                active = mode == 0,
                accent = BoothColors.Cyan,
                onClick = { mode = 0 },
                height = 38.dp,
                modifier = Modifier.weight(1f)
            )
            TactilePad(
                label = "RMX Studio :17840",
                active = mode == 1,
                accent = BoothColors.CueAmber,
                onClick = { mode = 1 },
                height = 38.dp,
                modifier = Modifier.weight(1f)
            )
            TactilePad(
                label = "",
                icon = Icons.Rounded.Refresh,
                active = false,
                accent = BoothColors.Teal,
                onClick = { webViewRef?.reload() },
                height = 38.dp,
                modifier = Modifier.width(42.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(BoothColors.Surface)
                .border(1.dp, BoothColors.Border, RoundedCornerShape(18.dp))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = true
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        loadUrl(targetUrl)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    if (wv.url != targetUrl && !(wv.url?.startsWith(targetUrl) == true)) {
                        wv.loadUrl(targetUrl)
                    }
                }
            )
        }
    }
}
