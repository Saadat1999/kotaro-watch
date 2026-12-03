package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.state.ChatMessageItem
import com.example.ui.state.RoomBridgeState
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.FullscreenPanelGlass
import com.example.ui.theme.IrisHighlight
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.VioletAccent

@Composable
fun FullscreenChatOverlay(
    visible: Boolean,
    roomBridgeState: RoomBridgeState,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val panelWidth = (maxWidth * 0.44f).coerceIn(280.dp, 360.dp)

        if (visible) {
            val scrimDescription = stringResource(R.string.cd_dismiss_chat_scrim)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f))
                    .semantics { contentDescription = scrimDescription }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("fullscreen_chat_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(),
            exit = slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth }
            ) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val panelShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
            Surface(
                modifier = Modifier
                    .width(panelWidth)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .imePadding()
                    .clip(panelShape)
                    .border(
                        width = 1.dp,
                        color = SoftLavender.copy(alpha = 0.30f),
                        shape = panelShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                color = FullscreenPanelGlass,
                shape = panelShape
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(VioletAccent)
                            )
                            Text(
                                text = stringResource(R.string.fullscreen_chat_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_fullscreen_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_fullscreen_chat),
                                tint = SoftLavender
                            )
                        }
                    }

                    HorizontalDivider(color = SoftLavender.copy(alpha = 0.16f))

                    val listState = rememberLazyListState()
                    LaunchedEffect(roomBridgeState.messages.size) {
                        if (roomBridgeState.messages.isNotEmpty()) {
                            listState.animateScrollToItem(roomBridgeState.messages.lastIndex)
                        }
                    }

                    if (roomBridgeState.messages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = SoftLavender.copy(alpha = 0.7f),
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = if (roomBridgeState.isInRoom) {
                                        stringResource(R.string.fullscreen_chat_empty)
                                    } else {
                                        stringResource(R.string.fullscreen_chat_unavailable)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftLavender.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = roomBridgeState.messages,
                                key = { it.id }
                            ) { msg ->
                                FullscreenChatMessageCard(message = msg)
                            }
                        }
                    }

                    HorizontalDivider(color = SoftLavender.copy(alpha = 0.16f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = onDraftChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.fullscreen_chat_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftLavender.copy(alpha = 0.65f)
                                )
                            },
                            singleLine = true,
                            enabled = roomBridgeState.hasChatInput,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSendMessage() }),
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.72f),
                                unfocusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.56f),
                                focusedBorderColor = VioletAccent,
                                unfocusedBorderColor = SoftLavender.copy(alpha = 0.25f),
                                cursorColor = IrisHighlight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fullscreen_chat_input")
                        )

                        IconButton(
                            onClick = onSendMessage,
                            enabled = roomBridgeState.hasChatInput && draft.isNotBlank(),
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = LavenderPrimary,
                                contentColor = Color.White,
                                disabledContainerColor = DarkSurfaceVariant.copy(alpha = 0.4f),
                                disabledContentColor = SoftLavender.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fullscreen_chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_message),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenChatMessageCard(message: ChatMessageItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DarkSurfaceVariant.copy(alpha = 0.64f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message.author,
                style = MaterialTheme.typography.labelMedium,
                color = IrisHighlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (message.timestamp.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftLavender.copy(alpha = 0.6f)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.94f)
        )
    }
}
