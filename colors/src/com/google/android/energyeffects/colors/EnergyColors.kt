/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.colors

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.util.Log
import android.util.TypedValue
import androidx.annotation.ArrayRes
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.VisibleForTesting
import androidx.core.graphics.ColorUtils
import com.google.ux.material.libmonet.contrast.Contrast
import com.google.ux.material.libmonet.energy.EnergyColors as MonetEnergyColors
import com.google.ux.material.libmonet.energy.EnergyColors.BaseColorRole
import com.google.ux.material.libmonet.utils.ColorUtils as MonetColorUtils

/** The energy gradient colors for a dynamic color token. */
data class EnergyColors(@ColorInt val mid: Int, @ColorInt val end: Int, @ColorInt val neural: Int) {
    companion object {
        private const val TAG = "EnergyColors"

        // ??? Name: R8 inlined it into of().
        private const val MAX_REFERENCE_DEPTH = 10

        @VisibleForTesting const val NEURAL_ALPHA = 0.6f

        @VisibleForTesting const val CONTRAST_THRESHOLD = 1.97

        private val FOUNDATION_ID_TO_MATCH = mutableMapOf<Int, TokenMatch>()
        private val OPPOSITE_MAPPING = mutableMapOf<Int, Int>()

        @Volatile private var isInitialized = false

        /**
         * Returns the energy colors for [colorRes], a dynamic color token or a theme attribute or
         * color resource that resolves to one.
         */
        fun of(@ColorRes colorRes: Int, context: Context): EnergyColors {
            if (!isInitialized) {
                synchronized(this) {
                    if (!isInitialized) {
                        loadRoleAndMappings(
                            context,
                            R.array.energy_primary_tokens,
                            BaseColorRole.PRIMARY,
                        )
                        loadRoleAndMappings(
                            context,
                            R.array.energy_secondary_tokens,
                            BaseColorRole.SECONDARY,
                        )
                        loadRoleAndMappings(
                            context,
                            R.array.energy_tertiary_tokens,
                            BaseColorRole.TERTIARY,
                        )
                        loadRoleAndMappings(
                            context,
                            R.array.energy_surface_tokens,
                            BaseColorRole.SURFACE,
                        )
                        isInitialized = true
                    }
                }
            }

            val (tokenMatch, foundationId) =
                requireNotNull(findTokenMatch(colorRes, context)) {
                    "The ID 0x${Integer.toHexString(colorRes)} does not resolve to a supported dynamic token."
                }
            val baseColor = resolveColor(colorRes, context)
            val isDark =
                when (tokenMatch.polarity) {
                    Polarity.UNKNOWN -> context.isNightMode()
                    Polarity.LIGHT -> false
                    Polarity.DARK -> true
                }
            val primary =
                context.getColor(
                    if (isDark) android.R.color.system_primary_dark
                    else android.R.color.system_primary_light
                )
            val secondary =
                context.getColor(
                    if (isDark) android.R.color.system_secondary_dark
                    else android.R.color.system_secondary_light
                )
            val tertiary =
                context.getColor(
                    if (isDark) android.R.color.system_tertiary_dark
                    else android.R.color.system_tertiary_light
                )
            val surface =
                context.getColor(
                    if (isDark) android.R.color.system_surface_dark
                    else android.R.color.system_surface_light
                )

            val (mid, end) =
                MonetEnergyColors.withAccents(
                    baseColor,
                    primary,
                    secondary,
                    tertiary,
                    surface,
                    false,
                    tokenMatch.role,
                )

            val oppositeId = OPPOSITE_MAPPING[foundationId] ?: 0
            val oppositeColor =
                if (oppositeId != 0) {
                    context.getColor(oppositeId)
                } else {
                    Log.w(
                        TAG,
                        "Opposite color not found for foundation ID 0x" +
                            Integer.toHexString(foundationId),
                    )
                    when (tokenMatch.polarity) {
                        Polarity.UNKNOWN -> if (context.isNightMode()) Color.WHITE else Color.BLACK
                        Polarity.LIGHT -> Color.BLACK
                        Polarity.DARK -> Color.WHITE
                    }
                }
            val (oppositeMid, oppositeEnd) =
                MonetEnergyColors.withAccents(
                    oppositeColor,
                    primary,
                    secondary,
                    tertiary,
                    surface,
                    false,
                    tokenMatch.role,
                )
            var neural = ColorUtils.blendARGB(baseColor, oppositeEnd, NEURAL_ALPHA)
            if (calculateContrast(neural, baseColor) <= CONTRAST_THRESHOLD) {
                neural = ColorUtils.blendARGB(baseColor, oppositeMid, NEURAL_ALPHA)
                if (calculateContrast(neural, baseColor) <= CONTRAST_THRESHOLD) {
                    neural = ColorUtils.blendARGB(baseColor, oppositeColor, NEURAL_ALPHA)
                }
            }
            return EnergyColors(mid, end, neural)
        }

        @JvmStatic
        fun calculateContrast(@ColorInt foreground: Int, @ColorInt background: Int): Double =
            Contrast.ratioOfYs(
                MonetColorUtils.xyzFromArgb(foreground)[1],
                MonetColorUtils.xyzFromArgb(background)[1],
            )

        @JvmStatic
        @VisibleForTesting
        fun resetForTesting() {
            isInitialized = false
            FOUNDATION_ID_TO_MATCH.clear()
            OPPOSITE_MAPPING.clear()
        }

        /**
         * Reads pairs of (foundation token, opposite token) from [arrayRes] and maps each
         * foundation token to [role] and its polarity.
         */
        private fun loadRoleAndMappings(
            context: Context,
            @ArrayRes arrayRes: Int,
            role: BaseColorRole,
        ) {
            val tokens = context.resources.obtainTypedArray(arrayRes)
            try {
                for (i in 0 until tokens.length() step 2) {
                    val foundationId = tokens.getResourceId(i, 0)
                    val oppositeId = tokens.getResourceId(i + 1, 0)
                    if (foundationId == 0) continue
                    val entryName =
                        try {
                            context.resources.getResourceEntryName(foundationId)
                        } catch (e: Exception) {
                            ""
                        }
                    val polarity =
                        when {
                            entryName.endsWith("_dark") -> Polarity.DARK
                            entryName.endsWith("_light") -> Polarity.LIGHT
                            else -> Polarity.UNKNOWN
                        }
                    FOUNDATION_ID_TO_MATCH[foundationId] = TokenMatch(role, polarity)
                    if (oppositeId != 0) {
                        OPPOSITE_MAPPING[foundationId] = oppositeId
                    }
                }
            } finally {
                tokens.recycle()
            }
        }

        // ??? Name: R8 inlined it into of().
        private fun findTokenMatch(id: Int, context: Context): Pair<TokenMatch, Int>? {
            val typedValue = TypedValue()
            var currentId =
                if (context.theme.resolveAttribute(id, typedValue, false)) {
                    if (typedValue.type == TypedValue.TYPE_REFERENCE) typedValue.data
                    else typedValue.resourceId
                } else {
                    id
                }
            var depth = 0
            while (depth < MAX_REFERENCE_DEPTH && currentId != 0) {
                FOUNDATION_ID_TO_MATCH[currentId]?.let {
                    return it to currentId
                }
                try {
                    context.resources.getValue(currentId, typedValue, false)
                    if (typedValue.type != TypedValue.TYPE_REFERENCE) break
                    val nextId = typedValue.data
                    if (nextId == 0 || nextId == currentId) break
                    depth++
                    currentId = nextId
                } catch (e: Exception) {
                    break
                }
            }
            return null
        }

        // ??? Name: R8 inlined it into of().
        @ColorInt
        private fun resolveColor(id: Int, context: Context): Int {
            val typedValue = TypedValue()
            return if (context.theme.resolveAttribute(id, typedValue, true)) {
                if (typedValue.resourceId != 0) context.getColor(typedValue.resourceId)
                else typedValue.data
            } else {
                context.getColor(id)
            }
        }

        // ??? Name: R8 inlined it into of().
        private fun Context.isNightMode(): Boolean =
            resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES

        private enum class Polarity {
            UNKNOWN,
            LIGHT,
            DARK,
        }

        private data class TokenMatch(val role: BaseColorRole, val polarity: Polarity)
    }
}
