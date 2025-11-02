package com.example.chatapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.chatapp.data.model.EncryptionType
import com.example.chatapp.ui.theme.CaesarColor
import com.example.chatapp.ui.theme.TranspositionColor
import com.example.chatapp.ui.theme.VigenereColor


@Composable
fun EncryptionSelector(
    currentType: EncryptionType,
    currentKey: String,
    onEncryptionSelected: (EncryptionType, String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf(currentType) }
    var key by remember { mutableStateOf(currentKey) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = { showDialog = true }) {
            Icon(
                imageVector = if (currentType != EncryptionType.NONE)
                    Icons.Default.Lock
                else
                    Icons.Default.LockOpen,
                contentDescription = "Encryption",
                tint = if (currentType != EncryptionType.NONE)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }

        if (currentType != EncryptionType.NONE) {
            Text(
                text = currentType.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f) // ← Limite la hauteur à 85%
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    // Header (non-scrollable)
                    Text(
                        text = "🔐 Configuration du chiffrement",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Text(
                        text = "Choisissez l'algorithme de chiffrement",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // Scrollable content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()) // ← Ajout du scroll
                    ) {
                        // Encryption type options
                        EncryptionType.values().forEach { type ->
                            EncryptionOption(
                                type = type,
                                isSelected = selectedType == type,
                                onClick = { selectedType = type }
                            )
                        }

                        // Key input (if needed)
                        if (selectedType != EncryptionType.NONE) {
                            Spacer(modifier = Modifier.height(16.dp))

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = "Configuration",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = key,
                                        onValueChange = { key = it },
                                        label = { Text(getKeyLabel(selectedType)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        supportingText = {
                                            Text(getKeyHint(selectedType))
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = getEncryptionDescription(selectedType),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Buttons (non-scrollable)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDialog = false }) {
                            Text("Annuler")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onEncryptionSelected(selectedType, key)
                                showDialog = false
                            }
                        ) {
                            Text("Appliquer")
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun EncryptionOption(
    type: EncryptionType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val color = when (type) {
        EncryptionType.NONE -> MaterialTheme.colorScheme.onSurface
        EncryptionType.CAESAR -> CaesarColor
        EncryptionType.VIGENERE -> VigenereColor
        EncryptionType.TRANSPOSITION -> TranspositionColor
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                color.copy(alpha = 0.1f)
            else
                MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected)
            CardDefaults.outlinedCardBorder().copy(width = 2.dp)
        else
            CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = color
                )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (type == EncryptionType.NONE) "🔓" else "🔒",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = type.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) color else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (type != EncryptionType.NONE) {
                    Text(
                        text = getShortDescription(type),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun getKeyLabel(type: EncryptionType): String {
    return when (type) {
        EncryptionType.CAESAR -> "Décalage"
        EncryptionType.VIGENERE -> "Mot clé"
        EncryptionType.TRANSPOSITION -> "Nombre de colonnes"
        else -> ""
    }
}

private fun getKeyHint(type: EncryptionType): String {
    return when (type) {
        EncryptionType.CAESAR -> "Nombre entre 1 et 25 (ex: 3)"
        EncryptionType.VIGENERE -> "Mot en lettres uniquement (ex: SECRET)"
        EncryptionType.TRANSPOSITION -> "Nombre entre 2 et 10 (ex: 4)"
        else -> ""
    }
}

private fun getShortDescription(type: EncryptionType): String {
    return when (type) {
        EncryptionType.CAESAR -> "Décalage de lettres simple"
        EncryptionType.VIGENERE -> "Chiffrement par substitution"
        EncryptionType.TRANSPOSITION -> "Réorganisation des caractères"
        else -> ""
    }
}

private fun getEncryptionDescription(type: EncryptionType): String {
    return when (type) {
        EncryptionType.CAESAR -> "Le chiffre de César décale chaque lettre d'un nombre fixe de positions dans l'alphabet."
        EncryptionType.VIGENERE -> "Le chiffre de Vigenère utilise un mot clé pour chiffrer le message de manière plus sécurisée."
        EncryptionType.TRANSPOSITION -> "Le chiffrement par transposition réorganise les lettres selon un nombre de colonnes."
        else -> ""
    }
}