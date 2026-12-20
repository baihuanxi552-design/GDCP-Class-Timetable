import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

class TimetableTabs(private val weeks: Boolean, private val onSelect: (Int) -> Unit) {
    var selected by mutableIntStateOf(0)
    private val labels = if (weeks) (1..20).map { "第 $it 周" } else listOf("日课表", "周课表")

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    fun controller() = ComposeUIViewController(configure = { opaque = false }) {
        MiuixTheme(colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TabRow(
                    tabs = labels,
                    selectedTabIndex = selected,
                    onTabSelected = {
                        selected = it
                        onSelect(it)
                    },
                    minWidth = if (weeks) 74.dp else 82.dp,
                    maxWidth = if (weeks) 92.dp else 154.dp,
                    height = 42.dp,
                    itemSpacing = 6.dp,
                )
            }
        }
    }
}
