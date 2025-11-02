package com.example.chatapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chatapp.data.model.EncryptionType
import com.example.chatapp.data.model.Message
import com.example.chatapp.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
@Composable
fun MessageBubble(message: Message) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = if (message.isOwn) Alignment.End else Alignment.Start
    ) {
        // Sender name (only for other users)
        if (!message.isOwn) {
            Text(
                text = message.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                modifier = Modifier.padding(start = 12.dp, bottom = 2.dp)
            )
        }

        // Message bubble
        Box(
            modifier = Modifier
                .background(
                    color = if (message.isOwn) ChatBubbleOwn else ChatBubbleOther,
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (message.isOwn) 18.dp else 4.dp,
                        bottomEnd = if (message.isOwn) 4.dp else 18.dp
                    )
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column {
                // Encryption badge
                if (message.encryptionType != EncryptionType.NONE) {
                    EncryptionBadge(message.encryptionType)
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Message content
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isOwn) Color.White else Color.Black
                )

                // Timestamp and read status
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatTimestamp(message.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isOwn) Color.White.copy(alpha = 0.7f) else Color.Gray
                    )

                    // Read status (only for own messages)
                    if (message.isOwn) {
                        ReadStatusIndicator(isRead = message.isRead)
                    }
                }
            }
        }
    }
}

@Composable
fun ReadStatusIndicator(isRead: Boolean) {
    Text(
        text = if (isRead) "✓✓" else "✓",
        style = MaterialTheme.typography.labelSmall,
        color = if (isRead) Color(0xFF34C759) else Color.White.copy(alpha = 0.7f),
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun EncryptionBadge(type: EncryptionType) {
    val color = when (type) {
        EncryptionType.CAESAR -> CaesarColor
        EncryptionType.VIGENERE -> VigenereColor
        EncryptionType.TRANSPOSITION -> TranspositionColor
        else -> Color.Gray
    }

    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = "🔒 ${type.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp * 1000))
}