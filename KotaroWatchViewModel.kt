package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ThemePreference
import com.example.data.ThemePreferencesRepository
import com.example.ui.state.ChatMessageItem
import com.example.ui.state.KotaroWatchUiState
import com.example.ui.state.RoomBridgeState
import com.example.ui.state.StreamLoadState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class KotaroWatchViewModel(application: Application) : AndroidViewModel(application) {

    private val themeRepository = ThemePreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(KotaroWatchUiState())
    val uiState: StateFlow<KotaroWatchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            themeRepository.themePreference.collect { preference ->
                _uiState.update { it.copy(themePreference = preference) }
            }
        }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
        viewModelScope.launch {
            themeRepository.setThemePreference(next)
        }
    }

    fun toggleTouchpad() {
        _uiState.update { it.copy(isTouchpadOpen = !it.isTouchpadOpen) }
    }

    fun closeTouchpad() {
        _uiState.update { it.copy(isTouchpadOpen = false) }
    }

    fun moveCursorBy(dxFraction: Float, dyFraction: Float): Pair<Float, Float> {
        var nextX = 0.5f
        var nextY = 0.5f
        _uiState.update { current ->
            nextX = (current.cursorX + dxFraction).coerceIn(0.01f, 0.99f)
            nextY = (current.cursorY + dyFraction).coerceIn(0.01f, 0.99f)
            current.copy(cursorX = nextX, cursorY = nextY)
        }
        return nextX to nextY
    }

    fun setLoadingProgress(progress: Int) {
        _uiState.update { current ->
            if (current.loadState is StreamLoadState.Error && progress < 100) {
                current
            } else if (progress >= 100) {
                current.copy(loadState = StreamLoadState.Ready)
            } else {
                current.copy(loadState = StreamLoadState.Loading(progress))
            }
        }
    }

    fun markPageReady() {
        _uiState.update { it.copy(loadState = StreamLoadState.Ready) }
    }

    fun markError(description: String) {
        _uiState.update { it.copy(loadState = StreamLoadState.Error(description)) }
    }

    fun clearErrorForReload() {
        _uiState.update { it.copy(loadState = StreamLoadState.Loading(10)) }
    }

    fun updateCanGoBack(canGoBack: Boolean) {
        _uiState.update { it.copy(canGoBack = canGoBack) }
    }

    fun enterFullscreen(nativeCustomView: Boolean = false) {
        _uiState.update {
            it.copy(
                isFullscreen = true,
                isNativeCustomViewActive = nativeCustomView,
                isFullscreenChatOpen = false,
                isTouchpadOpen = false
            )
        }
    }

    fun exitFullscreen() {
        _uiState.update {
            it.copy(
                isFullscreen = false,
                isFullscreenChatOpen = false,
                isNativeCustomViewActive = false
            )
        }
    }

    fun openFullscreenChat() {
        _uiState.update { it.copy(isFullscreenChatOpen = true) }
    }

    fun closeFullscreenChat() {
        _uiState.update { it.copy(isFullscreenChatOpen = false) }
    }

    fun toggleFullscreenChat() {
        _uiState.update { it.copy(isFullscreenChatOpen = !it.isFullscreenChatOpen) }
    }

    fun updateChatDraft(draft: String) {
        _uiState.update { it.copy(chatDraft = draft) }
    }

    fun clearChatDraft() {
        _uiState.update { it.copy(chatDraft = "") }
    }

    fun updateRoomSnapshotFromJson(payloadJson: String) {
        runCatching {
            val json = JSONObject(payloadJson)
            val isInRoom = json.optBoolean("inRoom", false)
            val hasChatInput = json.optBoolean("hasChatInput", false)
            val rawArray = json.optJSONArray("messages") ?: JSONArray()
            val parsedMessages = buildList(rawArray.length()) {
                for (i in 0 until rawArray.length()) {
                    val item = rawArray.optJSONObject(i) ?: continue
                    val text = item.optString("text", "").trim()
                    if (text.isNotEmpty()) {
                        add(
                            ChatMessageItem(
                                id = item.optString("id", "msg_$i"),
                                author = item.optString("author", "").ifBlank { "Guest" },
                                text = text,
                                timestamp = item.optString("timestamp", "")
                            )
                        )
                    }
                }
            }
            _uiState.update {
                it.copy(
                    roomBridgeState = RoomBridgeState(
                        isInRoom = isInRoom,
                        hasChatInput = hasChatInput,
                        messages = parsedMessages
                    )
                )
            }
        }
    }
}
