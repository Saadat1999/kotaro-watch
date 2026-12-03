package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ThemePreference
import com.example.ui.KotaroWatchViewModel
import com.example.ui.state.KotaroWatchUiState
import com.example.ui.state.StreamLoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Kotaro Watch`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Kotaro Watch", appName)
    }

    @Test
    fun `initial state points to watch imrtl dev and system theme`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = KotaroWatchViewModel(app)
        val state = vm.uiState.value
        assertEquals(KotaroWatchUiState.WATCH_STREAM_URL, state.streamUrl)
        assertEquals(ThemePreference.SYSTEM, state.themePreference)
        assertFalse(state.isFullscreen)
        assertFalse(state.isFullscreenChatOpen)
    }

    @Test
    fun `fullscreen and chat panel transitions reset cleanly on exit`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = KotaroWatchViewModel(app)

        vm.enterFullscreen(nativeCustomView = false)
        assertTrue(vm.uiState.value.isFullscreen)

        vm.toggleFullscreenChat()
        assertTrue(vm.uiState.value.isFullscreenChatOpen)

        vm.exitFullscreen()
        assertFalse(vm.uiState.value.isFullscreen)
        assertFalse(vm.uiState.value.isFullscreenChatOpen)
    }

    @Test
    fun `room snapshot json updates chat messages and loading state`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = KotaroWatchViewModel(app)

        vm.setLoadingProgress(100)
        assertTrue(vm.uiState.value.loadState is StreamLoadState.Ready)

        vm.updateRoomSnapshotFromJson(
            """
            {
              "inRoom": true,
              "hasChatInput": true,
              "messages": [
                {"id": "1", "author": "Kotaro", "text": "Movie night ready!", "timestamp": "21:00"}
              ]
            }
            """.trimIndent()
        )

        val bridge = vm.uiState.value.roomBridgeState
        assertTrue(bridge.isInRoom)
        assertTrue(bridge.hasChatInput)
        assertEquals(1, bridge.messages.size)
        assertEquals("Kotaro", bridge.messages.first().author)
        assertEquals("Movie night ready!", bridge.messages.first().text)
    }
}
