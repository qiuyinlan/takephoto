package com.localalbum.camera

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val MembershipInk = androidx.compose.ui.graphics.Color(0xFF1C2421)
private val MembershipMoss = androidx.compose.ui.graphics.Color(0xFF6C8F4A)
private val MembershipMuted = androidx.compose.ui.graphics.Color(0xFF707A74)
private val MembershipPaper = androidx.compose.ui.graphics.Color(0xFFF7F8F5)

@Composable
internal fun MembershipScreen(
    onBack: () -> Unit,
    onVerifiedEntitlement: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember { MembershipApi(BuildConfig.MEMBERSHIP_API_BASE_URL) }
    var email by remember { mutableStateOf("") }
    var verificationCode by remember { mutableStateOf("") }
    var redeemCode by remember { mutableStateOf("") }
    var token by remember { mutableStateOf<String?>(null) }
    var account by remember { mutableStateOf<MembershipUser?>(null) }
    var entitlement by remember { mutableStateOf<MembershipEntitlement?>(null) }
    var busy by remember { mutableStateOf(false) }
    var codeSent by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }

    fun showError(error: Throwable) {
        val membershipError = error as? MembershipException
        message = membershipError?.message ?: "会员服务连接失败，请检查网络后重试"
        messageIsError = true
        if (membershipError?.httpStatus == 401) {
            MembershipTokenStore.clear(context)
            token = null
            account = null
            entitlement = null
            onVerifiedEntitlement(false)
        }
    }

    suspend fun refreshSession(accessToken: String) {
        val user = api.account(accessToken)
        val currentEntitlement = api.entitlement(accessToken)
        MembershipTokenStore.saveEntitlement(context, currentEntitlement)
        account = user
        email = user.email
        entitlement = currentEntitlement
        onVerifiedEntitlement(MembershipTokenStore.isEntitlementActive(context))
    }

    LaunchedEffect(Unit) {
        val savedToken = MembershipTokenStore.load(context) ?: return@LaunchedEffect
        token = savedToken
        busy = true
        runCatching { refreshSession(savedToken) }
            .onFailure(::showError)
        busy = false
    }

    BackHandler(onBack = onBack)
    Scaffold(containerColor = MembershipPaper, topBar = {
        Row(
            Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
            Text("会员", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MembershipMoss)
            Text("此功能需要会员", color = MembershipInk, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            Text("登录后可查询权益并使用人工兑换码开通会员。", color = MembershipMuted, modifier = Modifier.padding(top = 8.dp))
            if (!BuildConfig.MEMBERSHIP_API_BASE_URL.startsWith("https://", ignoreCase = true)) {
                Text("会员服务地址尚未配置，请稍后重试。", color = MembershipMuted, modifier = Modifier.padding(top = 12.dp))
            }
            if (account != null) {
                Text(account!!.email, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 28.dp))
                TextButton(
                    onClick = {
                        val currentToken = token ?: return@TextButton
                        busy = true
                        message = null
                        scope.launch {
                            runCatching { refreshSession(currentToken) }
                                .onSuccess { message = "会员状态已更新"; messageIsError = false }
                                .onFailure(::showError)
                            busy = false
                        }
                    },
                    enabled = !busy,
                ) { Text("刷新会员状态") }
                val status = entitlement
                Text(
                    when {
                        status == null -> "会员状态未查询"
                        status.active && status.validUntil == null -> "会员有效 · 永久"
                        status.active -> "会员有效 · 到期时间戳 ${status.validUntil}"
                        else -> "会员未开通或已过期"
                    },
                    color = if (status?.active == true) MembershipMoss else MembershipMuted,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = redeemCode,
                    onValueChange = { redeemCode = it },
                    label = { Text("人工兑换码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val currentToken = token ?: return@Button
                        busy = true
                        message = null
                        scope.launch {
                            runCatching { api.redeem(currentToken, redeemCode.trim()) }
                                .onSuccess { result ->
                                    MembershipTokenStore.saveEntitlement(context, result)
                                    entitlement = result
                                    redeemCode = ""
                                    onVerifiedEntitlement(MembershipTokenStore.isEntitlementActive(context))
                                    message = "兑换成功"
                                    messageIsError = false
                                }
                                .onFailure(::showError)
                            busy = false
                        }
                    },
                    enabled = !busy && redeemCode.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) { Text("提交兑换码") }
                    TextButton(
                    onClick = {
                        val currentToken = token ?: return@TextButton
                        busy = true
                        scope.launch {
                            val logoutFailure = runCatching { api.logout(currentToken) }.exceptionOrNull()
                            MembershipTokenStore.clear(context)
                            token = null
                            account = null
                            entitlement = null
                            redeemCode = ""
                            onVerifiedEntitlement(false)
                            message = logoutFailure?.let { (it as? MembershipException)?.message ?: "已退出本机账号" }
                            messageIsError = logoutFailure != null
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.padding(top = 8.dp),
                ) { Text("退出账号") }
            } else {
                Spacer(Modifier.height(28.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("邮箱") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (codeSent) {
                    OutlinedTextField(
                        value = verificationCode,
                        onValueChange = { verificationCode = it.filter(Char::isDigit).take(6) },
                        label = { Text("6 位验证码") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                }
                Button(
                    onClick = {
                        busy = true
                        message = null
                        scope.launch {
                            runCatching { api.sendCode(email.trim()) }
                                .onSuccess { codeSent = true; message = "验证码已发送"; messageIsError = false }
                                .onFailure(::showError)
                            busy = false
                        }
                    },
                    enabled = !busy && email.contains("@"),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                ) { Text(if (codeSent) "重新发送验证码" else "发送邮箱验证码") }
                if (codeSent) {
                    Button(
                        onClick = {
                            busy = true
                            message = null
                            scope.launch {
                                runCatching { api.verifyCode(email.trim(), verificationCode) }
                                    .onSuccess { accessToken ->
                                        MembershipTokenStore.save(context, accessToken)
                                        token = accessToken
                                        verificationCode = ""
                                        runCatching { refreshSession(accessToken) }
                                            .onFailure(::showError)
                                    }
                                    .onFailure(::showError)
                                busy = false
                            }
                        },
                        enabled = !busy && verificationCode.length == 6,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    ) { Text("验证并登录") }
                }
            }
            if (busy) CircularProgressIndicator(color = MembershipMoss, modifier = Modifier.padding(top = 20.dp))
            message?.let {
                Text(it, color = if (messageIsError) MaterialTheme.colorScheme.error else MembershipMoss, modifier = Modifier.padding(top = 16.dp))
            }
            TextButton(onClick = onBack, modifier = Modifier.padding(top = 20.dp)) { Text("返回") }
        }
    }
}
