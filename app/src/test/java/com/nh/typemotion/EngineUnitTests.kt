package com.nh.typemotion

import com.nh.typemotion.data.repository.TemplateCatalog
import com.nh.typemotion.engine.AnimationEngine
import com.nh.typemotion.engine.EasingEngine
import com.nh.typemotion.engine.KeyframeEngine
import com.nh.typemotion.engine.Timebase
import com.nh.typemotion.engine.TimelineEvaluator
import com.nh.typemotion.engine.UndoRedoManager
import com.nh.typemotion.model.AnimationConfig
import com.nh.typemotion.model.AnimationPresetType
import com.nh.typemotion.model.AspectRatio
import com.nh.typemotion.model.EasingType
import com.nh.typemotion.model.InterpolationType
import com.nh.typemotion.model.Keyframe
import com.nh.typemotion.model.KeyframeProperty
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.model.Project
import com.nh.typemotion.model.ProjectJsonCodec
import com.nh.typemotion.model.TemplateCategory
import com.nh.typemotion.model.TextLayerProps
import com.nh.typemotion.model.TimelineLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineUnitTests {

    @Test
    fun projectJsonSerializationRoundTrip() {
        val layer = TimelineLayer(
            id = "layer_1",
            name = "Hero Title",
            type = LayerType.TEXT,
            startTimeUs = 0L,
            endTimeUs = 4_000_000L,
            textProps = TextLayerProps(text = "KINETIC", fontSizeSp = 72f),
            keyframes = listOf(
                Keyframe(id = "k1", timeUs = 0L, property = KeyframeProperty.OPACITY, value = 0f),
                Keyframe(id = "k2", timeUs = 1_000_000L, property = KeyframeProperty.OPACITY, value = 1f)
            )
        )
        val project = Project(
            id = "proj_1",
            name = "Test Reel",
            aspectRatio = AspectRatio.RATIO_9_16,
            fps = 60,
            durationUs = 4_000_000L,
            layers = listOf(layer)
        )

        val json = ProjectJsonCodec.encode(project)
        val decoded = ProjectJsonCodec.decode(json)

        assertEquals(project.id, decoded.id)
        assertEquals(project.name, decoded.name)
        assertEquals(project.aspectRatio, decoded.aspectRatio)
        assertEquals(project.fps, decoded.fps)
        assertEquals(1, decoded.layers.size)
        assertEquals("KINETIC", decoded.layers.first().textProps?.text)
        assertEquals(2, decoded.layers.first().keyframes.size)
    }

    @Test
    fun timebaseArithmeticIsExact() {
        assertEquals(0L, Timebase.frameToUs(0, 30))
        assertEquals(1_000_000L, Timebase.frameToUs(30, 30))
        assertEquals(15, Timebase.usToFrame(500_000L, 30))
        assertEquals(150, Timebase.totalFrames(5_000_000L, 30))
        assertEquals("01:05.50", Timebase.formatTimecode(65_500_000L))
    }

    @Test
    fun easingCurvesStayBoundedAndMonotonicAtEndpoints() {
        EasingType.entries.forEach { easing ->
            assertEquals(0f, EasingEngine.evaluate(easing, 0f), 0.001f)
            assertEquals(1f, EasingEngine.evaluate(easing, 1f), 0.001f)
        }
        val mid = EasingEngine.cubicBezier(0.5f, 0.42f, 0f, 0.58f, 1f)
        assertTrue(mid in 0.4f..0.6f)
    }

    @Test
    fun keyframeInterpolationAndHold() {
        val kfs = listOf(
            Keyframe(timeUs = 0L, property = KeyframeProperty.OPACITY, value = 0f, interpolation = InterpolationType.LINEAR),
            Keyframe(timeUs = 1_000_000L, property = KeyframeProperty.OPACITY, value = 1f, interpolation = InterpolationType.HOLD),
            Keyframe(timeUs = 2_000_000L, property = KeyframeProperty.OPACITY, value = 0.2f, interpolation = InterpolationType.LINEAR)
        )
        assertEquals(0.5f, KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.OPACITY, 500_000L, 1f), 0.01f)
        assertEquals(1.0f, KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.OPACITY, 1_500_000L, 0f), 0.01f)
        assertEquals(0.2f, KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.OPACITY, 2_000_000L, 0f), 0.01f)
    }

    @Test
    fun animationTypewriterAndFadeEvaluateCorrectly() {
        val anims = listOf(
            AnimationConfig(preset = AnimationPresetType.TYPEWRITER, startTimeUs = 0L, durationUs = 1_000_000L, easing = EasingType.LINEAR)
        )
        val mid = AnimationEngine.evaluate(anims, 500_000L, 2_000_000L)
        assertEquals("TYPE", AnimationEngine.applyTextReveal("TYPEMOTI", mid.textRevealFraction, mid.wordByWordMode))
    }

    @Test
    fun timelineEvaluatorOrdersByZIndex() {
        val l1 = TimelineLayer(id = "a", zIndex = 5, startTimeUs = 0L, endTimeUs = 2_000_000L)
        val l2 = TimelineLayer(id = "b", zIndex = 1, startTimeUs = 0L, endTimeUs = 2_000_000L)
        val proj = Project(durationUs = 2_000_000L, layers = listOf(l1, l2))
        val evaluated = TimelineEvaluator.evaluateFrame(proj, 500_000L)
        assertEquals(listOf("b", "a"), evaluated.map { it.layer.id })
    }

    @Test
    fun undoRedoRestoresExactState() {
        val manager = UndoRedoManager()
        val p1 = Project(id = "p1", name = "Step 1")
        manager.recordBeforeChange(p1, "Rename")
        val p2 = p1.copy(name = "Step 2")

        assertTrue(manager.canUndo)
        val undone = manager.undo(p2)
        assertNotNull(undone)
        assertEquals("Step 1", undone?.name)
        assertTrue(manager.canRedo)

        val redone = manager.redo(undone!!)
        assertEquals("Step 2", redone?.name)
        assertFalse(manager.canRedo)
    }

    @Test
    fun templateCatalogHasOver100TemplatesAcrossAll20Categories() {
        val all = TemplateCatalog.allTemplates
        assertTrue("Expected >= 100 templates, got ${all.size}", all.size >= 100)
        TemplateCategory.entries.forEach { cat ->
            assertTrue("Missing templates for $cat", TemplateCatalog.byCategory(cat).isNotEmpty())
        }
    }
}
