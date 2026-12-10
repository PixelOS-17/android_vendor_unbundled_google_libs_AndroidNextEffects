/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.animation

import com.google.android.energyeffects.EnergyShaderConfig

/** The transitions an effect plays, in order, to reach a state. */
data class KeyframeSequence(
    val transitions: List<KeyframeTransition>,
    val isRepeatable: Boolean = false,
    // ??? Type: always null in stock, so R8 removed the property and kept only its toString()
    // entry.
    val shaderUpdater: Any? = null,
)

abstract class KeyframeSequenceBaseBuilder {
    var isRepeatable = false
}

class KeyframeSequenceBuilder : KeyframeSequenceBaseBuilder() {
    val transitions = mutableListOf<KeyframeTransition>()

    fun build(): KeyframeSequence = KeyframeSequence(transitions, isRepeatable)
}

class KeyframeSequenceConfigBuilder : KeyframeSequenceBaseBuilder() {
    val transitionBuilders = mutableListOf<KeyframeTransitionConfigBuilder>()

    /** Adds a transition to [config]. */
    // ??? Name: R8 inlined it into every caller.
    fun transitionTo(
        config: EnergyShaderConfig,
        block: KeyframeTransitionConfigBuilder.() -> Unit = {},
    ) {
        transitionBuilders.add(KeyframeTransitionConfigBuilder(config).apply(block))
    }
}

// ??? Name: R8 inlined it into EnergyEffectsBuilder.buildKeyframeSequences().
fun keyframeSequence(block: KeyframeSequenceBuilder.() -> Unit): KeyframeSequence =
    KeyframeSequenceBuilder().apply(block).build()

fun configKeyframeSequence(
    block: KeyframeSequenceConfigBuilder.() -> Unit
): KeyframeSequenceConfigBuilder = KeyframeSequenceConfigBuilder().apply(block)
