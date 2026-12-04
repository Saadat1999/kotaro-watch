package com.example.ui.state

import com.example.data.ThemePreference

sealed interface StreamLoadState {
    data class Loading(val progress: Int = 0) : StreamLoadState
    data object Ready : StreamLoadState
    data class Error(val message: String) : StreamLoadState
}

data class ChatMessageItem(
    val id: String,
    val author: String,
    val text: String,
    val timestamp: String
)

data class RoomBridgeState(
    val isInRoom: Boolean = false,
    val hasChatInput: Boolean = false,
    val messages: List<ChatMessageItem> = emptyList()
)

data class KotaroWatchUiState(
    val streamUrl: String = WATCH_STREAM_URL,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val loadState: StreamLoadState = StreamLoadState.Loading(0),
    val isFullscreen: Boolean = false,
    val isFullscreenChatOpen: Boolean = false,
    val isTouchpadOpen: Boolean = false,
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val isNativeCustomViewActive: Boolean = false,
    val canGoBack: Boolean = false,
    val roomBridgeState: RoomBridgeState = RoomBridgeState(),
    val chatDraft: String = ""
) {
    companion object {
        const val WATCH_STREAM_URL = "https://watch.imrtl.dev"
    }
}
