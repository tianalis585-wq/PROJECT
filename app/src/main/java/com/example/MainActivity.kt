package com.example

import android.app.Activity
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.AppConfig
import com.example.data.BlacklistEntry
import com.example.data.DilzzRepository
import com.example.data.OfflineCacheStore
import com.example.system.ClientBridgeObserver
import com.example.system.DisplayRefreshHelper
import com.example.system.SecurityIntegrityGuard
import com.example.ui.AuthScreen
import com.example.ui.BlacklistScreen
import com.example.ui.DashboardScreen
import com.example.ui.DilzzViewModel
import com.example.ui.IntroVideoSplashOverlay
import com.example.ui.PermissionGateScreen
import com.example.ui.SecurityBlockedScreen
import com.example.ui.UiState
import com.example.ui.UpdateRequiredGateScreen
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.DilzzXyXitTheme
import com.example.ui.theme.ObsidianAmbientBackground
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching { DisplayRefreshHelper.applyTargetFps(this, 120) }
        setContent {
            DilzzXyXitTheme {
                ObsidianAmbientBackground {
                    DilzzAppRoot()
                }
            }
        }
    }
}

private const val PREF_PUBLIC_CONFIG = "dilzz_public_app_config_cache"

private fun loadCachedPublicAppConfig(context: Context): AppConfig {
    val bridgeCfg = ClientBridgeObserver.readSnapshot()?.appConfig
    val prefs = context.getSharedPreferences(PREF_PUBLIC_CONFIG, Context.MODE_PRIVATE)
    val cachedIntroEnabled = prefs.getBoolean("introVideoEnabled", false)
    val cachedIntroUrl = prefs.getString("introVideoUrl", "").orEmpty()
    val cachedIntroDuration = prefs.getLong("introDurationSec", 4L).coerceIn(2L, 15L)
    val cachedTitle = prefs.getString("appTitle", "DilzzXy XIT").orEmpty().ifBlank { "DilzzXy XIT" }
    val cachedTag = prefs.getString("betaTag", "PATCH").orEmpty().ifBlank { "PATCH" }
    val cachedLogo = prefs.getString("appLogoUrl", "").orEmpty()

    if (bridgeCfg != null && (bridgeCfg.introVideoEnabled || bridgeCfg.appLogoUrl.isNotBlank() || bridgeCfg.appTitle != "DilzzXy XIT")) {
        return bridgeCfg
    }
    return AppConfig(
        id = "global",
        appTitle = cachedTitle,
        betaTag = cachedTag,
        appLogoUrl = cachedLogo,
        introVideoEnabled = cachedIntroEnabled,
        introVideoUrl = cachedIntroUrl,
        introDurationSec = cachedIntroDuration
    )
}

private fun saveCachedPublicAppConfig(context: Context, cfg: AppConfig) {
    context.getSharedPreferences(PREF_PUBLIC_CONFIG, Context.MODE_PRIVATE).edit()
        .putString("appTitle", cfg.appTitle)
        .putString("betaTag", cfg.betaTag)
        .putString("appLogoUrl", cfg.appLogoUrl)
        .putBoolean("introVideoEnabled", cfg.introVideoEnabled)
        .putString("introVideoUrl", cfg.introVideoUrl)
        .putLong("introDurationSec", cfg.introDurationSec.coerceIn(2L, 15L))
        .apply()
}

@Composable
private fun DilzzAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var publicConfig by remember { mutableStateOf(loadCachedPublicAppConfig(context)) }
    var isResolvingIntroConfig by rememberSaveable { mutableStateOf(true) }
    var introSplashDismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val dbId = context.getString(R.string.firestore_database_id)
        val repo = DilzzRepository(FirebaseFirestore.getInstance(dbId), auth)
        val fetched = withTimeoutOrNull(1400L) {
            repo.fetchPublicAppConfig()
        }
        val bridgeLatest = ClientBridgeObserver.readSnapshot()?.appConfig
        val resolved = fetched ?: bridgeLatest
        if (resolved != null) {
            publicConfig = resolved
            saveCachedPublicAppConfig(context, resolved)
        }
        isResolvingIntroConfig = false

        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {},
                onUnauthenticated = {}
            )
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var rootIntegrity by remember {
        mutableStateOf(SecurityIntegrityGuard.evaluateIntegrity(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                rootIntegrity = SecurityIntegrityGuard.evaluateIntegrity(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shouldShowIntroVideo = !introSplashDismissed &&
        rootIntegrity.isTrusted &&
        publicConfig.introVideoEnabled &&
        publicConfig.introVideoUrl.isNotBlank()

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (!rootIntegrity.isTrusted) {
            SecurityBlockedScreen(
                title = rootIntegrity.reasonTitle,
                message = rootIntegrity.reasonDetail,
                checkCode = rootIntegrity.checkCode,
                showSignOut = user != null,
                onRetry = {
                    rootIntegrity = SecurityIntegrityGuard.evaluateIntegrity(context)
                },
                onSignOut = {
                    signOutUser(credentialManager, scope, context = context)
                }
            )
        } else if (user == null) {
            if (isResolvingIntroConfig && !publicConfig.introVideoEnabled) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyanElectric)
                }
            } else {
                AuthScreen(
                    onAuthSuccess = {},
                    appConfig = publicConfig
                )
            }
        } else {
            val uid = user.uid
            key(uid) {
                val viewModel: DilzzViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            DilzzViewModel(
                                repository = DilzzRepository(db),
                                currentUserId = uid,
                                appContext = app.applicationContext
                            )
                        }
                    }
                )

                val liveConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()
                LaunchedEffect(liveConfigState) {
                    val live = (liveConfigState as? UiState.Success)?.data
                    if (live != null) {
                        publicConfig = live
                        saveCachedPublicAppConfig(context, live)
                    }
                }

                AuthenticatedDilzzFlow(
                    uid = uid,
                    viewModel = viewModel,
                    onSignOut = {
                        signOutUser(credentialManager, scope, context = context)
                    }
                )
            }
        }

        if (shouldShowIntroVideo) {
            IntroVideoSplashOverlay(
                videoUrl = publicConfig.introVideoUrl,
                durationSec = publicConfig.introDurationSec,
                betaTag = publicConfig.betaTag,
                onFinished = { introSplashDismissed = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedDilzzFlow(
    uid: String,
    viewModel: DilzzViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val blacklistState by viewModel.blacklistState.collectAsStateWithLifecycle()
    val appConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()
    val targetWindowFps by viewModel.targetWindowFps.collectAsStateWithLifecycle()
    val updateInstallerState by viewModel.updateInstallerState.collectAsStateWithLifecycle()
    val securityBlock by viewModel.securityBlock.collectAsStateWithLifecycle()
    var hasPassedPermissionGate by rememberSaveable(uid) { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.evaluateRuntimeSecurity()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(targetWindowFps) {
        val activity = context as? Activity ?: return@LaunchedEffect
        runCatching { DisplayRefreshHelper.applyTargetFps(activity, targetWindowFps) }
    }

    if (securityBlock.isBlocked) {
        SecurityBlockedScreen(
            title = securityBlock.title,
            message = securityBlock.message,
            checkCode = securityBlock.checkCode,
            showSignOut = true,
            onRetry = viewModel::retryNetworkSync,
            onSignOut = onSignOut
        )
        return
    }

    val liveAppConfig = (appConfigState as? UiState.Success)?.data
    val installedVer = BuildConfig.VERSION_CODE.toLong()
    val isMandatoryUpdate = liveAppConfig != null && (
        installedVer < liveAppConfig.minSupportedVersionCode ||
            (liveAppConfig.forceUpdate && installedVer < liveAppConfig.latestVersionCode)
        )

    when (val blState = blacklistState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyanElectric)
            }
        }

        is UiState.Success -> {
            val entry = blState.data
            if (entry != null && entry.blocked) {
                BlacklistScreen(
                    entry = entry,
                    userUid = uid,
                    onSignOut = onSignOut
                )
                return
            }
            if (isMandatoryUpdate && liveAppConfig != null) {
                UpdateRequiredGateScreen(
                    appConfig = liveAppConfig,
                    installedVersionCode = installedVer,
                    installedVersionName = BuildConfig.VERSION_NAME,
                    installerState = updateInstallerState,
                    onStartAutomatedUpdate = {
                        viewModel.runAutomatedUpdateInstall(context, liveAppConfig)
                    },
                    onRestartApp = { viewModel.restartApp(context) },
                    onSignOut = onSignOut
                )
                return
            }
            AnimatedContent(
                targetState = hasPassedPermissionGate,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(380)) +
                        slideInVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it / 8 } +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(380)))
                        .togetherWith(fadeOut(animationSpec = tween(220)))
                },
                label = "permission_to_dashboard"
            ) { unlocked ->
                if (!unlocked) {
                    PermissionGateScreen(
                        onContinue = { hasPassedPermissionGate = true }
                    )
                } else {
                    BackHandler {
                        hasPassedPermissionGate = false
                    }
                    DashboardScreen(
                        viewModel = viewModel,
                        onSignOut = onSignOut
                    )
                }
            }
        }

        is UiState.Error -> {
            val cachedBlock = remember(uid) { OfflineCacheStore(context).isCachedBlocked(uid) }
            if (cachedBlock.first) {
                BlacklistScreen(
                    entry = BlacklistEntry(
                        id = uid,
                        userId = uid,
                        blocked = true,
                        reason = cachedBlock.second.ifBlank { "Akses dibatasi (Cache Keamanan)." }
                    ),
                    userUid = uid,
                    onSignOut = onSignOut
                )
                return
            }
            if (isMandatoryUpdate && liveAppConfig != null) {
                UpdateRequiredGateScreen(
                    appConfig = liveAppConfig,
                    installedVersionCode = installedVer,
                    installedVersionName = BuildConfig.VERSION_NAME,
                    installerState = updateInstallerState,
                    onStartAutomatedUpdate = {
                        viewModel.runAutomatedUpdateInstall(context, liveAppConfig)
                    },
                    onRestartApp = { viewModel.restartApp(context) },
                    onSignOut = onSignOut
                )
                return
            }
            // Even if blacklist lookup hits transient network error, allow Permission Gate entry safely
            AnimatedContent(
                targetState = hasPassedPermissionGate,
                transitionSpec = {
                    (fadeIn(tween(380)) + scaleIn(initialScale = 0.96f, animationSpec = tween(380)))
                        .togetherWith(fadeOut(tween(220)))
                },
                label = "permission_to_dashboard_fallback"
            ) { unlocked ->
                if (!unlocked) {
                    PermissionGateScreen(
                        onContinue = { hasPassedPermissionGate = true }
                    )
                } else {
                    BackHandler {
                        hasPassedPermissionGate = false
                    }
                    DashboardScreen(
                        viewModel = viewModel,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}
