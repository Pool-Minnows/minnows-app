package com.poolminnows.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.poolminnows.app.MIN_PASSWORD
import com.poolminnows.app.USERNAME

/** Log in, or create an account. */
@Composable
fun SignInScreen(
    busy: Boolean,
    error: String?,
    onLogIn: (username: String, password: String) -> Unit,
    onSignUp: (username: String, password: String, displayName: String) -> Unit,
) {
    var creating by rememberSaveable { mutableStateOf(false) }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }

    val validUsername = USERNAME.matches(username.trim().lowercase())
    val validPassword = if (creating) password.length >= MIN_PASSWORD else password.isNotEmpty()
    val canSubmit = !busy && validUsername && validPassword
    val submit = {
        if (canSubmit) {
            if (creating) onSignUp(username, password, name) else onLogIn(username, password)
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Image(MinnowsLogo, contentDescription = "Minnows logo", modifier = Modifier.size(96.dp))
        Text("Minnows", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(
            if (creating) "Create your account." else "Track your pool record and rating.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            username, { username = it.trim().lowercase() },
            label = { Text("Username") },
            supportingText = if (creating) {
                { Text("3–32 letters, numbers, - or _. Opponents use it to find you.") }
            } else {
                null
            },
            isError = creating && username.isNotEmpty() && !validUsername,
            keyboardOptions = PlayerIdKeyboard.copy(imeAction = ImeAction.Next),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.Username },
        )
        if (creating) {
            OutlinedTextField(
                name, { name = it },
                label = { Text("Display name (optional)") },
                supportingText = { Text("What other players see. You can change it later.") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.PersonFullName },
            )
        }
        PasswordField(
            password, { password = it },
            label = "Password",
            supportingText = if (creating) "At least $MIN_PASSWORD characters." else null,
            isError = creating && password.isNotEmpty() && !validPassword,
            contentType = if (creating) ContentType.NewPassword else ContentType.Password,
            onDone = submit,
        )

        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        Button(onClick = submit, enabled = canSubmit, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(if (creating) "Create account" else "Log in")
            }
        }
        TextButton(onClick = { creating = !creating }, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (creating) "Already have an account? Log in" else "New here? Create an account")
        }
    }
}

@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    contentType: ContentType,
    supportingText: String? = null,
    isError: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value, onValueChange,
        label = { Text(label) },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            autoCorrectEnabled = false,
            imeAction = if (onDone != null) ImeAction.Done else ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) { Text(if (visible) "Hide" else "Show") }
        },
        modifier = Modifier.fillMaxWidth().semantics { this.contentType = contentType },
    )
}
