package com.nh.typemotion.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.opengl.EGL14
import android.opengl.Matrix
import android.text.TextPaint
import com.nh.typemotion.model.MaterialType
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Genuine 3D extruded text geometry renderer.
 * Extracts glyph vector contours via Paint.getTextPath + PathMeasure,
 * constructs a 3D extruded mesh (front face, back face, side extrusion quads),
 * transforms vertices with 3D rotation & perspective matrices, computes directional +
 * ambient + specular Blinn-Phong lighting per face normal, and depth-sorts faces.
 */
object ThreeDRenderer {

    private data class Vec3(val x: Float, val y: Float, val z: Float)

    private data class QuadFace(
        val v0: Vec3,
        val v1: Vec3,
        val v2: Vec3,
        val v3: Vec3,
        val normal: Vec3,
        val avgZ: Float,
        val baseColor: Int,
        val material: MaterialType
    )

    fun isOpenGlEsSupported(): Boolean {
        return runCatching {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            display != EGL14.EGL_NO_DISPLAY
        }.getOrDefault(false)
    }

    fun drawThreeDText(
        canvas: Canvas,
        eval: EvaluatedLayer,
        canvasWidth: Int,
        canvasHeight: Int,
        fontManager: FontManager
    ) {
        val textProps = eval.layer.textProps ?: return
        val td = eval.layer.threeDProps ?: return
        val visibleText = AnimationEngine.applyTextReveal(
            text = textProps.text,
            fraction = eval.textRevealFraction,
            wordByWord = eval.wordByWordMode
        )
        if (visibleText.isEmpty()) return

        val scaleFactor = canvasWidth / 1080f
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontManager.resolveTypeface(
                fontId = textProps.fontId,
                fontFilePath = textProps.fontFilePath,
                isBold = textProps.isBold,
                isItalic = textProps.isItalic
            )
            textSize = (eval.fontSizeSp * scaleFactor).coerceAtLeast(12f)
            letterSpacing = eval.letterSpacingEm
        }

        val textPath = Path()
        val textWidth = textPaint.measureText(visibleText)
        textPaint.getTextPath(visibleText, 0, visibleText.length, -textWidth / 2f, textPaint.textSize * 0.35f, textPath)

        val polygons = extractContours(textPath, stepPx = (4f * scaleFactor).coerceAtLeast(2.5f))
        if (polygons.isEmpty()) {
            TypographyRenderer.drawTextLayer(canvas, eval, canvasWidth, canvasHeight, fontManager)
            return
        }

        val depth = (td.extrusionDepth * 140f * scaleFactor).coerceIn(4f, 220f)
        val bevel = (td.bevelSize * 40f * scaleFactor).coerceIn(0f, 16f)

        val modelMatrix = FloatArray(16)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, eval.threeDRotX, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, eval.threeDRotY, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, eval.threeDRotZ + eval.rotationDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, eval.scaleX, eval.scaleY, 1f)

        val lightRad = Math.toRadians(td.lightAzimuthDeg.toDouble())
        val lightDir = normalize(Vec3(cos(lightRad).toFloat(), -0.55f, sin(lightRad).toFloat() + 0.8f))
        val viewDir = Vec3(0f, 0f, 1f)
        val focal = (eval.threeDPerspective * 180f * scaleFactor).coerceAtLeast(400f)

        val sideFaces = mutableListOf<QuadFace>()
        val sideColor = td.sideColor.toInt()
        val frontColor = td.frontColor.toInt()

        for (poly in polygons) {
            if (poly.size < 3) continue
            for (i in poly.indices) {
                val p0 = poly[i]
                val p1 = poly[(i + 1) % poly.size]

                val f0 = transformPoint(modelMatrix, p0.first, p0.second, depth * 0.5f)
                val f1 = transformPoint(modelMatrix, p1.first, p1.second, depth * 0.5f)
                val b1 = transformPoint(modelMatrix, p1.first, p1.second, -depth * 0.5f - bevel)
                val b0 = transformPoint(modelMatrix, p0.first, p0.second, -depth * 0.5f - bevel)

                val edge1 = Vec3(f1.x - f0.x, f1.y - f0.y, f1.z - f0.z)
                val edge2 = Vec3(b0.x - f0.x, b0.y - f0.y, b0.z - f0.z)
                val normal = normalize(cross(edge1, edge2))
                val avgZ = (f0.z + f1.z + b1.z + b0.z) * 0.25f

                sideFaces.add(
                    QuadFace(
                        v0 = f0,
                        v1 = f1,
                        v2 = b1,
                        v3 = b0,
                        normal = normal,
                        avgZ = avgZ,
                        baseColor = sideColor,
                        material = td.sideMaterial
                    )
                )
            }
        }

        // Sort side faces back-to-front (painter's algorithm)
        sideFaces.sortBy { it.avgZ }

        val cx = eval.posX * canvasWidth
        val cy = eval.posY * canvasHeight
        val alphaInt = (eval.opacity * 255f).toInt().coerceIn(0, 255)

        canvas.save()
        canvas.translate(cx, cy)

        // Optional 3D drop shadow
        if (td.castShadow) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((alphaInt * 0.35f).toInt(), 0, 0, 0)
            }
            canvas.save()
            canvas.translate(16f * scaleFactor, 22f * scaleFactor)
            canvas.drawPath(textPath, shadowPaint)
            canvas.restore()
        }

        // Draw extruded side faces
        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = 1.1f
        }
        val quadPath = Path()
        for (face in sideFaces) {
            val p0 = project(face.v0, focal)
            val p1 = project(face.v1, focal)
            val p2 = project(face.v2, focal)
            val p3 = project(face.v3, focal)

            quadPath.reset()
            quadPath.moveTo(p0.first, p0.second)
            quadPath.lineTo(p1.first, p1.second)
            quadPath.lineTo(p2.first, p2.second)
            quadPath.lineTo(p3.first, p3.second)
            quadPath.close()

            facePaint.color = shadeColor(
                baseColor = face.baseColor,
                normal = face.normal,
                lightDir = lightDir,
                viewDir = viewDir,
                ambient = td.ambientLightIntensity,
                directional = td.directionalLightIntensity,
                reflection = td.reflectionStrength,
                material = face.material,
                alpha = alphaInt
            )
            canvas.drawPath(quadPath, facePaint)
        }

        // Draw front lit face using projected contour polygons
        val frontNormal = normalize(transformNormal(modelMatrix, Vec3(0f, 0f, 1f)))
        val frontShaded = shadeColor(
            baseColor = frontColor,
            normal = frontNormal,
            lightDir = lightDir,
            viewDir = viewDir,
            ambient = td.ambientLightIntensity,
            directional = td.directionalLightIntensity,
            reflection = td.reflectionStrength,
            material = td.frontMaterial,
            alpha = alphaInt
        )

        val frontPath = Path()
        frontPath.fillType = Path.FillType.EVEN_ODD
        for (poly in polygons) {
            if (poly.isEmpty()) continue
            val first3D = transformPoint(modelMatrix, poly[0].first, poly[0].second, depth * 0.5f)
            val first2D = project(first3D, focal)
            frontPath.moveTo(first2D.first, first2D.second)
            for (i in 1 until poly.size) {
                val pt3D = transformPoint(modelMatrix, poly[i].first, poly[i].second, depth * 0.5f)
                val pt2D = project(pt3D, focal)
                frontPath.lineTo(pt2D.first, pt2D.second)
            }
            frontPath.close()
        }

        val frontPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = frontShaded
        }
        canvas.drawPath(frontPath, frontPaint)

        if (bevel > 0.5f) {
            val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = bevel.coerceAtMost(4f)
                color = sideColor
                alpha = (alphaInt * 0.7f).toInt()
            }
            canvas.drawPath(frontPath, bevelPaint)
        }

        canvas.restore()
    }

    private fun extractContours(path: Path, stepPx: Float): List<List<Pair<Float, Float>>> {
        val result = mutableListOf<List<Pair<Float, Float>>>()
        val pm = PathMeasure(path, false)
        val pos = FloatArray(2)
        do {
            val len = pm.length
            if (len > 1f) {
                val pts = mutableListOf<Pair<Float, Float>>()
                val steps = (len / stepPx).toInt().coerceIn(8, 120)
                for (i in 0..steps) {
                    val d = (i.toFloat() / steps.toFloat()) * len
                    if (pm.getPosTan(d, pos, null)) {
                        pts.add(pos[0] to pos[1])
                    }
                }
                if (pts.size >= 3) result.add(pts)
            }
        } while (pm.nextContour())
        return result
    }

    private fun transformPoint(m: FloatArray, x: Float, y: Float, z: Float): Vec3 {
        val vec = floatArrayOf(x, y, z, 1f)
        val out = FloatArray(4)
        Matrix.multiplyMV(out, 0, m, 0, vec, 0)
        return Vec3(out[0], out[1], out[2])
    }

    private fun transformNormal(m: FloatArray, n: Vec3): Vec3 {
        val vec = floatArrayOf(n.x, n.y, n.z, 0f)
        val out = FloatArray(4)
        Matrix.multiplyMV(out, 0, m, 0, vec, 0)
        return Vec3(out[0], out[1], out[2])
    }

    private fun project(v: Vec3, focal: Float): Pair<Float, Float> {
        val denom = (focal - v.z).coerceAtLeast(80f)
        val factor = focal / denom
        return (v.x * factor) to (v.y * factor)
    }

    private fun cross(a: Vec3, b: Vec3): Vec3 = Vec3(
        a.y * b.z - a.z * b.y,
        a.z * b.x - a.x * b.z,
        a.x * b.y - a.y * b.x
    )

    private fun normalize(v: Vec3): Vec3 {
        val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z).coerceAtLeast(1e-5f)
        return Vec3(v.x / len, v.y / len, v.z / len)
    }

    private fun dot(a: Vec3, b: Vec3): Float = a.x * b.x + a.y * b.y + a.z * b.z

    private fun shadeColor(
        baseColor: Int,
        normal: Vec3,
        lightDir: Vec3,
        viewDir: Vec3,
        ambient: Float,
        directional: Float,
        reflection: Float,
        material: MaterialType,
        alpha: Int
    ): Int {
        val nDotL = max(0f, kotlin.math.abs(dot(normal, lightDir)))
        val halfVec = normalize(Vec3(lightDir.x + viewDir.x, lightDir.y + viewDir.y, lightDir.z + viewDir.z))
        val nDotH = max(0f, kotlin.math.abs(dot(normal, halfVec)))

        val (shininess, specWeight) = when (material) {
            MaterialType.MATTE -> 4f to 0.08f
            MaterialType.GLOSSY -> 28f to 0.45f
            MaterialType.METALLIC -> 64f to 0.85f
        }
        val spec = nDotH.pow(shininess) * specWeight * (0.5f + reflection)
        val diffuse = ambient + directional * nDotL * 0.75f

        val r = ((Color.red(baseColor) * diffuse) + 255f * spec).toInt().coerceIn(0, 255)
        val g = ((Color.green(baseColor) * diffuse) + 255f * spec).toInt().coerceIn(0, 255)
        val b = ((Color.blue(baseColor) * diffuse) + 255f * spec).toInt().coerceIn(0, 255)
        return Color.argb(alpha, min(255, r), min(255, g), min(255, b))
    }
}
