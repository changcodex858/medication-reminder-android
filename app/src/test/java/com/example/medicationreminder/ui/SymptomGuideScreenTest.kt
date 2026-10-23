package com.example.medicationreminder.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.medicationreminder.ui.theme.MedicationReminderTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SymptomGuideScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun `offline reference loads searches and exposes guidance sections`() {
        compose.setContent { MedicationReminderTheme { SymptomGuideScreen() } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("症状（56）").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("搜索症状、原因或编号").performTextInput("闭角型")
        compose.onNodeWithText("找到 1 条 · 内容可离线查看").assertExists()
        compose.onNodeWithText("51. 突然剧烈眼痛、眼红、视物模糊，可伴恶心或看灯有彩虹圈").assertExists()
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { view.draw(Canvas(image)) }
        val output = File("build/reports/visual/symptom-reference.png")
        requireNotNull(output.parentFile).mkdirs()
        output.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        compose.onNodeWithText("搜索症状、原因或编号").performTextReplacement("不存在的关键词xyz")
        compose.onNodeWithText("未找到匹配条目，请尝试其他关键词。没有匹配结果不代表没有健康问题。").assertExists()
        compose.onNodeWithContentDescription("清空搜索").performClick()
        compose.onNodeWithText("症状组合").performClick()
        compose.onNodeWithText("口渴＋尿多＋消瘦").assertExists()
        compose.onNodeWithText("就医与须知").performClick()
        compose.onNodeWithText("阅读前请了解").assertExists()
    }
}
