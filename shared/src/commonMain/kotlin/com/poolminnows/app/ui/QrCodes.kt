package com.poolminnows.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.poolminnows.app.PlayerCode
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import org.publicvalue.multiplatform.qrcode.CodeType
import org.publicvalue.multiplatform.qrcode.ScannerWithPermissions

/** Shows the player's own code for an opponent to scan. */
@Composable
fun MyCodeDialog(playerId: String, displayName: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text(displayName) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Dark modules on white with a quiet zone: what camera scanners read best.
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp),
                ) {
                    Image(
                        painter = rememberQrCodePainter(PlayerCode.encode(playerId)),
                        contentDescription = "Player code for $playerId",
                        modifier = Modifier.size(220.dp),
                    )
                }
                Text(
                    "Player id: $playerId\nYour opponent scans this to play you.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

/** Camera viewfinder that returns the first valid Minnows player id it sees. */
@Composable
fun ScanCodeDialog(onScanned: (playerId: String) -> Unit, onDismiss: () -> Unit) {
    var notAPlayerCode by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Scan opponent's code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                ) {
                    ScannerWithPermissions(
                        modifier = Modifier.fillMaxWidth().height(300.dp),
                        types = listOf(CodeType.QR),
                        enableTorch = false,
                        permissionText = "Minnows needs the camera to scan player codes.",
                        onScanned = { text ->
                            val playerId = PlayerCode.decode(text)
                            if (playerId != null) {
                                onScanned(playerId)
                                true
                            } else {
                                notAPlayerCode = true
                                false // keep scanning
                            }
                        },
                    )
                }
                Text(
                    if (notAPlayerCode) "That QR code isn't a Minnows player code." else "Point the camera at their Minnows code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (notAPlayerCode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
