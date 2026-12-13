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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poolminnows.app.ui.MeScreen
import com.poolminnows.app.ui.MinnowsLogo
import com.poolminnows.app.ui.MinnowsTheme
import com.poolminnows.app.ui.RankingsScreen
import com.poolminnows.app.ui.RecordScreen
import com.poolminnows.app.ui.SignInScreen

enum class Tab(val label: String, val symbol: String) {
    Me("Me", "●"),
    Record("Record", "+"),
    Rankings("Rankings", "#"),
}

@Composable
fun App(viewModel: AppViewModel = viewModel { AppViewModel() }) {
    MinnowsTheme {
        val state by viewModel.state.collectAsState()
        val session = state.session

        // Without this, screens outside a Scaffold sit on the platform's default (light) window background.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (session == null) {
                SignInScreen(onSignIn = { id, name -> viewModel.signIn(id, name) })
            } else {
                SignedIn(state, viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignedIn(state: UiState, viewModel: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.Me) }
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
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(MinnowsLogo, contentDescription = null, modifier = Modifier.size(30.dp))
                        Text("Minnows")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::refresh) { Text("Refresh") }
                    TextButton(onClick = viewModel::signOut) { Text("Sign out") }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        label = { Text(item.label) },
                        icon = {
                            val pending = state.awaitingMe.size
                            if (item == Tab.Me && pending > 0) {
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
            when (tab) {
                Tab.Me -> MeScreen(state, onConfirm = viewModel::confirmAll, onDispute = viewModel::disputeAll)
                Tab.Record -> RecordScreen(state.tally, onGame = viewModel::recordGame)
                Tab.Rankings -> RankingsScreen(state)
            }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}
