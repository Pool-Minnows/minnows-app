package com.poolminnows.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poolminnows.app.PLAYER_ID
import com.poolminnows.app.defaultServerUrl

/** Development sign-in: the API trusts the player id until real login exists. */
@Composable
fun SignInScreen(onSignIn: (serverUrl: String, playerId: String, displayName: String) -> Unit) {
    var server by rememberSaveable { mutableStateOf(defaultServerUrl) }
    var playerId by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val validId = PLAYER_ID.matches(playerId.trim())

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Image(MinnowsLogo, contentDescription = "Minnows logo", modifier = Modifier.size(96.dp))
        Text("Minnows", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Track your pool record and rating.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(server, { server = it }, label = { Text("Server") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            playerId, { playerId = it },
            label = { Text("Player id") },
            supportingText = { Text("Letters, numbers, - and _. Opponents use it to find you.") },
            isError = playerId.isNotEmpty() && !validId,
            keyboardOptions = PlayerIdKeyboard,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(name, { name = it }, label = { Text("Display name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSignIn(server, playerId, name) }, enabled = validId, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Continue")
        }
        Text(
            "Development mode: no password yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
