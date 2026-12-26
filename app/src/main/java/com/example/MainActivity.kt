package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.navigation.KaveriAppShell
import com.example.ui.theme.KaveriTheme
import com.example.viewmodel.KaveriViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            KaveriTheme(darkTheme = true) {
                KaveriRoot()
            }
        }
    }
}

@Composable
private fun KaveriRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        KaveriTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val appContext = LocalContext.current.applicationContext
        val uid = user.uid
        key(uid) {
            val vm: KaveriViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer { KaveriViewModel(appContext, uid) }
                }
            )
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            KaveriTheme(darkTheme = prefs.darkTheme) {
                KaveriAppShell(
                    viewModel = vm,
                    onSignedOut = { currentUser = null }
                )
            }
        }
    }
}
