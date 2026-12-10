/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.utils

import com.google.android.energyeffects.getTyped
import com.google.android.energyeffects.shader.ShaderUniforms
import com.google.android.energyeffects.shader.Uniform

/** Whether any visible layer animates with time, so the time uniform has to keep advancing. */
fun timeUpdateElementsVisible(uniforms: Map<Uniform, Any>): Boolean =
    with(ShaderUniforms) {
        uniforms.getTyped(rippleLightAlpha, 0f) > 0f ||
            uniforms.getTyped(dotsAlpha, 0f) > 0f ||
            (uniforms.getTyped(rimLightAlpha, 0f) > 0f &&
                uniforms.getTyped(rimLightDistortionSpeed, 0f) > 0f &&
                uniforms.getTyped(rimLightDistortionAmp, 0f) > 0f) ||
            (uniforms.getTyped(borderLightAlpha, 0f) > 0f &&
                uniforms.getTyped(borderLightDistortionSpeed, 0f) > 0f &&
                uniforms.getTyped(borderLightDistortionAmp, 0f) > 0f) ||
            (uniforms.getTyped(borderLight2Alpha, 0f) > 0f &&
                uniforms.getTyped(borderLight2DistortionSpeed, 0f) > 0f &&
                uniforms.getTyped(borderLight2DistortionAmp, 0f) > 0f)
    }
