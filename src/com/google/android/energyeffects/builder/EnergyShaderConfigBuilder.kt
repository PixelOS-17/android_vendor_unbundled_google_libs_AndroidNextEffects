/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.builder

import com.google.android.energyeffects.BorderLightConfig
import com.google.android.energyeffects.DotsConfig
import com.google.android.energyeffects.EnergyShaderConfig
import com.google.android.energyeffects.PanelConfig
import com.google.android.energyeffects.SpotLightConfig

/** Mutable form of an [EnergyShaderConfig], for the config DSL. */
class EnergyShaderConfigBuilder(config: EnergyShaderConfig) {
    var layout = config.layout
    var panel = config.panel
    var radialGradient = config.radialGradient
    var rimLight = config.rimLight
    var spotLight = config.spotLight
    var borderLight = config.borderLight
    var borderLight2 = config.borderLight2
    var rippleLight = config.rippleLight
    var googleColors = config.googleColors
    var dots = config.dots
    var loader = config.loader
    var interactionStateConfig = config.interactionStateConfig

    fun build(): EnergyShaderConfig =
        EnergyShaderConfig(
            layout,
            panel,
            radialGradient,
            rimLight,
            spotLight,
            borderLight,
            borderLight2,
            rippleLight,
            googleColors,
            dots,
            loader,
            interactionStateConfig,
        )

    fun getOrCreatePanel(): PanelConfig = panel ?: PanelConfig()

    fun getOrCreateSpotLight(): SpotLightConfig = spotLight ?: SpotLightConfig()

    fun getOrCreateBorderLight(): BorderLightConfig = borderLight ?: BorderLightConfig()

    fun getOrCreateBorderLight2(): BorderLightConfig = borderLight2 ?: BorderLightConfig(id = "2")

    fun getOrCreateDots(): DotsConfig = dots ?: DotsConfig()
}

/** Mutable form of a [BorderLightConfig]. */
class BorderLightConfigBuilder(config: BorderLightConfig) {
    val id = config.id
    var topBlurRadius = config.topBlurRadius
    var bottomBlurRadius = config.bottomBlurRadius
    var topIntensity = config.topIntensity
    var bottomIntensity = config.bottomIntensity
    var strokeWidth = config.strokeWidth
    var distortionSpeed = config.distortionSpeed
    var distortionFrequency = config.distortionFrequency
    var distortionAmplitude = config.distortionAmplitude
    var color = config.color
    var alpha = config.alpha
    var hdrBoost = config.hdrBoost

    fun build(): BorderLightConfig =
        BorderLightConfig(
            id,
            topBlurRadius,
            bottomBlurRadius,
            topIntensity,
            bottomIntensity,
            strokeWidth,
            distortionSpeed,
            distortionFrequency,
            distortionAmplitude,
            color,
            alpha,
            hdrBoost,
        )
}

/** Mutable form of the public parameters of a [DotsConfig]. */
class DotsConfigBuilder(private val config: DotsConfig) {
    var mask = config.mask
    var alpha = config.alpha
    var color = config.color
    var yFractGradientWeight = config.yFractGradientWeight
    var waveFrequency = config.waveFrequency
    var waveAmplitude = config.waveAmplitude
    var waveSpeed = config.waveSpeed
    var maskInnerStrokeWidth = config.maskInnerStrokeWidth
    var maskOuterStrokeWidth = config.maskOuterStrokeWidth

    fun build(): DotsConfig =
        config.copy(
            mask = mask,
            alpha = alpha,
            color = color,
            yFractGradientWeight = yFractGradientWeight,
            waveFrequency = waveFrequency,
            waveAmplitude = waveAmplitude,
            waveSpeed = waveSpeed,
            maskInnerStrokeWidth = maskInnerStrokeWidth,
            maskOuterStrokeWidth = maskOuterStrokeWidth,
        )
}

fun energyShaderConfig(block: EnergyShaderConfigBuilder.() -> Unit): EnergyShaderConfig =
    EnergyShaderConfig().copy(block)

fun EnergyShaderConfig.copy(block: EnergyShaderConfigBuilder.() -> Unit): EnergyShaderConfig =
    EnergyShaderConfigBuilder(this).apply(block).build()

fun dotsConfig(block: DotsConfigBuilder.() -> Unit): DotsConfig =
    DotsConfigBuilder(DotsConfig()).apply(block).build()

// ??? Name: R8 inlined it into every caller.
fun borderLightConfig(block: BorderLightConfigBuilder.() -> Unit): BorderLightConfig =
    BorderLightConfigBuilder(BorderLightConfig()).apply(block).build()
