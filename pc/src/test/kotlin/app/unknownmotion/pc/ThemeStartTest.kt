package app.unknownmotion.pc

import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import app.unknownmotion.desk.DeskAppState
import app.unknownmotion.ui.theme.Am
import app.unknownmotion.ui.theme.Palette
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

@OptIn(ExperimentalTestApi::class)
class ThemeStartTest {
    @Test fun aSavedDarkThemeIsShownWhenTheAppStartsInsideTheFirstComposition() = runComposeUiTest {
        val dir = File("build/theme-start-data").also { it.deleteRecursively(); File(it, "prefs").mkdirs() }
        File(dir, "prefs/settings.properties").writeText("theme=Dark\nonboarding=9\nlookChosen=true\n")
        System.setProperty("am.data", dir.absolutePath)
        System.setProperty("am.systemDark", "false")
        var made: DeskAppState? = null
        setContent {
            val desk = remember { DeskAppState() }
            made = desk
            Text(Am.palette.HomeBg.toString())
        }
        waitForIdle()
        assertEquals("Dark", made!!.settings.theme)
        assertEquals(Palette.Dark.HomeBg, Am.palette.HomeBg)
    }
}
