/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.view

import android.animation.AnimatorSet
import com.google.android.energyeffects.EffectState

/** An animation that is running towards [goalState]. */
data class OngoingAnimation(val goalState: EffectState, val animator: AnimatorSet)
