package com.example.ui

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThemePreference
import com.example.ui.components.FullscreenChatOverlay
import com.example.ui.components.KotaroTopBar
import com.example.ui.components.PortraitChatCard
import com.example.ui.components.PortraitTouchpadCard
import com.example.ui.state.KotaroWatchUiState
import com.example.ui.state.StreamLoadState
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.FullscreenPanelGlass
import com.example.ui.theme.IrisHighlight
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.LightBackground
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.VioletAccent
import com.example.webview.CustomVideoViewHost
import com.example.webview.KotaroWebViewController
import com.example.webview.KotaroWebViewHost

@Composable
fun KotaroWatchScreen(
    uiState: KotaroWatchUiState,
    viewModel: KotaroWatchViewModel,
    webViewController: KotaroWebViewController,
    modifier: Modifier = Modifier
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (uiState.themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    var nativeCustomView by remember { mutableStateOf<View?>(null) }

    BackHandler(
        enabled = uiState.isFullscreenChatOpen ||
            uiState.isTouchpadOpen ||
            uiState.isFullscreen ||
            uiState.canGoBack
    ) {
        when {
            uiState.isFullscreenChatOpen -> viewModel.closeFullscreenChat()
            uiState.isTouchpadOpen -> viewModel.closeTouchpad()
            uiState.isFullscreen -> {
                if (nativeCustomView != null) {
                    webViewController.hideCustomView()
                    nativeCustomView = null
                }
                viewModel.exitFullscreen()
            }
            else -> webViewController.goBack()
        }
    }

    val cozyBackground = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(DarkBackground, Color(0xFF1D172B))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(LightBackground, Color(0xFFECE2FA))
        )
    }

    val sendChatMessage = {
        val message = uiState.chatDraft.trim()
        if (message.isNotEmpty()) {
            webViewController.sendChatMessage(message)
            viewModel.clearChatDraft()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (uiState.isFullscreen) Brush.verticalGradient(listOf(Color(0xFF09070F), Color(0xFF09070F)))
                else cozyBackground
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!uiState.isFullscreen) {
                KotaroTopBar(
                    isDark = isDark,
                    isTouchpadOpen = uiState.isTouchpadOpen,
                    loadState = uiState.loadState,
                    onToggleTouchpad = { viewModel.toggleTouchpad() },
                    onToggleDarkMode = { viewModel.toggleDarkMode(isDark) },
                    onReload = {
                        viewModel.clearErrorForReload()
                        webViewController.reload()
                    },
                    onEnterFullscreen = { viewModel.enterFullscreen(nativeCustomView = false) }
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (uiState.isFullscreen) {
                            Modifier
                        } else {
                            Modifier
                                .navigationBarsPadding()
                                .imePadding()
                        }
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWidePortrait = !uiState.isFullscreen && maxWidth > 680.dp
                val isSplitPortrait = !uiState.isFullscreen &&
                    (uiState.roomBridgeState.isInRoom || uiState.isTouchpadOpen)
                val theaterShape = if (uiState.isFullscreen) {
                    RoundedCornerShape(0.dp)
                } else {
                    RoundedCornerShape(22.dp)
                }

                Column(
                    modifier = if (uiState.isFullscreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = if (isWidePortrait) 760.dp else maxWidth)
                            .padding(
                                horizontal = if (isWidePortrait) 20.dp else 10.dp,
                                vertical = 10.dp
                            )
                    },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val videoCardModifier = when {
                        uiState.isFullscreen -> Modifier.fillMaxSize()
                        isSplitPortrait -> {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = theaterShape,
                                    ambientColor = LavenderPrimary.copy(alpha = 0.22f),
                                    spotColor = LavenderPrimary.copy(alpha = 0.28f)
                                )
                                .clip(theaterShape)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                                    shape = theaterShape
                                )
                        }
                        else -> {
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 8.dp,
                                    shape = theaterShape,
                                    ambientColor = LavenderPrimary.copy(alpha = 0.2f),
                                    spotColor = LavenderPrimary.copy(alpha = 0.25f)
                                )
                                .clip(theaterShape)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                                    shape = theaterShape
                                )
                        }
                    }

                    val stageDesc = stringResource(R.string.cd_video_stage)
                    Surface(
                        modifier = videoCardModifier.semantics { contentDescription = stageDesc },
                        color = if (uiState.isFullscreen || isSplitPortrait) {
                            Color(0xFF09070F)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = theaterShape
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            KotaroWebViewHost(
                                url = uiState.streamUrl,
                                isDark = isDark,
                                isFullscreen = uiState.isFullscreen,
                                controller = webViewController,
                                onProgressChanged = viewModel::setLoadingProgress,
                                onPageReady = viewModel::markPageReady,
                                onPageError = viewModel::markError,
                                onCanGoBackChanged = viewModel::updateCanGoBack,
                                onEnterNativeCustomView = { view ->
                                    nativeCustomView = view
                                    viewModel.enterFullscreen(nativeCustomView = true)
                                },
                                onExitNativeCustomView = {
                                    nativeCustomView = null
                                    viewModel.exitFullscreen()
                                },
                                onRoomSnapshot = viewModel::updateRoomSnapshotFromJson,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("kotaro_webview_stage")
                            )

                            if (!uiState.isFullscreen && uiState.isTouchpadOpen) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val target = Offset(
                                        x = size.width * uiState.cursorX,
                                        y = size.height * uiState.cursorY
                                    )
                                    drawCircle(
                                        color = IrisHighlight.copy(alpha = 0.28f),
                                        radius = 14.dp.toPx(),
                                        center = target
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 5.dp.toPx(),
                                        center = target
                                    )
                                    drawCircle(
                                        color = LavenderPrimary,
                                        radius = 6.dp.toPx(),
                                        center = target,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                            }

                            val customView = nativeCustomView
                            if (uiState.isFullscreen && customView != null) {
                                CustomVideoViewHost(
                                    customView = customView,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (!uiState.isFullscreen && uiState.loadState is StreamLoadState.Loading) {
                                LinearProgressIndicator(
                                    progress = { (uiState.loadState.progress.coerceIn(5, 100)) / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .align(Alignment.TopCenter),
                                    color = VioletAccent,
                                    trackColor = SoftLavender.copy(alpha = 0.2f)
                                )
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = uiState.loadState is StreamLoadState.Loading && uiState.loadState.progress < 55,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                CozyLoadingOverlay()
                            }

                            if (uiState.loadState is StreamLoadState.Error) {
                                CozyErrorOverlay(
                                    detail = uiState.loadState.message,
                                    onRetry = {
                                        viewModel.clearErrorForReload()
                                        webViewController.reload()
                                    }
                                )
                            }
                        }
                    }

                    if (isSplitPortrait) {
                        if (uiState.isTouchpadOpen) {
                            PortraitTouchpadCard(
                                isDark = isDark,
                                onMoveBy = { dx, dy ->
                                    val (nx, ny) = viewModel.moveCursorBy(dx, dy)
                                    webViewController.moveRemoteMouse(nx, ny)
                                },
                                onLeftClick = {
                                    webViewController.clickRemoteMouse(
                                        uiState.cursorX,
                                        uiState.cursorY,
                                        rightButton = false
                                    )
                                },
                                onRightClick = {
                                    webViewController.clickRemoteMouse(
                                        uiState.cursorX,
                                        uiState.cursorY,
                                        rightButton = true
                                    )
                                },
                                onScrollBy = { deltaY ->
                                    webViewController.scrollRemoteMouse(
                                        uiState.cursorX,
                                        uiState.cursorY,
                                        deltaY = deltaY
                                    )
                                },
                                onToggleControl = {
                                    webViewController.toggleRemoteControl()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        } else {
                            PortraitChatCard(
                                isDark = isDark,
                                roomBridgeState = uiState.roomBridgeState,
                                draft = uiState.chatDraft,
                                onDraftChange = viewModel::updateChatDraft,
                                onSendMessage = sendChatMessage,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        if (uiState.isFullscreen) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(top = 14.dp, end = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(FullscreenPanelGlass.copy(alpha = 0.85f))
                    .border(
                        width = 1.dp,
                        color = SoftLavender.copy(alpha = 0.34f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        if (nativeCustomView != null) {
                            webViewController.hideCustomView()
                            nativeCustomView = null
                        }
                        viewModel.exitFullscreen()
                    },
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("exit_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = stringResource(R.string.cd_exit_fullscreen),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { viewModel.toggleFullscreenChat() },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (uiState.isFullscreenChatOpen) {
                                LavenderPrimary
                            } else {
                                Color.Transparent
                            },
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fullscreen_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = stringResource(R.string.cd_open_fullscreen_chat),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (!uiState.isFullscreenChatOpen && uiState.roomBridgeState.messages.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(VioletAccent)
                        )
                    }
                }
            }

            FullscreenChatOverlay(
                visible = uiState.isFullscreenChatOpen,
                roomBridgeState = uiState.roomBridgeState,
                draft = uiState.chatDraft,
                onDraftChange = viewModel::updateChatDraft,
                onSendMessage = sendChatMessage,
                onDismiss = viewModel::closeFullscreenChat
            )
        }
    }
}

@Composable
private fun CozyLoadingOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LiveTv,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.loading_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.loading_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CozyErrorOverlay(
    detail: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.error_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = detail.ifBlank { stringResource(R.string.error_subtitle) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("retry_connection_button")
            ) {
                Text(text = stringResource(R.string.action_retry))
            }
        }
    }
}
