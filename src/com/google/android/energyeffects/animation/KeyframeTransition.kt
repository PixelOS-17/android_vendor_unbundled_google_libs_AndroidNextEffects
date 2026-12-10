/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.animation

import android.util.Log
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import com.google.android.energyeffects.EnergyShaderConfig
import com.google.android.energyeffects.shader.Uniform

/** Animates the uniforms in [targetKeyFrames] to their values over [duration] ms. */
data class KeyframeTransition(
    val duration: Long,
    val delay: Long,
    val easing: Easing,
    val targetKeyFrames: List<Keyframe>,
) {
    init {
        val uniforms = mutableSetOf<Uniform>()
        val duplicates = mutableSetOf<String>()
        for (keyframe in targetKeyFrames) {
            if (!uniforms.add(keyframe.uniform)) {
                duplicates.add(keyframe.uniform.name)
            }
        }
        if (duplicates.isNotEmpty()) {
            Log.w(
                TAG,
                "Warning: Duplicate uniform(s) defined in KeyframeTransition: $duplicates. " +
                    "Duration: $duration, Delay: $delay",
            )
        }
    }

    private companion object {
        const val TAG = "KeyframeTransition"
    }
}

abstract class KeyframeTransitionBaseBuilder(
    var duration: Long,
    var delay: Long,
    var defaultEasing: Easing,
)

class KeyframeTransitionBuilder(duration: Long, delay: Long, defaultEasing: Easing) :
    KeyframeTransitionBaseBuilder(duration, delay, defaultEasing) {
    val keyframes = mutableListOf<Keyframe>()

    fun build(): KeyframeTransition = KeyframeTransition(duration, delay, defaultEasing, keyframes)
}

/** A transition to [energyShaderConfig]; its keyframes are derived when the sequences are built. */
class KeyframeTransitionConfigBuilder(
    val energyShaderConfig: EnergyShaderConfig,
    duration: Long = 0,
    delay: Long = 0,
    defaultEasing: Easing = LinearEasing,
) : KeyframeTransitionBaseBuilder(duration, delay, defaultEasing) {
    val keyframeEasing = mutableMapOf<Uniform, Easing>()
}

// ??? Name: R8 inlined it into EnergyEffectsBuilder.buildKeyframeSequences().
fun keyframeTransition(
    duration: Long,
    delay: Long,
    easing: Easing,
    block: KeyframeTransitionBuilder.() -> Unit,
): KeyframeTransition = KeyframeTransitionBuilder(duration, delay, easing).apply(block).build()
