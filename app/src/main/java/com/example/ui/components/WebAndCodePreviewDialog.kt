package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.skills.StagehandSkill
import com.example.ui.chat.PreviewPayload
import com.example.ui.strings.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebAndCodePreviewDialog(
    payload: PreviewPayload,
    strings: AppStrings,
    onAskAiWithDom: ((url: String, domJson: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var pageTitle by remember(payload) {
        mutableStateOf(
            when (payload) {
                is PreviewPayload.HtmlCode -> payload.title
                is PreviewPayload.WebUrl -> payload.url
            }
        )
    }
    var currentUrl by remember(payload) {
        mutableStateOf((payload as? PreviewPayload.WebUrl)?.url.orEmpty())
    }
    var isLoading by remember(payload) { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var observedDomJson by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (payload is PreviewPayload.WebUrl) {
                                        Icons.Outlined.Public
                                    } else {
                                        Icons.Outlined.Code
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = strings.livePreviewTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pageTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            if (payload is PreviewPayload.WebUrl && onAskAiWithDom != null) {
                                TextButton(
                                    onClick = {
                                        webViewRef?.evaluateJavascript(StagehandSkill.buildDomObserverScript()) { raw ->
                                            val decoded = decodeEvaluateJsString(raw)
                                            if (!decoded.isNullOrBlank()) {
                                                observedDomJson = decoded
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("stagehand_webview_observe_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.TravelExplore,
                                        contentDescription = strings.stagehandObserveBtn,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Stagehand",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            IconButton(
                                onClick = { webViewRef?.reload() },
                                modifier = Modifier.testTag("preview_reload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Reload"
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("preview_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.closePreview
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    AnimatedVisibility(visible = observedDomJson != null) {
                        val jsonStr = observedDomJson.orEmpty()
                        val prettyPreview = remember(jsonStr) { formatObservedSummary(jsonStr) }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Stagehand DOM Observation",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { observedDomJson = null },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = strings.closePreview,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 170.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = prettyPreview,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (onAskAiWithDom != null) {
                                    Button(
                                        onClick = {
                                            val targetUrl = currentUrl.ifBlank { pageTitle }
                                            onAskAiWithDom(targetUrl, jsonStr)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("stagehand_send_dom_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.stagehandAskAiWithDom)
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                        return scheme != "http" && scheme != "https"
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        if (!url.isNullOrBlank()) currentUrl = url
                                        view?.title?.takeIf { it.isNotBlank() }?.let {
                                            pageTitle = it
                                        }
                                    }
                                }
                                webViewRef = this
                                when (payload) {
                                    is PreviewPayload.WebUrl -> loadUrl(payload.url)
                                    is PreviewPayload.HtmlCode -> {
                                        val html = wrapHtmlSnippet(payload.html)
                                        loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }
}

private fun decodeEvaluateJsString(raw: String?): String? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return try {
        org.json.JSONTokener(raw).nextValue()?.toString()
    } catch (_: Exception) {
        raw.trim('"')
    }
}

private fun formatObservedSummary(jsonStr: String): String {
    return try {
        val obj = JSONObject(jsonStr)
        val elements = obj.optJSONArray("elements")
        buildString {
            appendLine("Title: ${obj.optString("title")}")
            if (elements != null) {
                appendLine("Interactive Elements (${elements.length()}):")
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    appendLine("• <${el.optString("tag")}> ${el.optString("label")} [${el.optString("hint")}]")
                }
            }
        }
    } catch (_: Exception) {
        jsonStr.take(1200)
    }
}

private fun wrapHtmlSnippet(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.contains("<html", ignoreCase = true) || trimmed.contains("<!doctype", ignoreCase = true)) {
        return trimmed
    }
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <style>
                body {
                    margin: 16px;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                    background: #0f172a;
                    color: #f8fafc;
                }
            </style>
        </head>
        <body>
            $trimmed
        </body>
        </html>
    """.trimIndent()
}
