package com.example.aichat.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aichat.data.model.Message
import com.example.aichat.ui.theme.AIChatTheme
import com.example.aichat.ui.viewmodel.ChatViewModel
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
  viewModel: ChatViewModel = viewModel()
) {
  val uiState by viewModel.uiState.collectAsState()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  // Show error snackbar
  LaunchedEffect(uiState.error) {
    uiState.error?.let { error ->
      snackbarHostState.showSnackbar(error)
      viewModel.clearError()
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "AI Chat",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold
            )
            if (uiState.isLoading) {
              Spacer(modifier = Modifier.width(12.dp))
              CircularProgressIndicator(
                modifier = Modifier.width(20.dp),
                strokeWidth = 2.dp
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.primary,
          titleContentColor = MaterialTheme.colorScheme.onPrimary
        )
      )
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
    modifier = Modifier.imePadding()
  ) { paddingValues ->
    ChatContent(
      messages = uiState.messages,
      isLoading = uiState.isLoading,
      onSendMessage = viewModel::sendMessage,
      modifier = Modifier.padding(paddingValues)
    )
  }
}

@Composable
private fun ChatContent(
  messages: List<Message>,
  isLoading: Boolean,
  onSendMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  var messageText by remember { mutableStateOf("") }
  val listState = rememberLazyListState()
  val keyboardController = LocalSoftwareKeyboardController.current

  // Auto scroll to bottom when new messages arrive
  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  Column(
    modifier = modifier.fillMaxSize()
  ) {
    // Messages list
    LazyColumn(
      state = listState,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (messages.isEmpty()) {
        item {
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Start a conversation with AI!",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center
            )
          }
        }
      } else {
        items(messages) { message ->
          MessageBubble(message = message)
        }
      }
    }

    // Input field
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.Bottom
    ) {
      OutlinedTextField(
        value = messageText,
        onValueChange = { messageText = it },
        placeholder = { Text("Type your message...") },
        modifier = Modifier.weight(1f),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(
          onSend = {
            if (messageText.isNotBlank() && !isLoading) {
              onSendMessage(messageText)
              messageText = ""
              keyboardController?.hide()
            }
          }
        ),
        maxLines = 3,
        shape = RoundedCornerShape(24.dp)
      )

      Spacer(modifier = Modifier.width(8.dp))

      IconButton(
        onClick = {
          if (messageText.isNotBlank() && !isLoading) {
            onSendMessage(messageText)
            messageText = ""
            keyboardController?.hide()
          }
        },
        enabled = messageText.isNotBlank() && !isLoading
      ) {
        Icon(
          Icons.AutoMirrored.Filled.Send,
          contentDescription = "Send message",
          tint = if (messageText.isNotBlank() && !isLoading) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          }
        )
      }
    }
  }
}

@Composable
private fun MessageBubble(
  message: Message,
  modifier: Modifier = Modifier
) {
  val dateFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = if (message.isFromUser) {
      Arrangement.End
    } else {
      Arrangement.Start
    }
  ) {
    Card(
      modifier = Modifier.widthIn(max = 280.dp),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(
        containerColor = if (message.isFromUser) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.surfaceVariant
        }
      )
    ) {
      Column(
        modifier = Modifier.padding(12.dp)
      ) {
        Text(
          text = if (message.isFromUser) "You" else "AI",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (message.isFromUser) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
          }
        )

        Text(
          text = message.text,
          style = MaterialTheme.typography.bodyMedium,
          color = if (message.isFromUser) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.padding(vertical = 4.dp)
        )

        Text(
          text = dateFormat.format(message.timestamp.toDate()),
          style = MaterialTheme.typography.labelSmall,
          color = if (message.isFromUser) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
          },
          modifier = Modifier.align(Alignment.End)
        )
      }
    }
  }
}
