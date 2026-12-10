/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

import androidx.annotation.ColorInt
import com.google.android.energyeffects.shader.BorderLightUniforms
import com.google.android.energyeffects.shader.ShaderUniforms
import com.google.android.energyeffects.shader.Uniform
import com.google.android.energyeffects.utils.CornerRadii
import com.google.android.energyeffects.utils.Margins
import kotlin.math.max

/** The layers of an energy effect and their parameters; a null layer isn't compiled in. */
data class EnergyShaderConfig(
    val layout: LayoutConfig = LayoutConfig(),
    val panel: PanelConfig? = PanelConfig(),
    val radialGradient: RadialGradientConfig? = RadialGradientConfig(),
    val rimLight: RimLightConfig? = null,
    val spotLight: SpotLightConfig? = null,
    val borderLight: BorderLightConfig? = null,
    val borderLight2: BorderLightConfig? = null,
    val rippleLight: RippleLightConfig? = null,
    val googleColors: GoogleColorsConfig? = null,
    val dots: DotsConfig? = null,
    val loader: LoaderConfig? = null,
    val interactionStateConfig: InteractionStateConfig? = null,
) {
    internal fun toUniformMap(): Map<Uniform, Any> {
        val uniforms = LinkedHashMap<Uniform, Any>()
        val margins = layout.margins.values
        layout.width?.let { width ->
            uniforms[ShaderUniforms.centerX] =
                anchoredCenter(
                    layout.anchorPercentX,
                    width + margins[0] + margins[2],
                    width,
                    margins[0],
                    margins[2],
                )
            uniforms[ShaderUniforms.width] =
                max(width, if (layout.limitRadiiByBounds) 0f else layout.minWidth)
        }
        layout.height?.let { height ->
            uniforms[ShaderUniforms.centerY] =
                anchoredCenter(
                    layout.anchorPercentY,
                    height + margins[1] + margins[3],
                    height,
                    margins[1],
                    margins[3],
                )
            uniforms[ShaderUniforms.height] =
                max(height, if (layout.limitRadiiByBounds) 0f else layout.minHeight)
        }
        uniforms[ShaderUniforms.cornerRadii] = layout.cornerRadii.values
        uniforms[ShaderUniforms.margins] = margins
        uniforms[ShaderUniforms.spread] = layout.spread
        panel?.let {
            uniforms[ShaderUniforms.panelTopBlurRadius] = it.topBlurRadius
            uniforms[ShaderUniforms.panelBottomBlurRadius] = it.bottomBlurRadius
            uniforms[ShaderUniforms.panelColor] = it.color
            uniforms[ShaderUniforms.panelAlpha] = it.alpha
            uniforms[ShaderUniforms.panelHdrBoost] = it.hdrBoost
        }
        radialGradient?.let {
            uniforms[ShaderUniforms.radialGradientRadius] = it.radius
            uniforms[ShaderUniforms.radialGradientDirection] = it.direction
            uniforms[ShaderUniforms.radialGradientRatio] = it.ratio
            uniforms[ShaderUniforms.radialGradientInnerColor] = it.innerColor
            uniforms[ShaderUniforms.radialGradientOuterColor] = it.outerColor
        }
        spotLight?.let {
            uniforms[ShaderUniforms.spotLightTopBlurRadius] = it.topRadius
            uniforms[ShaderUniforms.spotLightBottomBlurRadius] = it.bottomRadius
            uniforms[ShaderUniforms.spotLightAlpha] = it.alpha
            uniforms[ShaderUniforms.spotLightHdrBoost] = it.hdrBoost
        }
        borderLight?.mapUniforms(uniforms)
        borderLight2?.mapUniforms(uniforms)
        dots?.let {
            uniforms[ShaderUniforms.dotsAlpha] = it.alpha
            uniforms[ShaderUniforms.dotsColor] = it.color
            uniforms[ShaderUniforms.dotsYFractGradientWeight] = it.yFractGradientWeight
            uniforms[ShaderUniforms.dotsHdrBoost] = it.hdrBoost
            uniforms[ShaderUniforms.dotsWaveFrequency] = it.waveFrequency
            uniforms[ShaderUniforms.dotsWaveAmplitude] = it.waveAmplitude
            uniforms[ShaderUniforms.dotsWaveSpeed] = it.waveSpeed
            uniforms[ShaderUniforms.dotsMaskInnerStrokeWidth] = it.maskInnerStrokeWidth
            uniforms[ShaderUniforms.dotsMaskOuterStrokeWidth] = it.maskOuterStrokeWidth
            uniforms[ShaderUniforms.dotsGridSize] = it.gridSize
            uniforms[ShaderUniforms.dotsMaxRadius] = it.maxRadius
            uniforms[ShaderUniforms.dotsMinRadius] = it.minRadius
            val internal = it.internalDotsConfig
            uniforms[ShaderUniforms.dotsBlurRadius] = internal.blurRadius
            uniforms[ShaderUniforms.dotsMoveStrength] = internal.moveStrength
            uniforms[ShaderUniforms.dotsSizeNoiseScale] =
                floatArrayOf(internal.sizeNoiseScaleX, internal.sizeNoiseScaleY)
            uniforms[ShaderUniforms.dotsMotionNoiseScale] =
                floatArrayOf(internal.motionNoiseScaleX, internal.motionNoiseScaleY)
            uniforms[ShaderUniforms.dotsMotionNoiseSpeed] =
                floatArrayOf(
                    internal.motionNoiseSpeedX,
                    internal.motionNoiseSpeedY,
                    internal.motionNoiseSpeedZ,
                )
            uniforms[ShaderUniforms.dotsThresholdMin] = internal.thresholdMin
            uniforms[ShaderUniforms.dotsThresholdMax] = internal.thresholdMax
            uniforms[ShaderUniforms.dotsNoiseRotationSpeed] = internal.noiseRotationSpeed
            uniforms[ShaderUniforms.dotsNoiseSpatialScale] = internal.noiseSpatialScale
            uniforms[ShaderUniforms.dotsNoiseManhattanLimit] = internal.noiseManhattanLimit
        }
        return uniforms
    }
}

/** Size, position and outline of the effect, in dp. */
data class LayoutConfig(
    val centerX: Float? = null,
    val centerY: Float? = null,
    val height: Float?,
    val width: Float?,
    val cornerRadii: CornerRadii,
    val anchorPercentX: Float,
    val anchorPercentY: Float,
    val margins: Margins,
    val padding: Float = 0f,
    val updateHeightForBounds: Boolean,
    val updateWidthForBounds: Boolean,
    val limitRadiiByBounds: Boolean,
    val spread: Float,
    val shape: ShaderShape,
) {
    val minHeight: Float = minHeight(cornerRadii)
    val minWidth: Float = minWidth(cornerRadii)

    constructor(
        height: Float? = null,
        width: Float? = null,
        cornerRadii: CornerRadii = CornerRadii(floatArrayOf(32f, 32f, 32f, 32f)),
        anchorPercentX: Float = 0.5f,
        anchorPercentY: Float = 0.5f,
        margins: Margins = Margins(floatArrayOf(0f, 0f, 0f, 0f)),
        updateHeightForBounds: Boolean = true,
        updateWidthForBounds: Boolean = true,
        limitRadiiByBounds: Boolean = true,
        spread: Float = (margins.vertical + margins.horizontal) / 4f,
        shape: ShaderShape = ShaderShape.RoundedBox,
    ) : this(
        centerX = null,
        centerY = null,
        height = height,
        width = width,
        cornerRadii = cornerRadii,
        anchorPercentX = anchorPercentX,
        anchorPercentY = anchorPercentY,
        margins = margins,
        padding = 0f,
        updateHeightForBounds = updateHeightForBounds,
        updateWidthForBounds = updateWidthForBounds,
        limitRadiiByBounds = limitRadiiByBounds,
        spread = spread,
        shape = shape,
    )

    companion object {
        val PILL_SHAPE_CORNER_RADII = CornerRadii(floatArrayOf(10000f, 10000f, 10000f, 10000f))

        private fun minHeight(cornerRadii: CornerRadii): Float {
            val radii = cornerRadii.values
            return max(radii[3] + radii[2], radii[1] + radii[0])
        }

        private fun minWidth(cornerRadii: CornerRadii): Float {
            val radii = cornerRadii.values
            return max(radii[3] + radii[1], radii[2] + radii[0])
        }
    }
}

/** The filled panel behind the effect. */
data class PanelConfig(
    val topBlurRadius: Float = 64f,
    val bottomBlurRadius: Float = 32f,
    @ColorInt val color: Int = 0xFF34081B.toInt(),
    val alpha: Float = 1f,
    val hdrBoost: Float = 1f,
)

/** The radial gradient the spot light is colored with. */
data class RadialGradientConfig(
    val radius: Float = 59.3f,
    val direction: Int = 1,
    val ratio: Float = 0.34f,
    @ColorInt val innerColor: Int = 0xFFF161F0.toInt(),
    @ColorInt val outerColor: Int = 0xFF34081B.toInt(),
)

/** A blurred light along the top and bottom edges of the panel. */
data class SpotLightConfig(
    val topRadius: Float = 0f,
    val bottomRadius: Float = 64f,
    val alpha: Float = 1f,
    val hdrBoost: Float = 1f,
)

/** A light stroke along the outline; [id] suffixes its uniform names so two can coexist. */
data class BorderLightConfig(
    val id: String = "",
    val topBlurRadius: Float = 30.2f,
    val bottomBlurRadius: Float = 4.4f,
    val topIntensity: Float = 0.06967213f,
    val bottomIntensity: Float = 0.47950816f,
    val strokeWidth: Float = 3f,
    val distortionSpeed: Float = 0f,
    val distortionFrequency: Float = 0f,
    val distortionAmplitude: Float = 0f,
    @ColorInt val color: Int = 0xFFDA6DD5.toInt(),
    val alpha: Float = 1f,
    val hdrBoost: Float = 1f,
)

/** The AGSL body of the dots mask function. */
// ??? Class name: R8 inlined the value class; DotsConfig.toString() keeps the mask names.
@JvmInline
value class DotsMask(val code: String) {
    override fun toString(): String =
        when (this) {
            None -> "None"
            Panel -> "Panel"
            Loader -> "Loader"
            else -> "Unknown"
        }

    companion object {
        val None = DotsMask("return 1;")
        val Panel = DotsMask("return blurredSdfMask;")
        val Loader = DotsMask("return smoothstep(100,-100,p.y)*saturate(calculatePulse()*2);")
    }
}

/** The device class the dots noise is tuned for. */
enum class DeviceType {
    MOBILE,
    DESKTOP,
}

/** Animated dots inside the panel. */
data class DotsConfig(
    val mask: DotsMask = DotsMask.Panel,
    val alpha: Float = 1f,
    @ColorInt val color: Int = DOTS_COLOR,
    val yFractGradientWeight: Float = 0f,
    val waveFrequency: Float = 0.02f,
    val waveAmplitude: Float = 3f,
    val waveSpeed: Float = 10f,
    val maskInnerStrokeWidth: Float = 59f,
    val maskOuterStrokeWidth: Float = 59f,
    val gridSize: Float = 3.5f,
    val maxRadius: Float = 0.12f,
    val minRadius: Float = -0.07f,
    val hdrBoost: Float = 1f,
    val showMaskOnly: Boolean = false,
    val internalDotsConfig: InternalEnergyShaderDotsConfig = getInternalConfig(targetDeviceType),
) {
    companion object {
        @Volatile var targetDeviceType = DeviceType.MOBILE
    }
}

// ??? Members of the layer configs below: nothing in SystemUIGoogle creates one, so R8 kept only
// the
// types.
class RimLightConfig

class RippleLightConfig

class GoogleColorsConfig

class LoaderConfig

class InteractionStateConfig

fun getInternalConfig(deviceType: DeviceType): InternalEnergyShaderDotsConfig =
    if (deviceType == DeviceType.DESKTOP) {
        DESKTOP_INTERNAL_ENERGY_SHADER_DOTS_CONFIG
    } else {
        DEFAULT_INTERNAL_ENERGY_SHADER_DOTS_CONFIG
    }

/** Returns the value of [uniform], or [defaultValue] if the map has none. */
@Suppress("UNCHECKED_CAST")
fun <T> Map<Uniform, *>.getTyped(uniform: Uniform, defaultValue: T): T =
    if (containsKey(uniform)) get(uniform) as T else defaultValue

private fun BorderLightConfig.mapUniforms(uniforms: MutableMap<Uniform, Any>) {
    val borderLightUniforms = BorderLightUniforms(id)
    uniforms[borderLightUniforms.topBlurRadius] = topBlurRadius
    uniforms[borderLightUniforms.bottomBlurRadius] = bottomBlurRadius
    uniforms[borderLightUniforms.topIntensity] = topIntensity
    uniforms[borderLightUniforms.bottomIntensity] = bottomIntensity
    uniforms[borderLightUniforms.strokeWidth] = strokeWidth
    uniforms[borderLightUniforms.color] = color
    uniforms[borderLightUniforms.distortionSpeed] = distortionSpeed
    uniforms[borderLightUniforms.distortionAmplitude] = distortionAmplitude
    uniforms[borderLightUniforms.distortionFrequency] = distortionFrequency
    uniforms[borderLightUniforms.alpha] = alpha
    uniforms[borderLightUniforms.hdrBoost] = hdrBoost
}

/**
 * Centers an item of [size] at [anchorPercent] of [containerSize], kept clear of the margin on the
 * anchored side when it fits.
 */
// ??? Name: R8 inlined it into toUniformMap() and EnergyShaderDrawable.draw().
internal fun anchoredCenter(
    anchorPercent: Float,
    containerSize: Float,
    size: Float,
    startMargin: Float,
    endMargin: Float,
): Float {
    val margin = if (anchorPercent < 0.5) startMargin else endMargin
    val center = anchorPercent * containerSize
    val halfSize = size * 0.5f
    val minCenter = halfSize + margin
    val maxCenter = containerSize - halfSize - margin
    return if (minCenter <= maxCenter) center.coerceIn(minCenter, maxCenter) else center
}
