/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

/** The lifecycle states of an energy effect, in the order they play. */
enum class EffectState(val ordering: Int) {
    HIDDEN(0),
    ENTRY(1),
    LOOP(2),
    EXIT(3),
}
