/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.builder

import androidx.annotation.ColorInt
import androidx.compose.animation.core.EaseOutCubic
import com.google.android.energyeffects.DotsMask
import com.google.android.energyeffects.EffectState
import com.google.android.energyeffects.EnergyShaderConfig
import com.google.android.energyeffects.LayoutConfig
import com.google.android.energyeffects.PanelConfig
import com.google.android.energyeffects.RadialGradientConfig
import com.google.android.energyeffects.SpotLightConfig
import com.google.android.energyeffects.animation.configKeyframeSequence
import com.google.android.energyeffects.colors.EnergyColors

/**
 * The energy effect of a pill shaped chip: it lights up on entry, settles and then crystallizes
 * into a plain outline on [surfaceColorCrystallized].
 */
// Stock's class is abstract only because R8 found no direct instance.
open class DefaultChipConfig(
    @ColorInt surfaceColor: Int?,
    energyColors: EnergyColors,
    @ColorInt val surfaceColorCrystallized: Int?,
) : DefaultConfig(surfaceColor, energyColors) {

    open fun chipBaseConfig(): EnergyShaderConfig = energyShaderConfig {
        layout = LayoutConfig(cornerRadii = LayoutConfig.PILL_SHAPE_CORNER_RADII, spread = 20f)
        panel = PanelConfig(topBlurRadius = 3f, bottomBlurRadius = 15f, color = surfaceColor!!)
        radialGradient =
            RadialGradientConfig(
                radius = 84f,
                direction = -1,
                ratio = 0.64f,
                innerColor = energyColors.mid,
                outerColor = energyColors.end,
            )
        spotLight = SpotLightConfig(topRadius = 3f, bottomRadius = 15f, alpha = 1f, hdrBoost = 1f)
        borderLight = borderLightConfig {
            topBlurRadius = 3f
            bottomBlurRadius = 15f
            topIntensity = 1f
            bottomIntensity = 0f
            strokeWidth = 1f
            alpha = 1f
            color = energyColors.end
        }
        dots = dotsConfig {
            alpha = 1f
            maskInnerStrokeWidth = 6f
            maskOuterStrokeWidth = 6f
            color = energyColors.neural
            yFractGradientWeight = -1f
            mask = DotsMask.None
        }
    }

    open fun chipEntryConfig(): EnergyShaderConfig =
        chipBaseConfig().copy {
            spotLight = getOrCreateSpotLight().copy(alpha = 1f)
            dots =
                getOrCreateDots()
                    .copy(alpha = 1f, waveFrequency = 0f, waveAmplitude = 0f, waveSpeed = 0f)
        }

    // ??? Name: R8 inlined it into initialConfig() and createEffectsBuilder().
    private fun chipSettledConfig(): EnergyShaderConfig =
        chipBaseConfig().copy {
            layout = layout.copy(spread = 0f)
            panel = getOrCreatePanel().copy(topBlurRadius = 0f, bottomBlurRadius = 0f)
            spotLight = getOrCreateSpotLight().copy(alpha = 0f)
            borderLight =
                getOrCreateBorderLight()
                    .copy(
                        topBlurRadius = 10f,
                        bottomBlurRadius = 0f,
                        topIntensity = 0.4f,
                        bottomIntensity = 0.4f,
                        distortionSpeed = 0.45f,
                        distortionFrequency = 0.0033f,
                        distortionAmplitude = 3f,
                        alpha = 0.7f,
                    )
            dots =
                getOrCreateDots()
                    .copy(alpha = 0.4f, yFractGradientWeight = 0f, maskInnerStrokeWidth = 15f)
            borderLight2 =
                getOrCreateBorderLight2()
                    .copy(
                        topBlurRadius = 10f,
                        strokeWidth = 4f,
                        color = energyColors.end,
                        alpha = 1f,
                    )
        }

    fun chipCrystallizedConfig(): EnergyShaderConfig =
        chipBaseConfig().copy {
            layout = layout.copy(spread = 0f)
            panel =
                getOrCreatePanel()
                    .copy(
                        topBlurRadius = 0f,
                        bottomBlurRadius = 0f,
                        color = surfaceColorCrystallized!!,
                    )
            borderLight =
                getOrCreateBorderLight()
                    .copy(
                        topBlurRadius = 0f,
                        bottomBlurRadius = 8f,
                        topIntensity = 1f,
                        bottomIntensity = 1f,
                        strokeWidth = 2f,
                        alpha = 0.5f,
                    )
            spotLight = getOrCreateSpotLight().copy(alpha = 0f)
            dots =
                getOrCreateDots()
                    .copy(alpha = 0f, waveFrequency = 0f, waveAmplitude = 0f, waveSpeed = 0f)
            borderLight2 =
                getOrCreateBorderLight2()
                    .copy(
                        topBlurRadius = 0f,
                        bottomBlurRadius = 0f,
                        strokeWidth = 2f,
                        color = energyColors.end,
                        alpha = 1f,
                    )
        }

    fun initialConfig(): EnergyShaderConfig =
        EnergyEffectsBuilder.hiddenConfigFor(
            listOf(
                chipBaseConfig(),
                chipEntryConfig(),
                chipSettledConfig(),
                chipCrystallizedConfig(),
                chipCrystallizedConfig(),
            )
        )

    fun createEffectsBuilder(): EnergyEffectsBuilder =
        EnergyEffectsBuilder(initialConfig()).apply {
            states[EffectState.ENTRY] = configKeyframeSequence {
                transitionTo(chipEntryConfig()) {
                    duration = 850
                    defaultEasing = EaseOutCubic
                }
                transitionTo(chipSettledConfig()) { duration = 850 }
            }
            states[EffectState.LOOP] = configKeyframeSequence {
                transitionTo(chipCrystallizedConfig()) {
                    delay = 1000
                    duration = 1200
                }
            }
            states[EffectState.EXIT] = configKeyframeSequence {
                transitionTo(chipCrystallizedConfig()) { duration = 1200 }
            }
        }
}
