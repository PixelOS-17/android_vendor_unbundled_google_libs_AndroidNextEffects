/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.builder

import com.google.android.energyeffects.EffectState
import com.google.android.energyeffects.EnergyShaderConfig
import com.google.android.energyeffects.animation.Keyframe
import com.google.android.energyeffects.animation.KeyframeSequence
import com.google.android.energyeffects.animation.KeyframeSequenceConfigBuilder
import com.google.android.energyeffects.animation.KeyframeTransitionConfigBuilder
import com.google.android.energyeffects.animation.keyframeSequence
import com.google.android.energyeffects.animation.keyframeTransition
import com.google.android.energyeffects.shader.Uniform

/** Builds the keyframe sequences of each [EffectState] from the configs it transitions to. */
class EnergyEffectsBuilder(val initialConfig: EnergyShaderConfig) {
    val states = mutableMapOf<EffectState, KeyframeSequenceConfigBuilder>()

    private val orderedConfigs: List<Map.Entry<EffectState, KeyframeSequenceConfigBuilder>>
        get() = states.entries.sortedBy { it.key.ordering }

    /**
     * Builds the sequences. With [skipConstantUniforms], uniforms that have the same value in every
     * config are left out of the keyframes.
     */
    // ??? Name of the parameter: every caller uses the default, so R8 removed it.
    fun buildKeyframeSequences(
        skipConstantUniforms: Boolean = true
    ): Map<EffectState, KeyframeSequence> {
        val animatedUniforms = if (skipConstantUniforms) findAnimatedUniforms() else null
        return states
            .map { (state, sequenceBuilder) ->
                state to buildKeyframeSequence(sequenceBuilder, animatedUniforms)
            }
            .toMap()
    }

    // ??? Name: R8 inlined it into buildKeyframeSequences().
    private fun findAnimatedUniforms(): Set<Uniform> {
        val configs = orderedConfigs.flatMap { (_, sequenceBuilder) ->
            sequenceBuilder.transitionBuilders.toList().map { it.energyShaderConfig }
        }
        val allConfigs = configs.toList() + listOf(initialConfig)
        val uniformMaps = allConfigs.map { it.toUniformMap() }
        return allConfigs
            .flatMap { config ->
                config
                    .toUniformMap()
                    .filter { (uniform, value) -> uniformMaps.any { it[uniform] != value } }
                    .keys
            }
            .toSet()
    }

    // ??? Name: R8 inlined it into buildKeyframeSequences().
    private fun buildKeyframeSequence(
        sequenceBuilder: KeyframeSequenceConfigBuilder,
        animatedUniforms: Set<Uniform>?,
    ): KeyframeSequence = keyframeSequence {
        isRepeatable = sequenceBuilder.isRepeatable
        for (transitionBuilder in sequenceBuilder.transitionBuilders.toList()) {
            transitions +=
                keyframeTransition(
                    transitionBuilder.duration,
                    transitionBuilder.delay,
                    transitionBuilder.defaultEasing,
                ) {
                    keyframes.addAll(createKeyframes(transitionBuilder, animatedUniforms))
                }
        }
    }

    // ??? Name: R8 inlined it into buildKeyframeSequences().
    private fun createKeyframes(
        transitionBuilder: KeyframeTransitionConfigBuilder,
        animatedUniforms: Set<Uniform>?,
    ): List<Keyframe> =
        transitionBuilder.energyShaderConfig
            .toUniformMap()
            .filter { (uniform, _) -> animatedUniforms?.contains(uniform) ?: true }
            .map { (uniform, value) ->
                Keyframe(uniform, value, transitionBuilder.keyframeEasing[uniform])
            }

    companion object {
        /**
         * Returns the first of [configs] with every layer the others use added, faded out, so the
         * effect can start hidden and animate any layer in.
         */
        // ??? Name: R8 inlined it into DefaultChipConfig and DefaultCardConfig.
        fun hiddenConfigFor(configs: List<EnergyShaderConfig>): EnergyShaderConfig =
            (configs.firstOrNull() ?: EnergyShaderConfig()).copy {
                if (panel == null) {
                    configs
                        .firstOrNull { it.panel != null }
                        ?.panel
                        ?.let { panel = it.copy(alpha = 0f) }
                }
                if (radialGradient == null) {
                    configs
                        .firstOrNull { it.radialGradient != null }
                        ?.radialGradient
                        ?.let { radialGradient = it.copy(radius = 0f) }
                }
                if (spotLight == null) {
                    configs
                        .firstOrNull { it.spotLight != null }
                        ?.spotLight
                        ?.let { spotLight = it.copy(alpha = 0f) }
                }
                if (borderLight == null) {
                    configs
                        .firstOrNull { it.borderLight != null }
                        ?.borderLight
                        ?.let { borderLight = it.copy(alpha = 0f) }
                }
                if (borderLight2 == null) {
                    configs
                        .firstOrNull { it.borderLight2 != null }
                        ?.borderLight2
                        ?.let { borderLight2 = it.copy(alpha = 0f) }
                }
                if (dots == null) {
                    configs
                        .firstOrNull { it.dots != null }
                        ?.dots
                        ?.let { dots = it.copy(alpha = 0f) }
                }
            }
    }
}
