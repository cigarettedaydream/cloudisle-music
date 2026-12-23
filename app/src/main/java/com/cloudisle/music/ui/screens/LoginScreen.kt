package com.cloudisle.music.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.cloudisle.music.AppViewModel
import com.cloudisle.music.LoginMode
import com.cloudisle.music.LoginUiState
import com.cloudisle.music.data.QrStatus
import com.cloudisle.music.ui.components.GlassPanel
import com.cloudisle.music.ui.components.SoftChip
import com.cloudisle.music.ui.theme.Amber
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Line
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Peach
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface1
import com.cloudisle.music.ui.theme.Surface2

private val fieldColors @Composable get() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Sky.copy(alpha = 0.7f),
    unfocusedBorderColor = Line,
    focusedContainerColor = Color.White.copy(alpha = 0.035f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.025f),
    cursorColor = Sky,
    focusedTextColor = Snow,
    unfocusedTextColor = Snow,
    focusedLabelColor = Sky,
    unfocusedLabelColor = Mist,
    focusedLeadingIconColor = Sky,
    unfocusedLeadingIconColor = Mist,
    focusedPlaceholderColor = Mist.copy(alpha = 0.6f),
    unfocusedPlaceholderColor = Mist.copy(alpha = 0.6f),
)

@Composable
fun LoginScreen(vm: AppViewModel) {
    val state by vm.login.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val networkOnline = rememberNetworkOnline(context)
    var offlineCanceled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(networkOnline) {
        if (networkOnline) {
            if (!offlineCanceled && (state.qr.status == QrStatus.IDLE || state.qr.status == QrStatus.ERROR)) {
                vm.switchLoginMode(LoginMode.QR)
            }
        } else {
            vm.cancelQrLogin()
        }
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        LoginBackdrop()
        val wide = maxWidth >= 900.dp
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp, vertical = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandPanel(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .padding(end = 40.dp),
                )
                LoginCard(
                    state = state,
                    vm = vm,
                    modifier = Modifier
                        .width(460.dp)
                        .fillMaxHeight(0.92f),
                    scrollable = true,
                    networkOnline = networkOnline,
                    offlineCanceled = offlineCanceled,
                    onRetryNetwork = {
                        offlineCanceled = false
                        if (networkOnline) vm.refreshQr() else vm.cancelQrLogin()
                    },
                    onCancelOffline = {
                        offlineCanceled = true
                        vm.cancelQrLogin()
                    },
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 34.dp),
            ) {
                BrandHeader()
                Spacer(Modifier.height(24.dp))
                LoginCard(
                    state = state,
                    vm = vm,
                    modifier = Modifier.fillMaxWidth(),
                    scrollable = false,
                    networkOnline = networkOnline,
                    offlineCanceled = offlineCanceled,
                    onRetryNetwork = {
                        offlineCanceled = false
                        if (networkOnline) vm.refreshQr() else vm.cancelQrLogin()
                    },
                    onCancelOffline = {
                        offlineCanceled = true
                        vm.cancelQrLogin()
                    },
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "非官方客户端 · 仅限个人使用",
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.LoginBackdrop() {
    Box(
        Modifier
            .size(560.dp)
            .offset(x = (-180).dp, y = (-220).dp)
            .background(
                Brush.radialGradient(
                    listOf(Sky.copy(alpha = 0.16f), Color.Transparent),
                ),
                CircleShape,
            )
    )
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .size(620.dp)
            .offset(x = 200.dp, y = 240.dp)
            .background(
                Brush.radialGradient(
                    listOf(Peach.copy(alpha = 0.10f), Color.Transparent),
                ),
                CircleShape,
            )
    )
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Sky, Mint))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = "云屿音乐",
                style = MaterialTheme.typography.titleLarge,
                color = Snow,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "CLOUD ISLE",
                style = MaterialTheme.typography.labelSmall,
                color = Mist,
                letterSpacing = 3.sp,
            )
        }
    }
}

@Composable
private fun BrandPanel(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        BrandHeader()
        Column {
            Text(
                text = "把音乐\n留在自己的岛上。",
                style = MaterialTheme.typography.displayLarge,
                color = Snow,
                lineHeight = 58.sp,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "为平板重新设计的网易云音乐客户端。\n更大的封面、更安静的界面、更直接的播放。",
                style = MaterialTheme.typography.bodyLarge,
                color = Mist,
                lineHeight = 26.sp,
            )
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FeaturePill(Icons.Rounded.GraphicEq, "超清母带")
                FeaturePill(Icons.Rounded.Lock, "独立直连")
                FeaturePill(Icons.Rounded.Login, "账号登录")
            }
        }
        Column {
            Text(
                text = "这不是官方客户端。App 内置加密直连网易云，\n播放权限与音质取决于你的网易云账号。",
                style = MaterialTheme.typography.bodySmall,
                color = Mist.copy(alpha = 0.75f),
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "仅限个人学习与自用，请尊重版权。",
                style = MaterialTheme.typography.labelSmall,
                color = Peach.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun FeaturePill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Sky, modifier = Modifier.size(13.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Snow)
    }
}

@Composable
private fun LoginCard(
    state: LoginUiState,
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    networkOnline: Boolean = true,
    offlineCanceled: Boolean = false,
    onRetryNetwork: () -> Unit = {},
    onCancelOffline: () -> Unit = {},
) {
    GlassPanel(modifier = modifier) {
        Column(
            modifier = (if (scrollable) {
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }).padding(26.dp),
        ) {
            Text(
                text = "登录",
                style = MaterialTheme.typography.headlineMedium,
                color = Snow,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "连接你的网易云账号，同步歌单与会员音质",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Sky.copy(alpha = 0.07f))
                    .border(1.dp, Sky.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "直连模式 · 内置加密，不需要电脑、NAS 或本地 API 服务",
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist,
                    lineHeight = 16.sp,
                )
            }

            Spacer(Modifier.height(18.dp))
            QrLogin(
                state = state,
                vm = vm,
                networkOnline = networkOnline,
                offlineCanceled = offlineCanceled,
                onRetryNetwork = onRetryNetwork,
                onCancelOffline = onCancelOffline,
            )

            if (state.error != null) {
                Spacer(Modifier.height(14.dp))
                MessageBox(text = state.error, isError = true)
            }
            if (state.info != null) {
                Spacer(Modifier.height(14.dp))
                MessageBox(text = state.info, isError = false)
            }

            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = vm::continueAsGuest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "先以游客身份逛逛",
                    style = MaterialTheme.typography.labelMedium,
                    color = Mist,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "登录即表示你了解：这是非官方客户端，仅限个人使用；\n请勿用于传播版权内容或商业用途。",
                style = MaterialTheme.typography.labelSmall,
                color = Mist.copy(alpha = 0.62f),
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun PasswordLogin(state: LoginUiState, vm: AppViewModel) {
    var visible by remember { mutableStateOf(false) }
    LoginField(
        value = state.phone,
        onValueChange = vm::updatePhone,
        label = "手机号",
        placeholder = "11 位手机号",
        icon = Icons.Rounded.Phone,
        keyboardType = KeyboardType.Phone,
    )
    Spacer(Modifier.height(10.dp))
    LoginField(
        value = state.password,
        onValueChange = vm::updatePassword,
        label = "密码",
        placeholder = "网易云登录密码",
        icon = Icons.Rounded.Lock,
        keyboardType = KeyboardType.Password,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "隐藏密码" else "显示密码",
                    tint = Mist,
                )
            }
        },
        imeAction = ImeAction.Done,
        onDone = vm::loginWithPassword,
    )
    Spacer(Modifier.height(14.dp))
    LoginButton(
        text = "登录",
        loading = state.loading,
        onClick = vm::loginWithPassword,
    )
}

@Composable
private fun CaptchaLogin(state: LoginUiState, vm: AppViewModel) {
    LoginField(
        value = state.phone,
        onValueChange = vm::updatePhone,
        label = "手机号",
        placeholder = "11 位手机号",
        icon = Icons.Rounded.Phone,
        keyboardType = KeyboardType.Phone,
    )
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            LoginField(
                value = state.captcha,
                onValueChange = vm::updateCaptcha,
                label = "短信验证码",
                placeholder = "6 位数字",
                icon = Icons.Rounded.Sms,
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                onDone = vm::loginWithCaptcha,
            )
        }
        TextButton(
            onClick = vm::sendCaptcha,
            enabled = state.captchaCooldown == 0,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Sky.copy(alpha = 0.10f))
                .height(54.dp),
        ) {
            Text(
                text = if (state.captchaCooldown > 0) "${state.captchaCooldown}s" else "发送",
                style = MaterialTheme.typography.labelMedium,
                color = if (state.captchaCooldown > 0) Mist else Sky,
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    LoginButton(
        text = "验证码登录",
        loading = state.loading,
        onClick = vm::loginWithCaptcha,
    )
}

@Composable
private fun QrLogin(
    state: LoginUiState,
    vm: AppViewModel,
    networkOnline: Boolean = true,
    offlineCanceled: Boolean = false,
    onRetryNetwork: () -> Unit = {},
    onCancelOffline: () -> Unit = {},
) {
    val qr = state.qr
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!networkOnline) {
            OfflineLoginPanel(
                canceled = offlineCanceled,
                onRetry = onRetryNetwork,
                onCancel = onCancelOffline,
            )
            return@Column
        }
        Box(
            modifier = Modifier
                .size(210.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            when (qr.status) {
                QrStatus.LOADING, QrStatus.IDLE -> CircularProgressIndicator(color = Ink)
                QrStatus.ERROR, QrStatus.EXPIRED -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Ink.copy(alpha = 0.55f),
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (qr.status == QrStatus.EXPIRED) "二维码已过期" else "生成失败",
                        style = MaterialTheme.typography.labelMedium,
                        color = Ink.copy(alpha = 0.65f),
                    )
                }
                else -> {
                    val image = remember(qr.imageData) { decodeQr(qr.imageData) }
                    if (image != null) {
                        Image(
                            bitmap = image,
                            contentDescription = "登录二维码",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (qr.status == QrStatus.SCANNED) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = qr.message.ifBlank { "请使用网易云音乐 App 扫码" },
                style = MaterialTheme.typography.bodySmall,
                color = when (qr.status) {
                    QrStatus.SCANNED -> Mint
                    QrStatus.ERROR, QrStatus.EXPIRED -> MaterialTheme.colorScheme.error
                    else -> Mist
                },
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = vm::refreshQr) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("刷新二维码", style = MaterialTheme.typography.labelSmall)
        }
        Text(
            text = "扫码登录最稳定，不需要在第三方客户端输入密码。",
            style = MaterialTheme.typography.labelSmall,
            color = Mist.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun OfflineLoginPanel(
    canceled: Boolean,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.94f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = Ink.copy(alpha = 0.52f),
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (canceled) "已取消登录" else "网络未连接",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (canceled) "检查网络后可以重新连接并生成登录二维码" else "请检查 Wi-Fi 或移动网络，连接后再试",
            style = MaterialTheme.typography.bodySmall,
            color = Mist,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onRetry) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("重试连接")
            }
            if (!canceled) {
                Spacer(Modifier.width(16.dp))
                TextButton(onClick = onCancel) {
                    Text("取消")
                }
            }
        }
    }
}

@Composable
private fun rememberNetworkOnline(context: Context): Boolean {
    var online by remember { mutableStateOf(isNetworkOnline(context)) }
    DisposableEffect(context) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                online = isNetworkOnline(context)
            }
            override fun onLost(network: Network) {
                online = isNetworkOnline(context)
            }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                online = isNetworkOnline(context)
            }
        }
        runCatching { manager?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { manager?.unregisterNetworkCallback(callback) } }
    }
    return online
}

private fun isNetworkOnline(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

@Composable
private fun LoginButton(text: String, loading: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Sky, Mint.copy(alpha = 0.95f)),
                )
            )
            .clickable(enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Ink,
                strokeWidth = 2.5.dp,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun MessageBox(text: String, isError: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.10f)
                else Mint.copy(alpha = 0.09f)
            )
            .border(
                1.dp,
                if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                else Mint.copy(alpha = 0.22f),
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (isError) MaterialTheme.colorScheme.error else Mint,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else Mint,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
        },
        trailingIcon = trailing,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onDone = { onDone?.invoke() },
        ),
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
    )
}

private fun decodeQr(data: String): androidx.compose.ui.graphics.ImageBitmap? {
    if (data.isBlank()) return null
    if (data.startsWith("http://") || data.startsWith("https://")) {
        return runCatching {
            val matrix = QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, 720, 720)
            val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
            for (x in 0 until matrix.width) {
                for (y in 0 until matrix.height) {
                    bitmap.setPixel(
                        x,
                        y,
                        if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE,
                    )
                }
            }
            bitmap.asImageBitmap()
        }.getOrNull()
    }
    return runCatching {
        val base64 = data.substringAfter(",", data)
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}
