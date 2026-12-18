package com.poolminnows.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.poolminnows.app.MAX_DISPLAY_NAME
import com.poolminnows.app.MIN_PASSWORD
import com.poolminnows.app.api.Session

/** Settings: display name, reset email, password, log out. */
@Composable
fun SettingsScreen(
    session: Session,
    email: String?,
    busy: Boolean,
    onSaveDisplayName: (String) -> Unit,
    onSaveEmail: (email: String, currentPassword: String, onSaved: () -> Unit) -> Unit,
    onChangePassword: (current: String, new: String, onChanged: () -> Unit) -> Unit,
    onLogOut: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsCard("Display name") {
            var name by rememberSaveable(session.displayName) { mutableStateOf(session.displayName) }
            val trimmed = name.trim()
            Text(
                "Username: ${session.playerId}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                name, { name = it.take(MAX_DISPLAY_NAME) },
                label = { Text("Display name") },
                supportingText = { Text("What other players see in rankings and results.") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSaveDisplayName(trimmed) },
                enabled = !busy && trimmed.isNotEmpty() && trimmed != session.displayName,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
        }

        SettingsCard("Email") {
            var address by rememberSaveable(email) { mutableStateOf(email.orEmpty()) }
            var current by rememberSaveable { mutableStateOf("") }
            val trimmed = address.trim()
            val valid = trimmed.isEmpty() || EMAIL.matches(trimmed)
            OutlinedTextField(
                address, { address = it },
                label = { Text("Email") },
                supportingText = {
                    Text(if (email == null) "Add one so you can reset your password if you forget it." else "Where password reset codes go. Leave blank to remove.")
                },
                isError = !valid,
                keyboardOptions = EmailKeyboard,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.EmailAddress },
            )
            PasswordField(current, { current = it }, label = "Current password", contentType = ContentType.Password)
            Button(
                onClick = { onSaveEmail(trimmed, current) { current = "" } },
                enabled = !busy && valid && current.isNotEmpty() && trimmed != email.orEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save email") }
        }

        SettingsCard("Password") {
            var current by rememberSaveable { mutableStateOf("") }
            var new by rememberSaveable { mutableStateOf("") }
            PasswordField(current, { current = it }, label = "Current password", contentType = ContentType.Password)
            PasswordField(
                new, { new = it },
                label = "New password",
                supportingText = "At least $MIN_PASSWORD characters. Logs out your other devices.",
                isError = new.isNotEmpty() && new.length < MIN_PASSWORD,
                contentType = ContentType.NewPassword,
            )
            Button(
                onClick = { onChangePassword(current, new) { current = ""; new = "" } },
                enabled = !busy && current.isNotEmpty() && new.length >= MIN_PASSWORD,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Change password") }
        }

        OutlinedButton(
            onClick = onLogOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Log out") }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}
