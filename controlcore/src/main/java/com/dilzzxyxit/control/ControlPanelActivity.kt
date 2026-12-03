package com.dilzzxyxit.control

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dilzzxyxit.control.auth.attemptAutoSignIn
import com.dilzzxyxit.control.auth.authStateFlow
import com.dilzzxyxit.control.auth.onGoogleSignInClicked
import com.dilzzxyxit.control.auth.signOutUser
import com.dilzzxyxit.control.data.ControlRepository
import com.dilzzxyxit.control.system.ControlPermissionHelper
import com.dilzzxyxit.control.ui.ControlDashboardScreen
import com.dilzzxyxit.control.ui.ControlPermissionGateScreen
import com.dilzzxyxit.control.ui.ControlViewModel
import com.dilzzxyxit.control.ui.theme.DilzzControlTheme
import com.dilzzxyxit.control.ui.theme.ObsidianAmbientBackground
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class ControlPanelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        runCatching {
            val disp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else null
            val bestMode = disp?.supportedModes?.maxByOrNull { it.refreshRate }
            val attrs = window.attributes
            if (bestMode != null) {
                attrs.preferredDisplayModeId = bestMode.modeId
                attrs.preferredRefreshRate = bestMode.refreshRate
            } else {
                attrs.preferredRefreshRate = 120f
            }
            window.attributes = attrs
        }
        setContent {
            DilzzControlTheme {
                ObsidianAmbientBackground {
                    ControlPanelRootApp()
                }
            }
        }
    }
}

private enum class ControlSessionPhase {
    PERMISSION_GATE,
    DASHBOARD
}

@Composable
private fun ControlPanelRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {},
                onUnauthenticated = {}
            )
        }
    }

    val initialPerms = remember { ControlPermissionHelper.inspectPermissions(context) }
    var phase by rememberSaveable {
        mutableStateOf(
            if (initialPerms.canContinue) ControlSessionPhase.DASHBOARD
            else ControlSessionPhase.PERMISSION_GATE
        )
    }

    val viewModel: ControlViewModel = viewModel(
        factory = remember(context.applicationContext) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ControlViewModel(ControlRepository(context.applicationContext)) as T
                }
            }
        }
    )

    Crossfade(
        targetState = phase,
        animationSpec = tween(durationMillis = 380),
        label = "control_panel_root_transition"
    ) { targetPhase ->
        when (targetPhase) {
            ControlSessionPhase.PERMISSION_GATE -> {
                ControlPermissionGateScreen(
                    onContinueSuccess = {
                        viewModel.reloadFromLocalBridge()
                        phase = ControlSessionPhase.DASHBOARD
                    }
                )
            }

            ControlSessionPhase.DASHBOARD -> {
                ControlDashboardScreen(
                    viewModel = viewModel,
                    isCloudSignedIn = authUser != null,
                    cloudEmail = authUser?.email,
                    onConnectCloudSync = {
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                viewModel.postStatusMessage("Terhubung ke Server Cloud Real-Time.")
                            },
                            onAuthError = { msg ->
                                viewModel.postStatusMessage(msg)
                            },
                            onAuthCancelled = {
                                viewModel.postStatusMessage("Koneksi Server Cloud dibatalkan.")
                            }
                        )
                    },
                    onDisconnectCloudSync = {
                        signOutUser(credentialManager, scope) {
                            viewModel.postStatusMessage("Koneksi Server Cloud diputuskan.")
                        }
                    }
                )
            }
        }
    }
}
