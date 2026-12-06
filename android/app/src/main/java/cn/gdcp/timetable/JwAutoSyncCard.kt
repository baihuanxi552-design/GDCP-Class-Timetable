package cn.gdcp.timetable

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * 设置页中的「教务账号与自动同步」OS4 玻璃卡片。
 * 负责学号密码的验证、硬件加密保存、修改与清除；一键手动同步入口位于「关于」页。
 */
@Composable
fun JwAutoSyncCard(onUpdated: () -> Unit) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val prefs = remember(context) { JwAutoSync.prefs(context) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current

    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val enabled = remember(revision) { JwAutoSync.isEnabled(context) }
    val hasCred = remember(revision) { JwAutoSync.hasCredentials(context) }
    val authFailed = remember(revision) { JwAutoSync.isAuthFailed(context) }
    val busy = remember(revision) { JwAutoSync.isBusy() }
    val masked = remember(revision) { JwAutoSync.maskedAccount(context) }
    val lastSuccess = remember(revision) { JwAutoSync.lastSuccess(context) }
    val message = remember(revision) { JwAutoSync.statusMessage(context) }

    var editing by rememberSaveable { mutableStateOf(false) }
    var accountInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    val showForm = !enabled || !hasCred || authFailed || editing

    GlassCard(insideMargin = PaddingValues(18.dp), colors = appGlassCardColors()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("教务账号与自动同步", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (!showForm) {
                if (masked.isNotEmpty()) {
                    Text(
                        "已保存教务学号：$masked",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                if (lastSuccess > 0L) {
                    val timeText = Instant.ofEpochMilli(lastSuccess)
                        .atZone(ScheduleData.ZONE)
                        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm:ss"))
                    Text(
                        "上次同步：$timeText",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                if (message.isNotEmpty()) {
                    Text(
                        message,
                        fontSize = 13.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                Text(
                    "可在“关于”页一键点击“同步教务系统”，打开应用也会自动检查更新。",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                GlassDialogButton(
                    onClick = {
                        passwordInput = ""
                        editing = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("修改账号密码")
                }
                GlassDialogButton(
                    onClick = {
                        JwAutoSync.disableAndClear(context)
                        accountInput = ""
                        passwordInput = ""
                        editing = false
                        revision++
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("清除密码并关闭自动同步")
                }
            } else {
                Text(
                    if (authFailed) "教务登录认证失败或密码已更改，请重新输入学号和密码。"
                    else "验证登录成功后，将通过系统硬件密钥加密保存学号与密码；可在“关于”页一键同步，打开应用也会自动更新。",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                @Suppress("DEPRECATION")
                GlassTextField(
                    value = accountInput,
                    onValueChange = { accountInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "教务学号",
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next,
                    ),
                )
                @Suppress("DEPRECATION")
                GlassTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "教务密码",
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                )
                if (message.isNotEmpty()) {
                    Text(
                        message,
                        fontSize = 13.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                GlassDialogButton(
                    onClick = {
                        focus.clearFocus()
                        keyboard?.hide()
                        JwAutoSync.loginAndEnable(context, accountInput, passwordInput) {
                            revision++
                            if (JwAutoSync.isEnabled(context) && !JwAutoSync.isAuthFailed(context)) {
                                passwordInput = ""
                                editing = false
                                onUpdated()
                            }
                        }
                    },
                    enabled = !busy && accountInput.isNotBlank() && passwordInput.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(if (busy) "正在验证并保存…" else "验证并保存账号密码")
                }
                if (editing && enabled && hasCred && !authFailed) {
                    GlassDialogButton(
                        onClick = {
                            passwordInput = ""
                            editing = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        role = GlassDialogButtonRole.Normal,
                    ) {
                        Text("取消修改")
                    }
                }
            }
            Text(
                "仅通过 AndroidKeyStore 硬件级 AES-GCM 加密保存在本机，不参与本地备份导出。",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}
