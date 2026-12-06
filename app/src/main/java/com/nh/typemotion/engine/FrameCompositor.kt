package com.nh.typemotion.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import com.nh.typemotion.model.BackgroundType
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.model.Project
import com.nh.typemotion.model.ShapeType
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class FrameCompositor(
    private val fontManager: FontManager
) {
    private val imageCache = mutableMapOf<String, Bitmap>()

    fun renderFrame(
        project: Project,
        timeUs: Long,
        width: Int,
        height: Int,
        forceTransparentBackground: Boolean = false
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (forceTransparentBackground || project.background.type == BackgroundType.TRANSPARENT) {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        } else {
            drawBackground(canvas, project, timeUs, width, height)
        }

        val evaluatedLayers = TimelineEvaluator.evaluateFrame(project, timeUs)
        for (eval in evaluatedLayers) {
            when (eval.layer.type) {
                LayerType.SHAPE -> drawShapeLayer(canvas, eval, width, height)
                LayerType.IMAGE -> drawImageLayer(canvas, eval, width, height)
                LayerType.VIDEO -> drawVideoLayer(canvas, eval, timeUs, width, height)
                LayerType.TEXT -> TypographyRenderer.drawTextLayer(canvas, eval, width, height, fontManager)
                LayerType.THREE_D_TEXT -> {
                    if (eval.layer.threeDProps?.enabled == true) {
                        ThreeDRenderer.drawThreeDText(canvas, eval, width, height, fontManager)
                    } else {
                        TypographyRenderer.drawTextLayer(canvas, eval, width, height, fontManager)
                    }
                }
                LayerType.PARTICLE, LayerType.AUDIO, LayerType.BACKGROUND -> Unit
            }

            EffectsPipeline.drawLayerEffects(
                canvas = canvas,
                effects = eval.layer.effects,
                glitchIntensity = eval.glitchIntensity,
                timeUs = timeUs,
                width = width,
                height = height
            )
        }

        return bitmap
    }

    private fun drawBackground(
        canvas: Canvas,
        project: Project,
        timeUs: Long,
        width: Int,
        height: Int
    ) {
        val bg = project.background
        when (bg.type) {
            BackgroundType.SOLID -> {
                canvas.drawColor(bg.solidColor.toInt())
            }
            BackgroundType.GRADIENT -> {
                val rad = Math.toRadians(bg.gradientAngleDeg.toDouble())
                val dx = cos(rad).toFloat() * width * 0.5f
                val dy = sin(rad).toFloat() * height * 0.5f
                val cx = width * 0.5f
                val cy = height * 0.5f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx - dx, cy - dy, cx + dx, cy + dy,
                        bg.gradientStartColor.toInt(),
                        bg.gradientEndColor.toInt(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
            BackgroundType.IMAGE -> {
                val bmp = bg.mediaPath?.let { loadBitmap(it) }
                if (bmp != null) {
                    drawBitmapCover(canvas, bmp, width, height, 255)
                } else {
                    canvas.drawColor(bg.solidColor.toInt())
                }
            }
            BackgroundType.VIDEO -> {
                val frame = bg.mediaPath?.let { extractVideoFrame(it, timeUs) }
                if (frame != null) {
                    drawBitmapCover(canvas, frame, width, height, 255)
                    frame.recycle()
                } else {
                    canvas.drawColor(bg.solidColor.toInt())
                }
            }
            BackgroundType.TRANSPARENT -> {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            }
        }
    }

    private fun drawShapeLayer(canvas: Canvas, eval: EvaluatedLayer, width: Int, height: Int) {
        val sp = eval.layer.shapeProps ?: return
        val w = sp.widthFraction * width * eval.scaleX * eval.wipeProgress
        val h = sp.heightFraction * height * eval.scaleY
        val cx = eval.posX * width
        val cy = eval.posY * height
        val alphaInt = (eval.opacity * 255f).toInt().coerceIn(0, 255)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sp.fillColor.toInt()
            alpha = alphaInt
            style = Paint.Style.FILL
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(eval.rotationDeg)
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)
        when (sp.shapeType) {
            ShapeType.RECTANGLE -> canvas.drawRect(rect, paint)
            ShapeType.ROUNDED_RECT -> canvas.drawRoundRect(rect, sp.cornerRadiusPx, sp.cornerRadiusPx, paint)
            ShapeType.CIRCLE -> canvas.drawOval(rect, paint)
            ShapeType.LINE -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = sp.strokeWidthPx.coerceAtLeast(4f)
                canvas.drawLine(-w / 2f, 0f, w / 2f, 0f, paint)
            }
        }
        canvas.restore()
    }

    private fun drawImageLayer(canvas: Canvas, eval: EvaluatedLayer, width: Int, height: Int) {
        val ip = eval.layer.imageProps ?: return
        val bmp = loadBitmap(ip.filePath) ?: return
        val alphaInt = (eval.opacity * 255f).toInt().coerceIn(0, 255)
        canvas.save()
        canvas.translate(eval.posX * width, eval.posY * height)
        canvas.rotate(eval.rotationDeg)
        canvas.scale(eval.scaleX, eval.scaleY)
        val targetW = width * 0.6f
        val targetH = targetW * (bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat())
        val dest = RectF(-targetW / 2f, -targetH / 2f, targetW / 2f, targetH / 2f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = alphaInt
        }
        canvas.drawBitmap(bmp, null, dest, paint)
        canvas.restore()
    }

    private fun drawVideoLayer(canvas: Canvas, eval: EvaluatedLayer, timeUs: Long, width: Int, height: Int) {
        val vp = eval.layer.videoProps ?: return
        val localUs = (timeUs - eval.layer.startTimeUs + vp.trimStartUs).coerceAtLeast(0L)
        val frame = extractVideoFrame(vp.filePath, localUs) ?: return
        val alphaInt = (eval.opacity * 255f).toInt().coerceIn(0, 255)
        canvas.save()
        canvas.translate(eval.posX * width, eval.posY * height)
        canvas.rotate(eval.rotationDeg)
        canvas.scale(eval.scaleX, eval.scaleY)
        val targetW = width * 0.7f
        val targetH = targetW * (frame.height.toFloat() / frame.width.coerceAtLeast(1).toFloat())
        val dest = RectF(-targetW / 2f, -targetH / 2f, targetW / 2f, targetH / 2f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = alphaInt
        }
        canvas.drawBitmap(frame, null, dest, paint)
        canvas.restore()
        frame.recycle()
    }

    private fun drawBitmapCover(canvas: Canvas, bmp: Bitmap, width: Int, height: Int, alphaInt: Int) {
        val scale = maxOf(width.toFloat() / bmp.width.coerceAtLeast(1), height.toFloat() / bmp.height.coerceAtLeast(1))
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = (width - drawW) * 0.5f
        val top = (height - drawH) * 0.5f
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = alphaInt }
        canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), paint)
    }

    private fun loadBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        imageCache[path]?.let { if (!it.isRecycled) return it }
        val file = File(path)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)?.also { imageCache[path] = it }
    }

    private fun extractVideoFrame(path: String, timeUs: Long): Bitmap? {
        if (path.isBlank() || !File(path).exists()) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun clearCache() {
        imageCache.values.forEach { if (!it.isRecycled) it.recycle() }
        imageCache.clear()
    }
}
