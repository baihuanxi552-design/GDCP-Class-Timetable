package cn.gdcp.timetable

import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/** Shared Miuix OS4 Glass shell; the school's login form remains on its own origin. */
class JwImportUi {
    private var message by mutableStateOf("已有登录状态时直接进入教务系统。首页加载后，确认学期并解析个人课表。")
    private var busy by mutableStateOf(false)
    private var preview by mutableStateOf<String?>(null)
    private var saveAction: Runnable? = null

    fun updateMessage(value: String) { message = value }
    fun updateBusy(value: Boolean) { busy = value }
    fun showPreview(value: String, save: Runnable) {
        preview = value
        saveAction = save
        message = "解析完成，请核对后保存。"
    }

    fun dismissPreview(): Boolean {
        if (preview == null) return false
        preview = null
        saveAction = null
        return true
    }

    fun mount(activity: ComponentActivity, web: WebView, parse: Runnable) {
        activity.setContent {
            val goBack = {
                if (!dismissPreview()) {
                    if (web.canGoBack()) web.goBack() else activity.finish()
                }
            }
            BackHandler { goBack() }
            val controller = remember { ThemeSettings.load(activity).toController() }
            MiuixTheme(controller = controller) {
                val colors = MiuixTheme.colorScheme
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .safeDrawingPadding()
                        .imePadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("教务系统", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        GlassDialogButton(
                            onClick = { goBack() },
                            role = GlassDialogButtonRole.Normal,
                        ) { Text("返回") }
                    }
                    Text(message, fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
                    if (preview == null) {
                        AndroidView(
                            factory = { web },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp)),
                        )
                        GlassDialogButton(
                            onClick = { parse.run() },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            role = GlassDialogButtonRole.Primary,
                        ) {
                            Text(if (busy) "正在解析全部教学周…" else "解析个人课表")
                        }
                        Text(
                            "课程和登录状态保留在本机。若教务系统提示会话过期，请重新登录。",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    } else {
                        Column(
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Text("确认个人课表", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            GlassCard(insideMargin = PaddingValues(24.dp), colors = appGlassCardColors()) {
                                Text(preview!!, fontSize = 17.sp)
                            }
                            Text(
                                "保留自建课程及校区作息，替换上次导入的个人课表。",
                                fontSize = 14.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                        GlassDialogButton(
                            onClick = { saveAction?.run() },
                            modifier = Modifier.fillMaxWidth(),
                            role = GlassDialogButtonRole.Primary,
                        ) { Text("保存并查看课表") }
                        GlassDialogButton(
                            onClick = {
                                preview = null
                                saveAction = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            role = GlassDialogButtonRole.Normal,
                        ) { Text("返回教务页面") }
                    }
                }
            }
        }
    }
}
