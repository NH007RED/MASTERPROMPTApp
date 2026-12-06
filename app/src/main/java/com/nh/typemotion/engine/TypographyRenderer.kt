package com.nh.typemotion.engine

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.nh.typemotion.model.TextAlignMode

object TypographyRenderer {

    fun drawTextLayer(
        canvas: Canvas,
        eval: EvaluatedLayer,
        canvasWidth: Int,
        canvasHeight: Int,
        fontManager: FontManager
    ) {
        val props = eval.layer.textProps ?: return
        val visibleText = AnimationEngine.applyTextReveal(
            text = props.text,
            fraction = eval.textRevealFraction,
            wordByWord = eval.wordByWordMode
        )
        if (visibleText.isEmpty()) return

        val scaleFactor = canvasWidth / 1080f
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = fontManager.resolveTypeface(
                fontId = props.fontId,
                fontFilePath = props.fontFilePath,
                isBold = props.isBold,
                isItalic = props.isItalic
            )
            textSize = (eval.fontSizeSp * scaleFactor).coerceAtLeast(8f)
            letterSpacing = eval.letterSpacingEm
            isUnderlineText = props.isUnderline
            alpha = (eval.opacity * 255f).toInt().coerceIn(0, 255)
        }

        val maxLayoutWidth = (canvasWidth * 0.88f).toInt().coerceAtLeast(64)
        val alignment = when (props.alignment) {
            TextAlignMode.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignMode.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignMode.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val layout = StaticLayout.Builder
            .obtain(visibleText, 0, visibleText.length, textPaint, maxLayoutWidth)
            .setAlignment(alignment)
            .setLineSpacing(0f, props.lineSpacingMultiplier.coerceIn(0.6f, 3f))
            .setIncludePad(false)
            .build()

        val cx = eval.posX * canvasWidth
        val cy = eval.posY * canvasHeight

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(eval.rotationDeg)
        canvas.scale(eval.scaleX, eval.scaleY)

        if (eval.wipeProgress < 0.999f) {
            val halfW = layout.width / 2f
            val halfH = layout.height / 2f + 32f
            canvas.clipRect(-halfW, -halfH, -halfW + layout.width * eval.wipeProgress, halfH)
        }

        canvas.translate(-layout.width / 2f, -layout.height / 2f)

        // Blur effect
        if (eval.blurRadius > 0.5f) {
            textPaint.maskFilter = BlurMaskFilter(
                (eval.blurRadius * scaleFactor).coerceIn(1f, 40f),
                BlurMaskFilter.Blur.NORMAL
            )
        }

        // Glow pass
        if (eval.glowStrength > 0.5f) {
            val glowPaint = TextPaint(textPaint).apply {
                color = props.glowColor.toInt()
                alpha = (eval.opacity * 210f).toInt().coerceIn(0, 255)
                maskFilter = BlurMaskFilter(
                    (eval.glowStrength * scaleFactor).coerceIn(1f, 48f),
                    BlurMaskFilter.Blur.OUTER
                )
            }
            val glowLayout = StaticLayout.Builder
                .obtain(visibleText, 0, visibleText.length, glowPaint, maxLayoutWidth)
                .setAlignment(alignment)
                .setLineSpacing(0f, props.lineSpacingMultiplier.coerceIn(0.6f, 3f))
                .setIncludePad(false)
                .build()
            glowLayout.draw(canvas)
        }

        // Shadow
        if (eval.shadowRadius > 0.5f) {
            textPaint.setShadowLayer(
                eval.shadowRadius * scaleFactor,
                props.shadowOffsetX * scaleFactor,
                props.shadowOffsetY * scaleFactor,
                props.shadowColor.toInt()
            )
        }

        // Stroke pass
        if (eval.strokeWidthPx > 0.2f) {
            val strokePaint = TextPaint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = eval.strokeWidthPx * scaleFactor
                strokeJoin = Paint.Join.ROUND
                color = props.strokeColor.toInt()
                clearShadowLayer()
            }
            val strokeLayout = StaticLayout.Builder
                .obtain(visibleText, 0, visibleText.length, strokePaint, maxLayoutWidth)
                .setAlignment(alignment)
                .setLineSpacing(0f, props.lineSpacingMultiplier.coerceIn(0.6f, 3f))
                .setIncludePad(false)
                .build()
            strokeLayout.draw(canvas)
        }

        // Fill pass (solid or gradient)
        if (props.useGradientFill) {
            textPaint.shader = LinearGradient(
                0f,
                0f,
                layout.width.toFloat().coerceAtLeast(1f),
                layout.height.toFloat().coerceAtLeast(1f),
                props.gradientStartColor.toInt(),
                props.gradientEndColor.toInt(),
                Shader.TileMode.CLAMP
            )
        } else {
            textPaint.color = props.fillColor.toInt()
        }

        layout.draw(canvas)
        canvas.restore()
    }
}
