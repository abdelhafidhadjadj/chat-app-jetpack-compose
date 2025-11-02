package com.example.chatapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.chatapp.data.model.EncryptionType
import com.example.chatapp.data.model.Room
import com.example.chatapp.ui.components.EncryptionSelector
import com.example.chatapp.ui.components.MessageBubble
import com.example.chatapp.ui.components.TypingIndicator
import com.example.chatapp.viewmodel.ChatViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    room: Room,
    userId: String,
    username: String,
    onBackClick: () -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var messageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(userId, room.id) {
        viewModel.setUser(userId, username, room.id)
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            coroutineScope.launch {
                listState.animateScrollToItem(uiState.messages.size - 1)
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(room.name)
                            if (uiState.selectedEncryption != EncryptionType.NONE) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = when (uiState.selectedEncryption) {
                                        EncryptionType.CAESAR -> com.example.chatapp.ui.theme.CaesarColor
                                        EncryptionType.VIGENERE -> com.example.chatapp.ui.theme.VigenereColor
                                        EncryptionType.TRANSPOSITION -> com.example.chatapp.ui.theme.TranspositionColor
                                        else -> MaterialTheme.colorScheme.primary
                                    }.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "🔒 ${uiState.selectedEncryption.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${uiState.messages.size} messages",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 3.dp
            ) {
                Column {
                    // NOUVEAU: Typing indicator
                    TypingIndicator(typingUsers = uiState.typingUsers)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        EncryptionSelector(
                            currentType = uiState.selectedEncryption,
                            currentKey = uiState.encryptionKey,
                            onEncryptionSelected = { type, key ->
                                viewModel.setEncryption(type, key)
                            }
                        )

                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { newText ->
                                val wasEmpty = messageText.isEmpty()
                                val isEmpty = newText.isEmpty()

                                messageText = newText

                                // NOUVEAU: Send typing indicator
                                if (wasEmpty && !isEmpty) {
                                    // Started typing
                                    viewModel.onTypingChanged(true)
                                } else if (!wasEmpty && isEmpty) {
                                    // Stopped typing
                                    viewModel.onTypingChanged(false)
                                } else if (!isEmpty) {
                                    // Still typing (refresh timer)
                                    viewModel.onTypingChanged(true)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            placeholder = { Text("Message...") },
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4
                        )

                        IconButton(
                            onClick = {
                                if (messageText.isNotBlank()) {
                                    viewModel.sendMessage(messageText.trim())
                                    messageText = ""
                                    viewModel.onTypingChanged(false)  // NOUVEAU: Stop typing
                                }
                            },
                            enabled = messageText.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Envoyer",
                                tint = if (messageText.isNotBlank())
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (uiState.messages.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Aucun message",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Envoyez le premier message!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    itemsIndexed(uiState.messages) { index, message ->
                        MessageBubble(message = message)

                        // NOUVEAU: Mark as read when visible
                        LaunchedEffect(message.id) {
                            if (!message.isOwn && !message.isRead) {
                                // Small delay to ensure message is actually visible
                                delay(500)
                                viewModel.markMessageAsRead(message.id)
                            }
                        }
                    }
                }
            }
        }
    }
}