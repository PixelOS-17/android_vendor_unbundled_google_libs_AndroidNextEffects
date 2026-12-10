/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.builder

import androidx.annotation.ColorInt
import com.google.android.energyeffects.colors.EnergyColors

/** The colors a default effect config is built from. */
// Stock's class is abstract only because R8 found no direct instance.
open class DefaultConfig(@ColorInt var surfaceColor: Int?, var energyColors: EnergyColors)
