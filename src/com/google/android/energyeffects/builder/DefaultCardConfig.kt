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
import com.google.android.energyeffects.animation.configKeyframeSequence
import com.google.android.energyeffects.colors.EnergyColors

/** The direction a card's energy effect sweeps in. */
enum class CardAnimationDirection {
    SLIDE_DOWN,
    SLIDE_UP,
}

/**
 * The energy effect of a card: it sweeps in along [animationDirection], settles and then pulses its
 * border every few seconds.
 */
// Stock's class is abstract only because R8 found no direct instance.
open class DefaultCardConfig(
    @ColorInt surfaceColor: Int?,
    energyColors: EnergyColors,
    val animationDirection: CardAnimationDirection,
) : DefaultConfig(surfaceColor, energyColors) {

    open fun cardBaseConfig(): EnergyShaderConfig = energyShaderConfig {
        val slideUp = animationDirection == CardAnimationDirection.SLIDE_UP
        layout = LayoutConfig(spread = 20f)
        panel = PanelConfig(topBlurRadius = 0f, bottomBlurRadius = 0f, color = surfaceColor!!)
        radialGradient =
            RadialGradientConfig(
                radius = 60f,
                direction = if (slideUp) -1 else 1,
                ratio = 0.25f,
                innerColor = energyColors.mid,
                outerColor = energyColors.end,
            )
        borderLight = borderLightConfig {
            if (slideUp) {
                topBlurRadius = 8f
                bottomBlurRadius = 40f
                topIntensity = 1f
                bottomIntensity = 0f
            } else {
                topBlurRadius = 40f
                bottomBlurRadius = 8f
                topIntensity = 0f
                bottomIntensity = 1f
            }
            strokeWidth = 1f
            alpha = 0.5f
            color = energyColors.end
        }
        dots = dotsConfig {
            mask = DotsMask.Panel
            alpha = 1f
            maskInnerStrokeWidth = 15f
            maskOuterStrokeWidth = 15f
            yFractGradientWeight = 1f
            color = energyColors.neural
        }
    }

    // ??? Name: R8 inlined it into initialConfig() and createEffectsBuilder().
    private fun cardHiddenConfig(): EnergyShaderConfig =
        cardBaseConfig().copy {
            panel = panel?.copy(alpha = 0f)
            radialGradient = radialGradient?.copy(radius = 0f)
            spotLight = spotLight?.copy(alpha = 0f)
            borderLight = borderLight?.copy(alpha = 0f)
            borderLight2 = borderLight2?.copy(alpha = 0f)
            dots = dots?.copy(alpha = 0f)
        }

    // ??? Name: R8 inlined it into initialConfig() and createEffectsBuilder().
    private fun cardEntryConfig(): EnergyShaderConfig =
        cardBaseConfig().copy {
            panel = getOrCreatePanel().copy(topBlurRadius = 25f, bottomBlurRadius = 8f)
            spotLight =
                getOrCreateSpotLight().copy(topRadius = 32f, bottomRadius = 0f, alpha = 0.6f)
            borderLight =
                getOrCreateBorderLight().let {
                    if (animationDirection == CardAnimationDirection.SLIDE_UP) {
                        it.copy(topBlurRadius = 12f, bottomIntensity = 0.3f)
                    } else {
                        it.copy(bottomBlurRadius = 12f, topIntensity = 0.3f)
                    }
                }
            radialGradient = (radialGradient ?: RadialGradientConfig()).copy(ratio = 0.25f)
        }

    // ??? Name: R8 inlined it into initialConfig() and createEffectsBuilder().
    private fun cardSettledConfig(): EnergyShaderConfig =
        cardBaseConfig().copy {
            val slideUp = animationDirection == CardAnimationDirection.SLIDE_UP
            panel = getOrCreatePanel().copy(topBlurRadius = 0f, bottomBlurRadius = 0f)
            spotLight = getOrCreateSpotLight().copy(alpha = 0f)
            borderLight =
                getOrCreateBorderLight()
                    .copy(
                        topBlurRadius = if (slideUp) 10f else 6f,
                        bottomBlurRadius = if (slideUp) 6f else 10f,
                        topIntensity = if (slideUp) 0.4f else 0f,
                        bottomIntensity = if (slideUp) 0f else 0.4f,
                        distortionSpeed = 0.45f,
                        distortionFrequency = 0.0033f,
                        distortionAmplitude = 15.75f,
                        alpha = 0.5f,
                    )
            dots = getOrCreateDots().copy(alpha = 0.4f)
            spotLight?.let { spotLight = it.copy(alpha = 0f) }
        }

    // ??? Name: R8 inlined it into initialConfig() and createEffectsBuilder().
    private fun cardLoopConfig(): EnergyShaderConfig =
        cardBaseConfig().copy {
            val slideUp = animationDirection == CardAnimationDirection.SLIDE_UP
            borderLight =
                getOrCreateBorderLight()
                    .copy(
                        topBlurRadius = if (slideUp) 16f else 5f,
                        bottomBlurRadius = if (slideUp) 5f else 16f,
                        topIntensity = if (slideUp) 0.4f else 0.1f,
                        bottomIntensity = if (slideUp) 0.1f else 0.4f,
                        strokeWidth = 1f,
                        distortionAmplitude = 0f,
                        alpha = 0.5f,
                    )
            dots = getOrCreateDots().copy(alpha = 0f)
            spotLight?.let { spotLight = it.copy(alpha = 0f) }
        }

    // ??? Name: R8 inlined it into cardExitConfig() and createEffectsBuilder().
    private fun cardFadeOutConfig(): EnergyShaderConfig =
        cardBaseConfig().copy {
            panel = getOrCreatePanel().copy(alpha = 0f)
            borderLight = getOrCreateBorderLight().copy(alpha = 0f)
            dots = getOrCreateDots().copy(alpha = 0f)
        }

    open fun cardExitConfig(): EnergyShaderConfig = cardFadeOutConfig()

    fun initialConfig(): EnergyShaderConfig =
        EnergyEffectsBuilder.hiddenConfigFor(
            listOf(
                cardBaseConfig(),
                cardHiddenConfig(),
                cardEntryConfig(),
                cardSettledConfig(),
                cardLoopConfig(),
                cardExitConfig(),
            )
        )

    fun createEffectsBuilder(): EnergyEffectsBuilder =
        EnergyEffectsBuilder(initialConfig()).apply {
            states[EffectState.HIDDEN] = configKeyframeSequence {
                transitionTo(cardHiddenConfig()) { duration = 1200 }
            }
            states[EffectState.ENTRY] = configKeyframeSequence {
                transitionTo(cardEntryConfig()) {
                    duration = 1200
                    defaultEasing = EaseOutCubic
                }
                transitionTo(cardSettledConfig()) { duration = 1200 }
            }
            states[EffectState.LOOP] = configKeyframeSequence {
                isRepeatable = true
                transitionTo(cardLoopConfig()) {
                    delay = 4000
                    duration = 1200
                }
            }
            states[EffectState.EXIT] = configKeyframeSequence {
                transitionTo(cardFadeOutConfig()) { duration = 400 }
                transitionTo(cardExitConfig())
            }
        }
}
