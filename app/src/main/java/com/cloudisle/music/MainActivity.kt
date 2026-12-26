package com.cloudisle.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cloudisle.music.data.UpdateInfo
import com.cloudisle.music.ui.screens.LoginScreen
import com.cloudisle.music.ui.PlayerWindowState
import com.cloudisle.music.ui.screens.MainScreen
import com.cloudisle.music.playback.AudioPulse
import com.cloudisle.music.ui.theme.CloudIsleTheme
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloudIsleTheme {
                val vm: AppViewModel = viewModel()
                CloudIsleRoot(vm)
            }
        }
    }
}

@Composable
private fun CloudIsleRoot(vm: AppViewModel) {
    val auth by vm.auth.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val updateInfo by vm.updateInfo.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    var viewportWidth by remember { mutableIntStateOf(0) }
    val displayWidth = LocalView.current.display?.mode?.physicalWidth ?: viewportWidth
    val isSplitWindow = viewportWidth > 0 && viewportWidth < displayWidth

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) AudioPulse.onPermissionGranted(context)
        },
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!audioGranted) audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val immersive = PlayerWindowState.immersive
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .onSizeChanged { viewportWidth = it.width }
            .then(
                if (immersive) Modifier
                else Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        if (isSplitWindow) WindowInsetsSides.Bottom else WindowInsetsSides.Vertical
                    )
                )
            ),
    ) {
        when {
            !auth.ready -> SplashScreen()
            !auth.loggedIn -> LoginScreen(vm)
            else -> MainScreen(vm)
        }
    }

    updateInfo?.let { info ->
        UpdateDialog(
            info = info,
            onDownload = {
                uriHandler.openUri(info.downloadUrl ?: info.releaseUrl)
                vm.dismissUpdate()
            },
            onDismiss = vm::dismissUpdate,
        )
    }
}

@Composable
private fun UpdateDialog(
    info: UpdateInfo,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "发现新版本 v${info.version}",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(info.notes)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "更新源：GitHub Releases",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDownload) {
                Text(if (info.downloadUrl != null) "下载更新" else "打开下载页")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("稍后") }
        },
    )
}

@Composable
private fun SplashScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Sky, Mint))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(42.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "云屿音乐",
                style = MaterialTheme.typography.headlineSmall,
                color = Snow,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "正在连接你的音乐岛",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
            )
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(color = Sky, strokeWidth = 2.dp)
        }
    }
}
