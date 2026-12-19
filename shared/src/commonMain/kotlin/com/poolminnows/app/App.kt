package com.poolminnows.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poolminnows.app.ui.BackIcon
import com.poolminnows.app.ui.GearIcon
import com.poolminnows.app.ui.MinnowsLogo
import com.poolminnows.app.ui.MinnowsTheme
import com.poolminnows.app.ui.PlayScreen
import com.poolminnows.app.ui.ProfileScreen
import com.poolminnows.app.ui.RankingsScreen
import com.poolminnows.app.ui.SettingsScreen
import com.poolminnows.app.ui.SignInScreen

enum class Tab(val label: String, val symbol: String) {
    Profile("Profile", "●"),
    Play("Play", "+"),
    Rankings("Rankings", "#"),
}

@Composable
fun App(viewModel: AppViewModel = viewModel { AppViewModel() }) {
    MinnowsTheme {
        val state by viewModel.state.collectAsState()
        val session = state.session

        // Live updates while the app is on screen; none in the background.
        LifecycleStartEffect(viewModel) {
            viewModel.onScreen()
            onStopOrDispose { viewModel.offScreen() }
        }

        // Without this, screens outside a Scaffold sit on the platform's default (light) window background.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (session == null) {
                SignInScreen(
                    busy = state.authBusy,
                    error = state.authError,
                    notice = state.authNotice,
                    onLogIn = viewModel::logIn,
                    onSignUp = viewModel::signUp,
                    onRequestReset = viewModel::requestReset,
                    onResetPassword = viewModel::resetPassword,
                    onClearMessages = viewModel::clearAuthMessages,
                )
            } else {
                SignedIn(state, viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun SignedIn(state: UiState, viewModel: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.Profile) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showSettings) { showSettings = false }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (showSettings) IconButton(onClick = { showSettings = false }) { Icon(BackIcon, contentDescription = "Back") }
                },
                title = {
                    if (showSettings) {
                        Text("Settings")
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(MinnowsLogo, contentDescription = null, modifier = Modifier.size(30.dp))
                            Text("Minnows")
                        }
                    }
                },
                actions = {
                    if (!showSettings) IconButton(onClick = { showSettings = true }) { Icon(GearIcon, contentDescription = "Settings") }
                },
            )
        },
        bottomBar = {
            if (!showSettings) NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        label = { Text(item.label) },
                        icon = {
                            val pending = state.awaitingMe.size
                            if (item == Tab.Profile && pending > 0) {
                                BadgedBox(badge = { Badge { Text("$pending") } }) { Text(item.symbol) }
                            } else {
                                Text(item.symbol)
                            }
                        },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (showSettings) {
                SettingsScreen(
                    session = state.session!!,
                    email = state.email,
                    busy = state.loading,
                    onSaveDisplayName = viewModel::updateDisplayName,
                    onSaveEmail = viewModel::updateEmail,
                    onChangePassword = viewModel::changePassword,
                    onLogOut = viewModel::logOut,
                )
            } else when (tab) {
                Tab.Profile -> ProfileScreen(state, onRefresh = viewModel::refresh, onConfirm = viewModel::confirmAll, onDispute = viewModel::disputeAll)
                Tab.Play -> PlayScreen(state, onGame = viewModel::recordGame, onConfirm = viewModel::confirmAll, onDispute = viewModel::disputeAll)
                Tab.Rankings -> RankingsScreen(state, onRefresh = viewModel::refresh, onConfirm = viewModel::confirmAll, onDispute = viewModel::disputeAll)
            }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}
