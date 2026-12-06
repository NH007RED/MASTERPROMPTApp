package com.nh.typemotion.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import com.nh.typemotion.model.BlendModeType
import com.nh.typemotion.model.EffectConfig
import com.nh.typemotion.model.ParticleType
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object EffectsPipeline {

    fun toPorterDuffMode(blend: BlendModeType): PorterDuff.Mode = when (blend) {
        BlendModeType.NORMAL -> PorterDuff.Mode.SRC_OVER
        BlendModeType.MULTIPLY -> PorterDuff.Mode.MULTIPLY
        BlendModeType.SCREEN -> PorterDuff.Mode.SCREEN
        BlendModeType.OVERLAY -> PorterDuff.Mode.OVERLAY
        BlendModeType.ADD -> PorterDuff.Mode.ADD
    }

    fun drawLayerEffects(
        canvas: Canvas,
        effects: EffectConfig,
        glitchIntensity: Float,
        timeUs: Long,
        width: Int,
        height: Int
    ) {
        val timeSec = timeUs / 1_000_000f

        if (effects.particleType != ParticleType.NONE) {
            drawParticles(canvas, effects.particleType, effects.particleDensity, timeSec, width, height)
        }

        if (effects.lightStreaks > 0.02f) {
            drawLightStreaks(canvas, effects.lightStreaks, timeSec, width, height)
        }

        if (glitchIntensity > 0.05f) {
            drawGlitchSlices(canvas, glitchIntensity, timeUs, width, height)
        }

        if (effects.vignetteStrength > 0.02f) {
            drawVignette(canvas, effects.vignetteStrength, width, height)
        }

        if (effects.noiseAmount > 0.02f) {
            drawNoiseGrain(canvas, effects.noiseAmount, timeUs, width, height)
        }
    }

    private fun drawParticles(
        canvas: Canvas,
        type: ParticleType,
        density: Float,
        timeSec: Float,
        width: Int,
        height: Int
    ) {
        val count = (density.coerceIn(0.1f, 1f) * 48f).toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(42)
        for (i in 0 until count) {
            val baseX = rng.nextFloat()
            val baseY = rng.nextFloat()
            val speed = 0.06f + rng.nextFloat() * 0.14f
            val radiusBase = (2f + rng.nextFloat() * 4f) * (width / 1080f)

            val x: Float
            val y: Float
            when (type) {
                ParticleType.SNOW -> {
                    x = ((baseX + sin(timeSec * 1.4f + i) * 0.04f) * width).mod(width.toFloat())
                    y = ((baseY + timeSec * speed) * height).mod(height.toFloat())
                    paint.color = Color.argb(180, 255, 255, 255)
                }
                ParticleType.SPARKS -> {
                    x = ((baseX + cos(timeSec * 2f + i) * 0.03f) * width).mod(width.toFloat())
                    y = ((baseY - timeSec * speed * 1.4f + 10f) * height).mod(height.toFloat())
                    paint.color = Color.argb(210, 255, 210, 110)
                }
                ParticleType.BOKEH -> {
                    x = ((baseX + sin(timeSec * 0.5f + i) * 0.03f) * width).mod(width.toFloat())
                    y = ((baseY - timeSec * speed * 0.4f + 10f) * height).mod(height.toFloat())
                    paint.color = Color.argb(55, 255, 255, 255)
                    canvas.drawCircle(x, y, radiusBase * 3.5f, paint)
                    continue
                }
                ParticleType.DUST, ParticleType.NONE -> {
                    x = ((baseX + timeSec * speed * 0.3f) * width).mod(width.toFloat())
                    y = ((baseY + sin(timeSec + i) * 0.02f) * height).mod(height.toFloat())
                    paint.color = Color.argb(120, 235, 235, 240)
                }
            }
            canvas.drawCircle(x, y, radiusBase, paint)
        }
    }

    private fun drawLightStreaks(
        canvas: Canvas,
        strength: Float,
        timeSec: Float,
        width: Int,
        height: Int
    ) {
        val alpha = (strength.coerceIn(0f, 1f) * 90f).toInt()
        val shift = ((timeSec * 0.25f) % 1.4f) - 0.2f
        val xCenter = shift * width
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                xCenter - width * 0.2f,
                0f,
                xCenter + width * 0.2f,
                height.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun drawGlitchSlices(
        canvas: Canvas,
        intensity: Float,
        timeUs: Long,
        width: Int,
        height: Int
    ) {
        val seed = (timeUs / 50_000L).toInt()
        val rng = Random(seed)
        val slices = (intensity * 10).toInt().coerceIn(1, 10)
        val paint = Paint()
        for (i in 0 until slices) {
            val top = rng.nextFloat() * height
            val sliceH = (8f + rng.nextFloat() * 28f) * (height / 720f)
            paint.color = if (i % 2 == 0) Color.argb(60, 255, 40, 80) else Color.argb(60, 40, 230, 255)
            val offsetX = (rng.nextFloat() - 0.5f) * 40f * intensity
            canvas.drawRect(offsetX, top, width + offsetX, top + sliceH, paint)
        }
    }

    private fun drawVignette(canvas: Canvas, strength: Float, width: Int, height: Int) {
        val alpha = (strength.coerceIn(0f, 1f) * 200f).toInt()
        val radius = maxOf(width, height) * 0.72f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f,
                height * 0.5f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 0, 0, 0)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun drawNoiseGrain(canvas: Canvas, amount: Float, timeUs: Long, width: Int, height: Int) {
        val rng = Random((timeUs / 33_333L).toInt())
        val dots = (amount.coerceIn(0f, 1f) * 320f).toInt()
        val paint = Paint()
        val alpha = (amount * 75f).toInt().coerceIn(10, 80)
        for (i in 0 until dots) {
            paint.color = if (i % 2 == 0) Color.argb(alpha, 255, 255, 255) else Color.argb(alpha, 0, 0, 0)
            val x = rng.nextFloat() * width
            val y = rng.nextFloat() * height
            canvas.drawRect(x, y, x + 2.5f, y + 2.5f, paint)
        }
    }
}
