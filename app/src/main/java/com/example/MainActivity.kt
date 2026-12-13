package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.repository.GameRepository
import com.example.data.theme.AppThemeMode
import com.example.data.theme.ThemePreferencesManager
import com.example.ui.GameDexApp
import com.example.ui.GameDexViewModel
import com.example.ui.auth.AuthManager
import com.example.ui.auth.SignInScreen
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var themeMode by remember {
                mutableStateOf(ThemePreferencesManager.getThemeMode(applicationContext))
            }
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = ThemePreferencesManager.resolveIsDarkTheme(themeMode, systemDark)

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose { }
            }

            val onThemeModeChange: (AppThemeMode) -> Unit = { newMode ->
                themeMode = newMode
                ThemePreferencesManager.setThemeMode(applicationContext, newMode)
            }

            val onQuickToggleTheme: () -> Unit = {
                val nextMode = ThemePreferencesManager.nextQuickToggleMode(themeMode, systemDark)
                onThemeModeChange(nextMode)
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigationRoot(
                        themeMode = themeMode,
                        isDarkTheme = isDarkTheme,
                        onThemeModeChange = onThemeModeChange,
                        onQuickToggleTheme = onQuickToggleTheme
                    )
                }
            }
        }
    }
}

@Composable
fun AppNavigationRoot(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    isDarkTheme: Boolean = false,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onQuickToggleTheme: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose {
                firebaseAuth.removeAuthStateListener(listener)
            }
        }
    }

    // Attempt silent auto-sign in on startup
    LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null && firebaseAuth.currentUser == null) {
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = firebaseAuth.currentUser },
                onUnauthenticated = { },
                scope = this
            )
        }
    }

    val user = currentUser
    if (user == null) {
        SignInScreen(
            onAuthSuccess = {
                currentUser = firebaseAuth?.currentUser
            },
            isDarkTheme = isDarkTheme,
            onToggleTheme = onQuickToggleTheme
        )
    } else {
        val userUid = user.uid
        val repository = remember(userUid) { GameRepository(context.applicationContext) }
        val viewModel: GameDexViewModel = viewModel(
            key = "gamedex_$userUid",
            factory = remember(userUid, repository) { GameDexViewModel.factory(repository) }
        )

        GameDexApp(
            viewModel = viewModel,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onSignOut = {
                AuthManager.signOut(
                    context = context,
                    credentialManager = credentialManager,
                    onSignOutComplete = { currentUser = null },
                    scope = scope
                )
            }
        )
    }
}
