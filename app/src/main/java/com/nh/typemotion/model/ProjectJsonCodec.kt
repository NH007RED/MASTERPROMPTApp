package com.nh.typemotion.model

import org.json.JSONArray
import org.json.JSONObject

object ProjectJsonCodec {

    fun encode(project: Project): String {
        val root = JSONObject()
        root.put("id", project.id)
        root.put("name", project.name)
        root.put("aspectRatio", project.aspectRatio.name)
        root.put("fps", project.fps)
        root.put("durationUs", project.durationUs)
        root.put("version", project.version)
        root.put("createdAtMs", project.createdAtMs)
        root.put("updatedAtMs", project.updatedAtMs)
        root.put("background", encodeBackground(project.background))

        val layersArr = JSONArray()
        project.layers.forEach { layersArr.put(encodeLayer(it)) }
        root.put("layers", layersArr)

        val beatsArr = JSONArray()
        project.beatMarkers.forEach { b ->
            beatsArr.put(JSONObject().apply {
                put("id", b.id)
                put("timeUs", b.timeUs)
                put("label", b.label)
            })
        }
        root.put("beatMarkers", beatsArr)

        val markersArr = JSONArray()
        project.markersUs.forEach { markersArr.put(it) }
        root.put("markersUs", markersArr)

        return root.toString()
    }

    fun decode(json: String): Project {
        val root = JSONObject(json)
        val layers = mutableListOf<TimelineLayer>()
        val layersArr = root.optJSONArray("layers") ?: JSONArray()
        for (i in 0 until layersArr.length()) {
            layers.add(decodeLayer(layersArr.getJSONObject(i)))
        }

        val beats = mutableListOf<BeatMarker>()
        val beatsArr = root.optJSONArray("beatMarkers") ?: JSONArray()
        for (i in 0 until beatsArr.length()) {
            val b = beatsArr.getJSONObject(i)
            beats.add(
                BeatMarker(
                    id = b.optString("id"),
                    timeUs = b.optLong("timeUs"),
                    label = b.optString("label", "Beat")
                )
            )
        }

        val markers = mutableListOf<Long>()
        val markersArr = root.optJSONArray("markersUs") ?: JSONArray()
        for (i in 0 until markersArr.length()) {
            markers.add(markersArr.getLong(i))
        }

        return Project(
            id = root.getString("id"),
            name = root.optString("name", "Untitled Project"),
            aspectRatio = enumValueOrDefault(root.optString("aspectRatio"), AspectRatio.RATIO_16_9),
            fps = root.optInt("fps", 30),
            durationUs = root.optLong("durationUs", 5_000_000L),
            background = root.optJSONObject("background")?.let { decodeBackground(it) } ?: BackgroundConfig(),
            layers = layers,
            beatMarkers = beats,
            markersUs = markers,
            version = root.optInt("version", 1),
            createdAtMs = root.optLong("createdAtMs", System.currentTimeMillis()),
            updatedAtMs = root.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }

    private fun encodeBackground(bg: BackgroundConfig): JSONObject = JSONObject().apply {
        put("type", bg.type.name)
        put("solidColor", bg.solidColor)
        put("gradientStartColor", bg.gradientStartColor)
        put("gradientEndColor", bg.gradientEndColor)
        put("gradientAngleDeg", bg.gradientAngleDeg.toDouble())
        put("mediaPath", bg.mediaPath ?: JSONObject.NULL)
        put("blurRadius", bg.blurRadius.toDouble())
        put("brightness", bg.brightness.toDouble())
        put("contrast", bg.contrast.toDouble())
        put("saturation", bg.saturation.toDouble())
    }

    private fun decodeBackground(obj: JSONObject): BackgroundConfig = BackgroundConfig(
        type = enumValueOrDefault(obj.optString("type"), BackgroundType.SOLID),
        solidColor = obj.optLong("solidColor", 0xFF0A0A0AL),
        gradientStartColor = obj.optLong("gradientStartColor", 0xFF0A0A0AL),
        gradientEndColor = obj.optLong("gradientEndColor", 0xFF27272AL),
        gradientAngleDeg = obj.optDouble("gradientAngleDeg", 135.0).toFloat(),
        mediaPath = if (obj.isNull("mediaPath")) null else obj.optString("mediaPath"),
        blurRadius = obj.optDouble("blurRadius", 0.0).toFloat(),
        brightness = obj.optDouble("brightness", 0.0).toFloat(),
        contrast = obj.optDouble("contrast", 1.0).toFloat(),
        saturation = obj.optDouble("saturation", 1.0).toFloat()
    )

    private fun encodeLayer(layer: TimelineLayer): JSONObject = JSONObject().apply {
        put("id", layer.id)
        put("name", layer.name)
        put("type", layer.type.name)
        put("startTimeUs", layer.startTimeUs)
        put("endTimeUs", layer.endTimeUs)
        put("zIndex", layer.zIndex)
        put("isVisible", layer.isVisible)
        put("isLocked", layer.isLocked)
        put("isMuted", layer.isMuted)
        put("groupId", layer.groupId ?: JSONObject.NULL)
        put("posX", layer.posX.toDouble())
        put("posY", layer.posY.toDouble())
        put("scaleX", layer.scaleX.toDouble())
        put("scaleY", layer.scaleY.toDouble())
        put("rotationDeg", layer.rotationDeg.toDouble())
        put("opacity", layer.opacity.toDouble())
        put("blendMode", layer.blendMode.name)
        layer.textProps?.let { put("textProps", encodeTextProps(it)) }
        layer.threeDProps?.let { put("threeDProps", encodeThreeDProps(it)) }
        layer.imageProps?.let {
            put("imageProps", JSONObject().apply {
                put("filePath", it.filePath)
                put("cornerRadiusPx", it.cornerRadiusPx.toDouble())
            })
        }
        layer.videoProps?.let {
            put("videoProps", JSONObject().apply {
                put("filePath", it.filePath)
                put("trimStartUs", it.trimStartUs)
                put("trimEndUs", it.trimEndUs)
                put("volume", it.volume.toDouble())
            })
        }
        layer.shapeProps?.let {
            put("shapeProps", JSONObject().apply {
                put("shapeType", it.shapeType.name)
                put("widthFraction", it.widthFraction.toDouble())
                put("heightFraction", it.heightFraction.toDouble())
                put("fillColor", it.fillColor)
                put("strokeColor", it.strokeColor)
                put("strokeWidthPx", it.strokeWidthPx.toDouble())
                put("cornerRadiusPx", it.cornerRadiusPx.toDouble())
            })
        }
        layer.audioProps?.let {
            put("audioProps", JSONObject().apply {
                put("filePath", it.filePath)
                put("title", it.title)
                put("trimStartUs", it.trimStartUs)
                put("trimEndUs", it.trimEndUs)
                put("volume", it.volume.toDouble())
                put("fadeInUs", it.fadeInUs)
                put("fadeOutUs", it.fadeOutUs)
                val peaks = JSONArray()
                it.waveformPeaks.forEach { p -> peaks.put(p.toDouble()) }
                put("waveformPeaks", peaks)
            })
        }
        val anims = JSONArray()
        layer.animations.forEach { a ->
            anims.put(JSONObject().apply {
                put("id", a.id)
                put("preset", a.preset.name)
                put("isInAnimation", a.isInAnimation)
                put("startTimeUs", a.startTimeUs)
                put("durationUs", a.durationUs)
                put("delayUs", a.delayUs)
                put("easing", a.easing.name)
                put("speed", a.speed.toDouble())
                put("reverse", a.reverse)
                put("loopCount", a.loopCount)
            })
        }
        put("animations", anims)

        val kfs = JSONArray()
        layer.keyframes.forEach { k ->
            kfs.put(JSONObject().apply {
                put("id", k.id)
                put("timeUs", k.timeUs)
                put("property", k.property.name)
                put("value", k.value.toDouble())
                put("interpolation", k.interpolation.name)
                put("bezierX1", k.bezierX1.toDouble())
                put("bezierY1", k.bezierY1.toDouble())
                put("bezierX2", k.bezierX2.toDouble())
                put("bezierY2", k.bezierY2.toDouble())
            })
        }
        put("keyframes", kfs)
        put("effects", encodeEffects(layer.effects))
    }

    private fun decodeLayer(obj: JSONObject): TimelineLayer {
        val anims = mutableListOf<AnimationConfig>()
        val animArr = obj.optJSONArray("animations") ?: JSONArray()
        for (i in 0 until animArr.length()) {
            val a = animArr.getJSONObject(i)
            anims.add(
                AnimationConfig(
                    id = a.optString("id"),
                    preset = enumValueOrDefault(a.optString("preset"), AnimationPresetType.FADE_IN),
                    isInAnimation = a.optBoolean("isInAnimation", true),
                    startTimeUs = a.optLong("startTimeUs", 0L),
                    durationUs = a.optLong("durationUs", 1_000_000L),
                    delayUs = a.optLong("delayUs", 0L),
                    easing = enumValueOrDefault(a.optString("easing"), EasingType.EASE_OUT),
                    speed = a.optDouble("speed", 1.0).toFloat(),
                    reverse = a.optBoolean("reverse", false),
                    loopCount = a.optInt("loopCount", 1)
                )
            )
        }

        val kfs = mutableListOf<Keyframe>()
        val kfArr = obj.optJSONArray("keyframes") ?: JSONArray()
        for (i in 0 until kfArr.length()) {
            val k = kfArr.getJSONObject(i)
            kfs.add(
                Keyframe(
                    id = k.optString("id"),
                    timeUs = k.optLong("timeUs", 0L),
                    property = enumValueOrDefault(k.optString("property"), KeyframeProperty.OPACITY),
                    value = k.optDouble("value", 1.0).toFloat(),
                    interpolation = enumValueOrDefault(k.optString("interpolation"), InterpolationType.EASE_IN_OUT),
                    bezierX1 = k.optDouble("bezierX1", 0.42).toFloat(),
                    bezierY1 = k.optDouble("bezierY1", 0.0).toFloat(),
                    bezierX2 = k.optDouble("bezierX2", 0.58).toFloat(),
                    bezierY2 = k.optDouble("bezierY2", 1.0).toFloat()
                )
            )
        }

        val audioObj = obj.optJSONObject("audioProps")
        val audioProps = audioObj?.let {
            val peaks = mutableListOf<Float>()
            val arr = it.optJSONArray("waveformPeaks") ?: JSONArray()
            for (i in 0 until arr.length()) peaks.add(arr.optDouble(i, 0.0).toFloat())
            AudioLayerProps(
                filePath = it.optString("filePath"),
                title = it.optString("title", "Audio Track"),
                trimStartUs = it.optLong("trimStartUs", 0L),
                trimEndUs = it.optLong("trimEndUs", 5_000_000L),
                volume = it.optDouble("volume", 1.0).toFloat(),
                fadeInUs = it.optLong("fadeInUs", 0L),
                fadeOutUs = it.optLong("fadeOutUs", 0L),
                waveformPeaks = peaks
            )
        }

        return TimelineLayer(
            id = obj.getString("id"),
            name = obj.optString("name", "Layer"),
            type = enumValueOrDefault(obj.optString("type"), LayerType.TEXT),
            startTimeUs = obj.optLong("startTimeUs", 0L),
            endTimeUs = obj.optLong("endTimeUs", 5_000_000L),
            zIndex = obj.optInt("zIndex", 0),
            isVisible = obj.optBoolean("isVisible", true),
            isLocked = obj.optBoolean("isLocked", false),
            isMuted = obj.optBoolean("isMuted", false),
            groupId = if (obj.isNull("groupId")) null else obj.optString("groupId"),
            posX = obj.optDouble("posX", 0.5).toFloat(),
            posY = obj.optDouble("posY", 0.5).toFloat(),
            scaleX = obj.optDouble("scaleX", 1.0).toFloat(),
            scaleY = obj.optDouble("scaleY", 1.0).toFloat(),
            rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat(),
            opacity = obj.optDouble("opacity", 1.0).toFloat(),
            blendMode = enumValueOrDefault(obj.optString("blendMode"), BlendModeType.NORMAL),
            textProps = obj.optJSONObject("textProps")?.let { decodeTextProps(it) },
            threeDProps = obj.optJSONObject("threeDProps")?.let { decodeThreeDProps(it) },
            imageProps = obj.optJSONObject("imageProps")?.let {
                ImageLayerProps(
                    filePath = it.optString("filePath"),
                    cornerRadiusPx = it.optDouble("cornerRadiusPx", 0.0).toFloat()
                )
            },
            videoProps = obj.optJSONObject("videoProps")?.let {
                VideoLayerProps(
                    filePath = it.optString("filePath"),
                    trimStartUs = it.optLong("trimStartUs", 0L),
                    trimEndUs = it.optLong("trimEndUs", 5_000_000L),
                    volume = it.optDouble("volume", 1.0).toFloat()
                )
            },
            shapeProps = obj.optJSONObject("shapeProps")?.let {
                ShapeLayerProps(
                    shapeType = enumValueOrDefault(it.optString("shapeType"), ShapeType.RECTANGLE),
                    widthFraction = it.optDouble("widthFraction", 0.5).toFloat(),
                    heightFraction = it.optDouble("heightFraction", 0.15).toFloat(),
                    fillColor = it.optLong("fillColor", 0xFFFFFFFFL),
                    strokeColor = it.optLong("strokeColor", 0xFF000000L),
                    strokeWidthPx = it.optDouble("strokeWidthPx", 0.0).toFloat(),
                    cornerRadiusPx = it.optDouble("cornerRadiusPx", 16.0).toFloat()
                )
            },
            audioProps = audioProps,
            animations = anims,
            keyframes = kfs,
            effects = obj.optJSONObject("effects")?.let { decodeEffects(it) } ?: EffectConfig()
        )
    }

    private fun encodeTextProps(t: TextLayerProps): JSONObject = JSONObject().apply {
        put("text", t.text)
        put("fontId", t.fontId)
        put("fontFamilyName", t.fontFamilyName)
        put("fontFilePath", t.fontFilePath ?: JSONObject.NULL)
        put("fontSizeSp", t.fontSizeSp.toDouble())
        put("fontWeight", t.fontWeight)
        put("isBold", t.isBold)
        put("isItalic", t.isItalic)
        put("isUnderline", t.isUnderline)
        put("letterSpacingEm", t.letterSpacingEm.toDouble())
        put("wordSpacingPx", t.wordSpacingPx.toDouble())
        put("lineSpacingMultiplier", t.lineSpacingMultiplier.toDouble())
        put("alignment", t.alignment.name)
        put("fillColor", t.fillColor)
        put("useGradientFill", t.useGradientFill)
        put("gradientStartColor", t.gradientStartColor)
        put("gradientEndColor", t.gradientEndColor)
        put("strokeColor", t.strokeColor)
        put("strokeWidthPx", t.strokeWidthPx.toDouble())
        put("shadowColor", t.shadowColor)
        put("shadowRadius", t.shadowRadius.toDouble())
        put("shadowOffsetX", t.shadowOffsetX.toDouble())
        put("shadowOffsetY", t.shadowOffsetY.toDouble())
        put("glowColor", t.glowColor)
        put("glowRadius", t.glowRadius.toDouble())
    }

    private fun decodeTextProps(obj: JSONObject): TextLayerProps = TextLayerProps(
        text = obj.optString("text", "TYPEMOTION"),
        fontId = obj.optString("fontId", "sans_bold"),
        fontFamilyName = obj.optString("fontFamilyName", "Sans Serif"),
        fontFilePath = if (obj.isNull("fontFilePath")) null else obj.optString("fontFilePath"),
        fontSizeSp = obj.optDouble("fontSizeSp", 64.0).toFloat(),
        fontWeight = obj.optInt("fontWeight", 700),
        isBold = obj.optBoolean("isBold", true),
        isItalic = obj.optBoolean("isItalic", false),
        isUnderline = obj.optBoolean("isUnderline", false),
        letterSpacingEm = obj.optDouble("letterSpacingEm", 0.02).toFloat(),
        wordSpacingPx = obj.optDouble("wordSpacingPx", 0.0).toFloat(),
        lineSpacingMultiplier = obj.optDouble("lineSpacingMultiplier", 1.15).toFloat(),
        alignment = enumValueOrDefault(obj.optString("alignment"), TextAlignMode.CENTER),
        fillColor = obj.optLong("fillColor", 0xFFFFFFFFL),
        useGradientFill = obj.optBoolean("useGradientFill", false),
        gradientStartColor = obj.optLong("gradientStartColor", 0xFFFFFFFFL),
        gradientEndColor = obj.optLong("gradientEndColor", 0xFFA1A1AAL),
        strokeColor = obj.optLong("strokeColor", 0xFF000000L),
        strokeWidthPx = obj.optDouble("strokeWidthPx", 0.0).toFloat(),
        shadowColor = obj.optLong("shadowColor", 0x88000000L),
        shadowRadius = obj.optDouble("shadowRadius", 0.0).toFloat(),
        shadowOffsetX = obj.optDouble("shadowOffsetX", 4.0).toFloat(),
        shadowOffsetY = obj.optDouble("shadowOffsetY", 4.0).toFloat(),
        glowColor = obj.optLong("glowColor", 0xFFFFFFFFL),
        glowRadius = obj.optDouble("glowRadius", 0.0).toFloat()
    )

    private fun encodeThreeDProps(t: ThreeDTextProps): JSONObject = JSONObject().apply {
        put("enabled", t.enabled)
        put("extrusionDepth", t.extrusionDepth.toDouble())
        put("bevelSize", t.bevelSize.toDouble())
        put("frontMaterial", t.frontMaterial.name)
        put("sideMaterial", t.sideMaterial.name)
        put("frontColor", t.frontColor)
        put("sideColor", t.sideColor)
        put("rotationXDeg", t.rotationXDeg.toDouble())
        put("rotationYDeg", t.rotationYDeg.toDouble())
        put("rotationZDeg", t.rotationZDeg.toDouble())
        put("perspective", t.perspective.toDouble())
        put("directionalLightIntensity", t.directionalLightIntensity.toDouble())
        put("ambientLightIntensity", t.ambientLightIntensity.toDouble())
        put("lightAzimuthDeg", t.lightAzimuthDeg.toDouble())
        put("reflectionStrength", t.reflectionStrength.toDouble())
        put("castShadow", t.castShadow)
    }

    private fun decodeThreeDProps(obj: JSONObject): ThreeDTextProps = ThreeDTextProps(
        enabled = obj.optBoolean("enabled", false),
        extrusionDepth = obj.optDouble("extrusionDepth", 0.25).toFloat(),
        bevelSize = obj.optDouble("bevelSize", 0.04).toFloat(),
        frontMaterial = enumValueOrDefault(obj.optString("frontMaterial"), MaterialType.GLOSSY),
        sideMaterial = enumValueOrDefault(obj.optString("sideMaterial"), MaterialType.METALLIC),
        frontColor = obj.optLong("frontColor", 0xFFFFFFFFL),
        sideColor = obj.optLong("sideColor", 0xFF71717AL),
        rotationXDeg = obj.optDouble("rotationXDeg", 12.0).toFloat(),
        rotationYDeg = obj.optDouble("rotationYDeg", -18.0).toFloat(),
        rotationZDeg = obj.optDouble("rotationZDeg", 0.0).toFloat(),
        perspective = obj.optDouble("perspective", 8.0).toFloat(),
        directionalLightIntensity = obj.optDouble("directionalLightIntensity", 0.85).toFloat(),
        ambientLightIntensity = obj.optDouble("ambientLightIntensity", 0.35).toFloat(),
        lightAzimuthDeg = obj.optDouble("lightAzimuthDeg", 45.0).toFloat(),
        reflectionStrength = obj.optDouble("reflectionStrength", 0.4).toFloat(),
        castShadow = obj.optBoolean("castShadow", true)
    )

    private fun encodeEffects(e: EffectConfig): JSONObject = JSONObject().apply {
        put("blurRadius", e.blurRadius.toDouble())
        put("glowStrength", e.glowStrength.toDouble())
        put("glitchIntensity", e.glitchIntensity.toDouble())
        put("noiseAmount", e.noiseAmount.toDouble())
        put("lightStreaks", e.lightStreaks.toDouble())
        put("vignetteStrength", e.vignetteStrength.toDouble())
        put("motionBlurStrength", e.motionBlurStrength.toDouble())
        put("particleType", e.particleType.name)
        put("particleDensity", e.particleDensity.toDouble())
        put("brightness", e.brightness.toDouble())
        put("contrast", e.contrast.toDouble())
        put("saturation", e.saturation.toDouble())
    }

    private fun decodeEffects(obj: JSONObject): EffectConfig = EffectConfig(
        blurRadius = obj.optDouble("blurRadius", 0.0).toFloat(),
        glowStrength = obj.optDouble("glowStrength", 0.0).toFloat(),
        glitchIntensity = obj.optDouble("glitchIntensity", 0.0).toFloat(),
        noiseAmount = obj.optDouble("noiseAmount", 0.0).toFloat(),
        lightStreaks = obj.optDouble("lightStreaks", 0.0).toFloat(),
        vignetteStrength = obj.optDouble("vignetteStrength", 0.0).toFloat(),
        motionBlurStrength = obj.optDouble("motionBlurStrength", 0.0).toFloat(),
        particleType = enumValueOrDefault(obj.optString("particleType"), ParticleType.NONE),
        particleDensity = obj.optDouble("particleDensity", 0.5).toFloat(),
        brightness = obj.optDouble("brightness", 0.0).toFloat(),
        contrast = obj.optDouble("contrast", 1.0).toFloat(),
        saturation = obj.optDouble("saturation", 1.0).toFloat()
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, default: T): T {
        return try {
            if (name.isBlank()) default else enumValueOf<T>(name)
        } catch (_: IllegalArgumentException) {
            default
        }
    }
}
