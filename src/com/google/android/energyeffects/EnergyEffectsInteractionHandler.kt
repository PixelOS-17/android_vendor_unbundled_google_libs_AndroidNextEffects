/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

import android.graphics.Color
import com.google.android.energyeffects.shader.ShaderUniforms
import com.google.android.energyeffects.shader.Uniform

/** Maps the drawable state of an effect to its scrim and outline uniforms. */
class EnergyEffectsInteractionHandler(var initialShaderConfig: EnergyShaderConfig) {
    // ??? Name: R8 inlined it into EnergyShaderDrawable.onStateChange(). Stock reads the hovered
    // and
    // pressed states and initialShaderConfig.interactionStateConfig too, but R8 removed everything
    // that used them, which leaves only the focus outline.
    fun updateUniforms(state: IntArray, uniforms: MutableMap<Uniform, Any>) {
        val isFocused = state.contains(android.R.attr.state_focused)
        uniforms[ShaderUniforms.scrimAlpha] = 0f
        uniforms[ShaderUniforms.scrimColor] = Color.TRANSPARENT
        uniforms[ShaderUniforms.outlineAlpha] = if (isFocused) 1f else 0f
        uniforms[ShaderUniforms.outlineColor] = Color.TRANSPARENT
        uniforms[ShaderUniforms.outlineStrokeWidth] = 0f
    }
}
