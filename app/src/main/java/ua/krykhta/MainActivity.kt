package ua.krykhta

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.krykhta.ui.AppState
import ua.krykhta.ui.AppViewModel
import ua.krykhta.ui.FamilyRoot
import ua.krykhta.ui.OnboardingScreen
import ua.krykhta.ui.SignInScreen
import ua.krykhta.ui.theme.KrykhtaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KrykhtaTheme {
                Surface(Modifier.fillMaxSize()) {
                    RequestNotificationPermission()
                    val vm = viewModel { AppViewModel(application as KrykhtaApp) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    val error by vm.error.collectAsStateWithLifecycle()
                    val busy by vm.busy.collectAsStateWithLifecycle()
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        when (val s = state) {
                            AppState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                            AppState.SignedOut -> SignInScreen(error, busy) { vm.signIn(this@MainActivity) }
                            is AppState.NoFamily -> OnboardingScreen(error, busy, vm::create, vm::join)
                            is AppState.InFamily -> FamilyRoot(s, vm)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
