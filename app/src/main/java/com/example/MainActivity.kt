package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.data.AntfRepository
import com.example.firebase.configureAppCheck
import com.example.ui.AntfCommandApp
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.AntfCommandTheme
import com.example.viewmodel.AntfViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AntfCommandTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by GoogleAuthHelper.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen()
    } else {
        key(user.uid) {
            val repository = remember(context.applicationContext) {
                AntfRepository(context.applicationContext)
            }
            val antfViewModel: AntfViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        AntfViewModel(
                            repository = repository,
                            currentUserId = user.uid
                        )
                    }
                }
            )
            AntfCommandApp(
                viewModel = antfViewModel,
                userEmail = user.email,
                onSignOut = {
                    scope.launch {
                        GoogleAuthHelper.signOut(context)
                    }
                }
            )
        }
    }
}
