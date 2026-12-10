/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.animation

import androidx.compose.animation.core.Easing
import com.google.android.energyeffects.shader.Uniform

/** The target [value] of a uniform; [easing] overrides the transition's easing if set. */
data class Keyframe(val uniform: Uniform, val value: Any, val easing: Easing? = null)
