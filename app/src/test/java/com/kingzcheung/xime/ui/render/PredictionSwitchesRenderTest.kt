package com.kingzcheung.xime.ui.render

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.service.EnglishNextWords
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.EnglishSuggestionToggles
import com.kingzcheung.xime.ui.settings.PredictionSwitches
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.ui.theme.XimeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PredictionSwitchesRenderTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun independentRowsShareTheEnglishInputChoices() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        KeyboardThemes.initFromConfig(app)
        SettingsPreferences.getPrefsPublic(app).edit().clear()
            .putBoolean(SettingsPreferences.KEY_SMART_PREDICTION_ENABLED, false).commit()
        val chinese = mutableStateOf(SettingsPreferences.isSmartPredictionEnabled(app))
        val englishPage = mutableStateOf(false)
        val dark = mutableStateOf(false)
        rule.setContent {
            XimeTheme(darkTheme = dark.value) {
                Surface {
                    Column(Modifier.padding(16.dp)) {
                        if (englishPage.value) EnglishSuggestionToggles()
                        else PredictionSwitches(chinese.value, loading = false) {
                            SettingsPreferences.setSmartPredictionEnabled(app, it)
                            chinese.value = it
                        }
                    }
                }
            }
        }
        val switches = rule.onAllNodes(isToggleable(), useUnmergedTree = true)
        fun verify(zh: Boolean, completion: Boolean, next: Boolean) {
            // 定制版：英文补全/英文下一词已从智能联想页移到英文输入页，智能联想页只剩中文上屏联想 1 个开关。
            switches.assertCountEquals(1)
            if (zh) switches[0].assertIsOn() else switches[0].assertIsOff()
            assertEquals(zh, SettingsPreferences.isSmartPredictionEnabled(app))
            assertEquals(completion, SettingsPreferences.isDirectWordCompletionEnabled(app))
            assertEquals(next, EnglishNextWords.isEnabled(app))
        }
        fun capture(name: String) {
            val output = System.getenv("CYIME_RENDER_OUT")?.takeIf { it.isNotBlank() } ?: return
            val root = rule.activity.window.decorView
            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            rule.runOnIdle { root.draw(android.graphics.Canvas(bitmap)) }
            File(output).mkdirs()
            File(output, "prediction-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // 智能联想页：只有中文上屏联想，英文开关已移走。
        verify(false, false, false)
        rule.onNodeWithText("中文上屏联想").performClick()
        verify(true, false, false)
        capture("chinese")
        // 英文输入页：英文补全、英文下一词两个开关，状态与设置共享。
        rule.runOnIdle { englishPage.value = true }
        switches.assertCountEquals(2)
        switches[0].assertIsOff().performClick()
        switches[1].assertIsOff().performClick()
        assertEquals(true, SettingsPreferences.isDirectWordCompletionEnabled(app))
        assertEquals(true, EnglishNextWords.isEnabled(app))
        capture("english")
        rule.runOnIdle { englishPage.value = false; dark.value = true }
        verify(true, true, true)
    }
}
