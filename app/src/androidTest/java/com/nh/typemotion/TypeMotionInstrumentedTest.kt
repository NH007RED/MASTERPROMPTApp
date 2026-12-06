package com.nh.typemotion

import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nh.typemotion.engine.ExportEngine
import com.nh.typemotion.engine.FontManager
import com.nh.typemotion.engine.FrameCompositor
import com.nh.typemotion.model.BackgroundConfig
import com.nh.typemotion.model.BackgroundType
import com.nh.typemotion.model.ExportConfig
import com.nh.typemotion.model.ExportFormat
import com.nh.typemotion.model.ExportResolution
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.model.Project
import com.nh.typemotion.model.TextLayerProps
import com.nh.typemotion.model.TimelineLayer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TypeMotionInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesAndShowsTypeMotion() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("TypeMotion").assertIsDisplayed()
    }

    @Test
    fun pngAndGifExportProduceValidFilesWithAlpha() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fontManager = FontManager(context)
        val compositor = FrameCompositor(fontManager)
        val exportEngine = ExportEngine(context, compositor, fontManager)

        val project = Project(
            name = "IntegrationTest",
            fps = 24,
            durationUs = 500_000L,
            background = BackgroundConfig(type = BackgroundType.TRANSPARENT),
            layers = listOf(
                TimelineLayer(
                    name = "Title",
                    type = LayerType.TEXT,
                    startTimeUs = 0L,
                    endTimeUs = 500_000L,
                    textProps = TextLayerProps(text = "TEST")
                )
            )
        )

        val pngResult = exportEngine.exportProject(
            project = project,
            config = ExportConfig(
                format = ExportFormat.PNG_STILL,
                resolution = ExportResolution.RES_480P,
                transparentBackground = true
            ),
            isCancelled = { false },
            onProgress = {}
        )
        assertTrue(pngResult.isSuccess)
        val pngRecord = pngResult.getOrThrow()
        val pngFile = File(pngRecord.filePath)
        assertTrue(pngFile.exists() && pngFile.length() > 0)
        val decoded = BitmapFactory.decodeFile(pngFile.absolutePath)
        assertTrue(decoded.hasAlpha())
        assertEquals(pngRecord.width, decoded.width)
        decoded.recycle()
        pngFile.delete()

        val gifResult = exportEngine.exportProject(
            project = project,
            config = ExportConfig(
                format = ExportFormat.GIF,
                resolution = ExportResolution.RES_480P,
                fps = 12
            ),
            isCancelled = { false },
            onProgress = {}
        )
        assertTrue(gifResult.isSuccess)
        val gifFile = File(gifResult.getOrThrow().filePath)
        assertTrue(gifFile.exists() && gifFile.length() > 100)
        gifFile.delete()
    }
}
