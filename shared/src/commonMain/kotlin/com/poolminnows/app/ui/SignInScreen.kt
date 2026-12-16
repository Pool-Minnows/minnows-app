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

private enum class Mode { LogIn, SignUp, Forgot, Reset }

/** Log in, create an account, or reset a forgotten password with an emailed code. */
@Composable
fun SignInScreen(
    busy: Boolean,
    error: String?,
    notice: String?,
    onLogIn: (username: String, password: String) -> Unit,
    onSignUp: (username: String, password: String, displayName: String, email: String) -> Unit,
    onRequestReset: (username: String, onSent: () -> Unit) -> Unit,
    onResetPassword: (username: String, code: String, newPassword: String) -> Unit,
    onClearMessages: () -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(Mode.LogIn) }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    val go = { to: Mode -> onClearMessages(); password = ""; code = ""; mode = to }

    val newPassword = mode == Mode.SignUp || mode == Mode.Reset
    val validUsername = USERNAME.matches(username.trim().lowercase())
    val validPassword = if (newPassword) password.length >= MIN_PASSWORD else password.isNotEmpty()
    val validEmail = email.isBlank() || EMAIL.matches(email.trim())
    val canSubmit = !busy && validUsername && when (mode) {
        Mode.LogIn -> validPassword
        Mode.SignUp -> validPassword && validEmail
        Mode.Forgot -> true
        Mode.Reset -> validPassword && code.trim().length == 6
    }
    val submit = {
        if (canSubmit) {
            when (mode) {
                Mode.LogIn -> onLogIn(username, password)
                Mode.SignUp -> onSignUp(username, password, name, email)
                Mode.Forgot -> onRequestReset(username) { mode = Mode.Reset }
                Mode.Reset -> onResetPassword(username, code, password)
            }
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Image(MinnowsLogo, contentDescription = "Minnows logo", modifier = Modifier.size(96.dp))
        Text("Minnows", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(
            when (mode) {
                Mode.LogIn -> "Track your pool record and rating."
                Mode.SignUp -> "Create your account."
                Mode.Forgot -> "We'll email a reset code to the address on your account."
                Mode.Reset -> "Enter the 6-digit code from the email and choose a new password."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            username, { username = it.trim().lowercase() },
            label = { Text("Username") },
            supportingText = if (mode == Mode.SignUp) {
                { Text("3–32 letters, numbers, - or _. Opponents use it to find you.") }
            } else {
                null
            },
            isError = mode == Mode.SignUp && username.isNotEmpty() && !validUsername,
            enabled = mode != Mode.Reset,
            keyboardOptions = PlayerIdKeyboard.copy(imeAction = if (mode == Mode.Forgot) ImeAction.Done else ImeAction.Next),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.Username },
        )
        if (mode == Mode.SignUp) {
            OutlinedTextField(
                name, { name = it },
                label = { Text("Display name (optional)") },
                supportingText = { Text("What other players see. You can change it later.") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.PersonFullName },
            )
            OutlinedTextField(
                email, { email = it },
                label = { Text("Email (optional)") },
                supportingText = { Text("Only used to reset your password if you forget it.") },
                isError = !validEmail,
                keyboardOptions = EmailKeyboard,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.EmailAddress },
            )
        }
        if (mode == Mode.Reset) {
            OutlinedTextField(
                code, { input -> code = input.filter(Char::isDigit).take(6) },
                label = { Text("Code") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.SmsOtpCode },
            )
        }
        if (mode != Mode.Forgot) {
            PasswordField(
                password, { password = it },
                label = if (mode == Mode.Reset) "New password" else "Password",
                supportingText = if (newPassword) "At least $MIN_PASSWORD characters." else null,
                isError = newPassword && password.isNotEmpty() && !validPassword,
                contentType = if (newPassword) ContentType.NewPassword else ContentType.Password,
                onDone = submit,
            )
        }

        notice?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        Button(onClick = submit, enabled = canSubmit, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    when (mode) {
                        Mode.LogIn -> "Log in"
                        Mode.SignUp -> "Create account"
                        Mode.Forgot -> "Email me a code"
                        Mode.Reset -> "Set new password"
                    },
                )
            }
        }
        val center = Modifier.align(Alignment.CenterHorizontally)
        when (mode) {
            Mode.LogIn -> {
                TextButton(onClick = { go(Mode.Forgot) }, enabled = !busy, modifier = center) { Text("Forgot password?") }
                TextButton(onClick = { go(Mode.SignUp) }, enabled = !busy, modifier = center) { Text("New here? Create an account") }
            }
            Mode.SignUp -> TextButton(onClick = { go(Mode.LogIn) }, enabled = !busy, modifier = center) {
                Text("Already have an account? Log in")
            }
            Mode.Forgot -> TextButton(onClick = { go(Mode.LogIn) }, enabled = !busy, modifier = center) { Text("Back to log in") }
            Mode.Reset -> {
                TextButton(onClick = { go(Mode.Forgot) }, enabled = !busy, modifier = center) { Text("No email? Send another code") }
                TextButton(onClick = { go(Mode.LogIn) }, enabled = !busy, modifier = center) { Text("Back to log in") }
            }
        }
    }
}

/** Loose check, like the server's: something@something.something. */
val EMAIL = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

val EmailKeyboard = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = ImeAction.Next)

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
