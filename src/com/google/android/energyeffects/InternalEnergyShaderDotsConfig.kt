/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

/** How the dots layer generates its noise. */
enum class DotsImplementation {
    SimplexBuffered,
    ValueGradient,
}

/** Tuning of the dots noise that isn't part of the public [DotsConfig]. */
data class InternalEnergyShaderDotsConfig(
    val blurRadius: Float = 0.1f,
    val moveStrength: Float = 2f,
    val sizeNoiseScaleX: Float = 0.2f,
    val sizeNoiseScaleY: Float = 0.2f,
    val motionNoiseScaleX: Float = 2f,
    val motionNoiseScaleY: Float = 2f,
    val motionNoiseSpeedX: Float = 1.06f,
    val motionNoiseSpeedY: Float = 0.62f,
    val motionNoiseSpeedZ: Float = 1.1f,
    val thresholdMin: Float = -0.75f,
    val thresholdMax: Float = 1f,
    val noiseRotationSpeed: Float = 0.1f,
    val noiseSpatialScale: Float = 0.00277f,
    val noiseManhattanLimit: Float = 0.35f,
)

val DEFAULT_IMPLEMENTATION = DotsImplementation.ValueGradient

const val DOTS_COLOR = 0xFFFF71BB.toInt()

val DEFAULT_INTERNAL_ENERGY_SHADER_DOTS_CONFIG =
    InternalEnergyShaderDotsConfig()
        .copy(
            sizeNoiseScaleX = 0.03f,
            sizeNoiseScaleY = 0.04f,
            motionNoiseScaleX = 2f,
            motionNoiseScaleY = 2f,
            motionNoiseSpeedX = 0.6f,
            motionNoiseSpeedY = 0.9f,
            motionNoiseSpeedZ = -1.79f,
        )

val DESKTOP_INTERNAL_ENERGY_SHADER_DOTS_CONFIG =
    DEFAULT_INTERNAL_ENERGY_SHADER_DOTS_CONFIG.copy(
        blurRadius = 0.3f,
        moveStrength = 5f,
        sizeNoiseScaleX = 0f,
        sizeNoiseScaleY = 0f,
        motionNoiseScaleX = 0f,
        motionNoiseScaleY = 0f,
        motionNoiseSpeedX = 0.6f,
        motionNoiseSpeedY = 0.9f,
        motionNoiseSpeedZ = -1.79f,
    )
