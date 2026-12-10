/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.utils

/** Left, top, right and bottom margins in dp. */
@JvmInline
value class Margins(val values: FloatArray) {
    val horizontal: Float
        get() = values[0] + values[2]

    // ??? Name: R8 inlined it into every caller.
    val vertical: Float
        get() = values[1] + values[3]
}
