/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.shader

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** The uniforms of the energy shader. */
object ShaderUniforms {
    private const val TAG = "ShaderUniforms"

    val time = FloatUniform("inTime")
    val resolution = FloatArrayUniform("inResolution")

    val centerX = DpUniform("inCenterX")
    val centerY = DpUniform("inCenterY")
    val height = DpUniform("inHeight")
    val width = DpUniform("inWidth")
    val cornerRadii = DpArrayUniform("inCornerRadii")
    val margins = DpArrayUniform("inMargins")
    val spread = DpUniform("inSpread")

    val panelAlpha = FloatUniform("inPanelAlpha")
    val panelTopBlurRadius = DpUniform("inPanelTopBlurRadius")
    val panelBottomBlurRadius = DpUniform("inPanelBottomBlurRadius")
    val panelColor = ColorUniform("inPanelColor")
    val panelHdrBoost = FloatUniform("inPanelHdrBoost")

    val radialGradientDirection = IntUniform("inRadialGradientDirection")
    val radialGradientRatio = FloatUniform("inRadialGradientRatio")
    val radialGradientRadius = DpUniform("inRadialGradientRadius")
    val radialGradientInnerColor = ColorUniform("inRadialGradientInnerColor")
    val radialGradientOuterColor = ColorUniform("inRadialGradientOuterColor")

    val rimLightAlpha = FloatUniform("inRimLightAlpha")
    val rimLightStartBlurRadius = DpUniform("inRimLightStartBlurRadius")
    val rimLightEndBlurRadius = DpUniform("inRimLightEndBlurRadius") // ???
    val rimLightDistortionAmp = DpUniform("inRimLightDistortionAmplitude")
    val rimLightDistortionFrequency = FloatUniform("inRimLightDistortionFrequency") // ???
    val rimLightDistortionSpeed = FloatUniform("inRimLightDistortionSpeed")
    val rimLightWidth = DpUniform("inRimLightWidth")
    val rimLightHdrBoost = FloatUniform("inRimLightHdrBoost") // ???

    val spotLightAlpha = FloatUniform("inSpotLightAlpha")
    val spotLightTopBlurRadius = DpUniform("inSpotLightTopBlurRadius")
    val spotLightBottomBlurRadius = DpUniform("inSpotLightBottomBlurRadius")
    val spotLightHdrBoost = FloatUniform("inSpotLightHdrBoost")

    val borderLight = BorderLightUniforms("") // ???
    val borderLightAlpha = borderLight.alpha
    val borderLightDistortionAmp = borderLight.distortionAmplitude
    val borderLightDistortionSpeed = borderLight.distortionSpeed

    val borderLight2 = BorderLightUniforms("2") // ???
    val borderLight2Alpha = borderLight2.alpha
    val borderLight2DistortionAmp = borderLight2.distortionAmplitude
    val borderLight2DistortionSpeed = borderLight2.distortionSpeed

    val rippleLightAlpha = FloatUniform("inRippleLightAlpha")
    val rippleLightExpansionSpeed = FloatUniform("inRippleLightExpansionSpeed")
    val rippleLightFrequency = FloatUniform("inRippleLightFrequency") // ???
    val rippleOscillationDistance = DpUniform("inRippleOscillationDistance") // ???
    val rippleOscillationSpeed = FloatUniform("inRippleOscillationSpeed") // ???
    val rippleColor = ColorUniform("inRippleColor") // ???
    val rippleBlurRadius = DpUniform("inRippleBlurRadius") // ???
    val rippleLightHdrBoost = FloatUniform("inRippleLightHdrBoost") // ???

    val googleColorsAlpha = FloatUniform("inGoogleColorsAlpha")
    val googleColorsHdrBoost = FloatUniform("inGoogleColorsHdrBoost")
    // ??? Names of the Google colors uniforms below.
    val googleColorsGradientEdgeFadeDistance = DpUniform("inGoogleColorsGradientEdgeFadeDistance")
    val googleColorsScale = FloatUniform("inGoogleColorsScale")
    val googleColorsOffsetX = DpUniform("inGoogleColorsOffsetX")
    val googleColorsInnerDistanceLeft = DpUniform("inGoogleColorsInnerDistanceLeft")
    val googleColorsInnerDistanceRight = DpUniform("inGoogleColorsInnerDistanceRight")
    val googleColorsOuterDistance = DpUniform("inGoogleColorsOuterDistance")
    val googleColorsBlurRadiusTop = DpUniform("inGoogleColorsBlurRadiusTop")
    val googleColorsBlurRadiusBottom = DpUniform("inGoogleColorsBlurRadiusBottom")
    val googleColorDisplacementAmount = FloatUniform("inGoogleColorDisplacementAmount")
    val googleColorWarpFrequency = FloatUniform("inGoogleColorWarpFrequency")
    val googleColorWarpAmplitude = FloatUniform("inGoogleColorWarpAmplitude")
    val googleColorWarpSpeed = FloatUniform("inGoogleColorWarpSpeed")
    val googleColorWaveFrequency = FloatUniform("inGoogleColorWaveFrequency")
    val googleColorWaveAmplitude = FloatUniform("inGoogleColorWaveAmplitude")
    val googleColorWaveSpeed = FloatUniform("inGoogleColorWaveSpeed")

    val dotsMotionNoiseScale = FloatArrayUniform("inDotsMotionNoiseScale")
    val dotsMotionNoiseSpeed = FloatArrayUniform("inDotsMotionNoiseSpeed")
    val dotsSizeNoiseScale = FloatArrayUniform("inDotsSizeNoiseScale")
    val dotsThresholdMin = FloatUniform("inDotsThresholdMin")
    val dotsThresholdMax = FloatUniform("inDotsThresholdMax")
    val dotsMaxRadius = DpUniform("inDotsMaxRadius")
    val dotsMinRadius = DpUniform("inDotsMinRadius")
    val dotsBlurRadius = DpUniform("inDotsBlurRadius")
    val dotsGridSize = DpUniform("inDotsGridSize")
    val dotsMoveStrength = FloatUniform("inDotsMoveStrength")
    val dotsNoiseRotationSpeed = FloatUniform("inDotsNoiseRotationSpeed")
    val dotsMaskInnerStrokeWidth = DpUniform("inDotsMaskInnerStrokeWidth")
    val dotsMaskOuterStrokeWidth = DpUniform("inDotsMaskOuterStrokeWidth")
    val dotsWaveFrequency = FloatUniform("inDotsWaveFrequency")
    val dotsWaveAmplitude = DpUniform("inDotsWaveAmplitude")
    val dotsWaveSpeed = FloatUniform("inDotsWaveSpeed")
    val dotsAlpha = FloatUniform("inDotsAlpha")
    val dotsColor = ColorUniform("inDotsColor")
    val dotsYFractGradientWeight = FloatUniform("inDotsYGradientWeight")
    val dotsHdrBoost = FloatUniform("inDotsHdrBoost")
    val dotsNoiseSpatialScale = DpUniform("inDotsNoiseSpatialScale")
    val dotsNoiseManhattanLimit = FloatUniform("inDotsNoiseManhattanLimit")
    val cachedNoiseTexture = ShaderUniform("inCachedNoiseTexture") // ???

    // ??? Names of the loader uniforms below, except loaderBackgroundBlurAmount.
    val loaderPulse = FloatUniform("inLoaderPulse")
    val loaderRotation = FloatUniform("inLoaderRotation")
    val loaderRotationEnergy = FloatUniform("inLoaderRotationEnergy")
    val loaderYFloatCubicBezier = FloatUniform("inLoaderYFloatCubicBezier")
    val loaderYFloatAmount = DpUniform("inLoaderYFloatAmount")
    val loaderBackgroundBlurAmount = DpUniform("inLoaderBackgroundBlurAmount")
    val loaderBackgroundBlurAlpha = FloatUniform("inLoaderBackgroundBlurAlpha")
    val loaderExitAnimation = FloatUniform("inLoaderExitAnimation")
    val loaderFinalHeight = DpUniform("inLoaderFinalHeight")
    val loaderFinalWidth = DpUniform("inLoaderFinalWidth")

    val scrimAlpha = FloatUniform("inScrimAlpha")
    val scrimColor = ColorUniform("inScrimColor")
    val outlineAlpha = FloatUniform("inOutlineAlpha")
    val outlineColor = ColorUniform("inOutlineColor")
    val outlineStrokeWidth = DpUniform("inOutlineStrokeWidth")

    // ??? Names of the uniform groups below.
    val layoutUniforms = listOf(centerX, centerY, height, width, cornerRadii, margins, spread)
    val panelUniforms =
        listOf(panelTopBlurRadius, panelBottomBlurRadius, panelColor, panelAlpha, panelHdrBoost)
    val radialGradientUniforms =
        listOf(
            radialGradientRadius,
            radialGradientDirection,
            radialGradientRatio,
            radialGradientInnerColor,
            radialGradientOuterColor,
        )
    val rimLightUniforms =
        listOf(
            rimLightStartBlurRadius,
            rimLightEndBlurRadius,
            rimLightDistortionSpeed,
            rimLightDistortionFrequency,
            rimLightDistortionAmp,
            rimLightAlpha,
            rimLightWidth,
            rimLightHdrBoost,
        )
    val spotLightUniforms =
        listOf(spotLightTopBlurRadius, spotLightBottomBlurRadius, spotLightAlpha, spotLightHdrBoost)
    val rippleLightUniforms =
        listOf(
            rippleLightAlpha,
            rippleLightExpansionSpeed,
            rippleLightFrequency,
            rippleOscillationDistance,
            rippleOscillationSpeed,
            rippleColor,
            rippleBlurRadius,
            rippleLightHdrBoost,
        )
    val googleColorsUniforms =
        listOf(
            googleColorsAlpha,
            googleColorsHdrBoost,
            googleColorsGradientEdgeFadeDistance,
            googleColorsScale,
            googleColorsOffsetX,
            googleColorsInnerDistanceLeft,
            googleColorsInnerDistanceRight,
            googleColorsOuterDistance,
            googleColorsBlurRadiusTop,
            googleColorsBlurRadiusBottom,
            googleColorDisplacementAmount,
            googleColorWarpFrequency,
            googleColorWarpAmplitude,
            googleColorWarpSpeed,
            googleColorWaveFrequency,
            googleColorWaveAmplitude,
            googleColorWaveSpeed,
        )
    val dotsUniforms =
        listOf(
            dotsAlpha,
            dotsColor,
            dotsYFractGradientWeight,
            dotsGridSize,
            dotsMaxRadius,
            dotsMinRadius,
            dotsBlurRadius,
            dotsMoveStrength,
            dotsNoiseRotationSpeed,
            dotsSizeNoiseScale,
            dotsMotionNoiseScale,
            dotsMotionNoiseSpeed,
            dotsThresholdMin,
            dotsThresholdMax,
            dotsWaveFrequency,
            dotsWaveAmplitude,
            dotsWaveSpeed,
            dotsMaskInnerStrokeWidth,
            dotsMaskOuterStrokeWidth,
            dotsNoiseRotationSpeed,
            dotsNoiseSpatialScale,
            dotsNoiseManhattanLimit,
            dotsHdrBoost,
            cachedNoiseTexture,
        )
    val loaderUniforms =
        listOf(
            loaderPulse,
            loaderRotation,
            loaderRotationEnergy,
            loaderYFloatCubicBezier,
            loaderYFloatAmount,
            loaderBackgroundBlurAmount,
            loaderBackgroundBlurAlpha,
            loaderExitAnimation,
            loaderFinalWidth,
            loaderFinalHeight,
        )
    val blurRadiusUniforms =
        listOf(
            panelTopBlurRadius,
            panelBottomBlurRadius,
            radialGradientRadius,
            spotLightTopBlurRadius,
            spotLightBottomBlurRadius,
            borderLight.topBlurRadius,
            borderLight.bottomBlurRadius,
            borderLight.strokeWidth,
            dotsMaskInnerStrokeWidth,
            dotsMaskOuterStrokeWidth,
            loaderBackgroundBlurAmount,
            loaderYFloatAmount,
        )

    /** Scales dp uniform values to pixels; other values are returned as they are. */
    fun resolveUniformValue(uniform: Uniform, value: Any, density: Float): Any {
        when (uniform) {
            is DpUniform -> {
                if (value is Float) return value * density
                Log.e(
                    TAG,
                    "Mismatched value type for DpUniform ${uniform.name}: ${value.javaClass}",
                )
            }
            is DpArrayUniform -> {
                if (value is FloatArray) return value.map { it * density }.toFloatArray()
                Log.e(
                    TAG,
                    "Mismatched value type for DpArrayUniform ${uniform.name}: ${value.javaClass}",
                )
            }
            else -> {}
        }
        return value
    }
}

/** The uniforms of one border light layer; [id] suffixes each uniform name. */
// ??? Class and property names: R8 inlined the class into ShaderUniforms and mapUniforms().
class BorderLightUniforms(id: String) {
    val alpha = FloatUniform("inBorderLightAlpha$id")
    val topBlurRadius = DpUniform("inBorderLightTopBlurRadius$id")
    val bottomBlurRadius = DpUniform("inBorderLightBottomBlurRadius$id")
    val topIntensity = FloatUniform("inBorderLightTopIntensity$id")
    val bottomIntensity = FloatUniform("inBorderLightBottomIntensity$id")
    val strokeWidth = DpUniform("inBorderLightStrokeWidth$id")
    val color = ColorUniform("inBorderLightColor$id")
    val distortionAmplitude = DpUniform("inBorderLightDistortionAmplitude$id")
    val distortionFrequency = FloatUniform("inBorderLightDistortionFrequency$id")
    val distortionSpeed = FloatUniform("inBorderLightDistortionSpeed$id")
    val hdrBoost = FloatUniform("inBorderLightHdrBoost$id")

    val all =
        listOf(
            topBlurRadius,
            bottomBlurRadius,
            topIntensity,
            bottomIntensity,
            strokeWidth,
            color,
            distortionSpeed,
            distortionAmplitude,
            distortionFrequency,
            alpha,
            hdrBoost,
        )
}

/** Sets uniform values on a [RuntimeShader] by uniform type. */
object UniformShaderSetter {
    private const val TAG = "UniformShaderSetter"

    fun setUniformByType(shader: RuntimeShader, uniform: Uniform, value: Any?) {
        try {
            val name = uniform.name
            when (uniform) {
                is FloatUniform -> shader.setFloatUniform(name, value as Float)
                is IntUniform -> shader.setIntUniform(name, value as Int)
                is ColorUniform -> {
                    val color =
                        when (value) {
                            is Color -> value.toArgb()
                            is Int -> value
                            else ->
                                throw IllegalArgumentException(
                                    "Value set to ColorUniform $uniform has the unsupported type. "
                                )
                        }
                    shader.setColorUniform(name, color)
                }
                is FloatArrayUniform -> shader.setFloatUniform(name, value as FloatArray)
                is ShaderUniform ->
                    if (value is BitmapShader) {
                        shader.setInputBuffer(name, value)
                    } else {
                        shader.setInputShader(name, value as Shader)
                    }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set uniform ${uniform.name}: $e", e)
        }
    }
}
