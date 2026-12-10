/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.TimeAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.ShapeDrawable
import android.os.Trace
import android.text.format.DateUtils
import android.util.Log
import android.util.Size
import android.util.SizeF
import android.view.animation.LinearInterpolator
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.core.Easing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.google.android.energyeffects.DEFAULT_IMPLEMENTATION
import com.google.android.energyeffects.DotsImplementation
import com.google.android.energyeffects.EffectState
import com.google.android.energyeffects.EnergyEffectsInteractionHandler
import com.google.android.energyeffects.EnergyShaderConfig
import com.google.android.energyeffects.EnergyShaderNoiseCacheTexture
import com.google.android.energyeffects.anchoredCenter
import com.google.android.energyeffects.animation.Keyframe
import com.google.android.energyeffects.animation.KeyframeSequence
import com.google.android.energyeffects.animation.KeyframeTransition
import com.google.android.energyeffects.getTyped
import com.google.android.energyeffects.shader.ColorUniform
import com.google.android.energyeffects.shader.EnergyShader
import com.google.android.energyeffects.shader.FloatArrayUniform
import com.google.android.energyeffects.shader.FloatUniform
import com.google.android.energyeffects.shader.IntUniform
import com.google.android.energyeffects.shader.ShaderUniform
import com.google.android.energyeffects.shader.ShaderUniforms
import com.google.android.energyeffects.shader.Uniform
import com.google.android.energyeffects.shader.UniformShaderSetter
import com.google.android.energyeffects.utils.DelegatedMap
import com.google.android.energyeffects.utils.timeUpdateElementsVisible
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Draws an energy effect and animates it between [EffectState]s along [keyframeSequences].
 *
 * [onStateUpdateFinishedCallback] is called on [uiExecutor] whenever a state is reached.
 */
class EnergyShaderDrawable(
    context: Context,
    initialConfig: EnergyShaderConfig,
    keyframeSequences: Map<EffectState, KeyframeSequence>,
    val initialState: EffectState,
    private val onStateUpdateFinishedCallback: (EffectState) -> Unit,
    private val uiExecutor: Executor = context.mainExecutor,
    val timeSupplierMs: () -> Long,
    val timeOffsetMs: Long? = null,
) : ShapeDrawable() {
    var initialConfig: EnergyShaderConfig = initialConfig
        private set

    val density = context.resources.displayMetrics.density

    private var creationTime = newCreationTime()
    private var timeAnimator = buildTimeAnimator()

    private val energyShader =
        EnergyShader(initialConfig).apply {
            setUniforms(
                initialConfig.toUniformMap().entries.associate { (uniform, value) ->
                    uniform to ShaderUniforms.resolveUniformValue(uniform, value, density)
                }
            )
        }

    val keyframesForStates =
        DelegatedMap(keyframeSequences.toMutableMap()) { _, _ ->
            if (ongoingAnimation?.animator?.isRunning == true) {
                Log.w(TAG, "Updating stating keyframes while animation is running!")
            }
        }

    private val noiseCache =
        if (DEFAULT_IMPLEMENTATION == DotsImplementation.SimplexBuffered) {
            initialConfig.dots?.let { EnergyShaderNoiseCacheTexture(uiExecutor, it) }
        } else {
            null
        }

    /** The current uniform values; a changed value is set on the shader right away. */
    val energyShaderConfig: DelegatedMap<Uniform, Any> =
        DelegatedMap(initialConfig.toUniformMap()) { uniform, value ->
            UniformShaderSetter.setUniformByType(
                energyShader,
                uniform,
                ShaderUniforms.resolveUniformValue(uniform, value, density),
            )
            invalidateSelf()
        }

    @VisibleForTesting internal val paint = Paint().apply { shader = energyShader }

    private val shaderState = AtomicReference(initialState)
    private val stateTraceCookieGenerator = AtomicInteger(FIRST_STATE_TRACE_COOKIE)
    private var currentStateTraceName: String? = null
    private var currentStateTraceCookie: Int? = null
    private val interactionHandler = EnergyEffectsInteractionHandler(initialConfig)
    private var ongoingAnimation: OngoingAnimation? = null
    private var animatorCancelledByStateChange = false

    /** Whether the anchored center is offset by the top left corner of the bounds. */
    var offsetAnchoredCenterByBounds = false

    var onAnimationStarted: (() -> Unit)? = null
    var onAnimationEnded: (() -> Unit)? = null
    var onAnimationCancelled: (() -> Unit)? = null

    fun getUniform(uniform: Uniform): Any? = energyShaderConfig[uniform]

    /**
     * Animates to [state] along its keyframe sequence, or jumps to it if [immediately] is set or
     * the state has no keyframes.
     */
    fun updateState(state: EffectState, immediately: Boolean = false) {
        val currentState = ongoingAnimation?.goalState ?: shaderState.get()
        if (!immediately && currentState == state) {
            Log.i(TAG, "Shader is already at or animating to state $state")
            return
        }
        endStateTrace()
        if (state == EffectState.ENTRY && !immediately) {
            onAnimationStarted?.invoke()
        }
        val cookie = stateTraceCookieGenerator.getAndIncrement()
        val traceName = "EnergyShaderDrawable#State:$state"
        Trace.beginAsyncSection(traceName, cookie)
        currentStateTraceCookie = cookie
        currentStateTraceName = traceName
        animatorCancelledByStateChange = true
        ongoingAnimation?.animator?.cancel()
        animatorCancelledByStateChange = false
        if (immediately) {
            applyStateImmediately(state)
            Log.w(TAG, "Updated immediately to state $state")
            return
        }
        val animation = convertToAnimation(state, energyShaderConfig.toMap())
        if (animation != null) {
            ongoingAnimation = OngoingAnimation(state, animation)
            animation.start()
            return
        }
        Log.w(TAG, "No keyframes built for state $state, updating immediately")
        applyStateImmediately(state)
    }

    fun cancelAllAnimations() {
        animatorCancelledByStateChange = false
        ongoingAnimation?.animator?.cancel()
        ongoingAnimation = null
        timeAnimator.cancel()
    }

    /**
     * Switches to [config] and [keyframeSequences]. With [resetAnimations] the animations stop and
     * the effect goes back to [initialState]; otherwise only the colors of [config] are applied.
     */
    // ??? Name and parameter order: R8 inlined it into SystemUIGoogle's
    // AnimatedNotificationBackgroundGoogle.
    fun updateConfig(
        config: EnergyShaderConfig,
        keyframeSequences: Map<EffectState, KeyframeSequence>,
        resetAnimations: Boolean,
    ) {
        if (resetAnimations) {
            cancelAllAnimations()
            creationTime = newCreationTime()
            timeAnimator = buildTimeAnimator()
            shaderState.set(initialState)
        }
        initialConfig = config
        interactionHandler.initialShaderConfig = config
        val uniforms = config.toUniformMap()
        energyShaderConfig.putAll(
            if (resetAnimations) uniforms else uniforms.filterKeys { it is ColorUniform }
        )
        keyframesForStates.clear()
        keyframesForStates.putAll(keyframeSequences)
    }

    override fun draw(canvas: Canvas) {
        val sizeDp = SizeF(bounds.width() / density, bounds.height() / density)
        if (sizeDp.height > 0f && sizeDp.width > 0f) {
            val layout = initialConfig.layout
            val anchor = PointF(layout.anchorPercentX, layout.anchorPercentY)
            val shaderSize =
                SizeF(
                    energyShaderConfig.getTyped(ShaderUniforms.width, 0f),
                    energyShaderConfig.getTyped(ShaderUniforms.height, 0f),
                )
            val margins = initialConfig.layout.margins.values
            val center =
                PointF(
                    anchoredCenter(
                        anchor.x,
                        sizeDp.width,
                        shaderSize.width,
                        margins[0],
                        margins[2],
                    ),
                    anchoredCenter(
                        anchor.y,
                        sizeDp.height,
                        shaderSize.height,
                        margins[1],
                        margins[3],
                    ),
                )
            if (offsetAnchoredCenterByBounds) {
                energyShaderConfig[ShaderUniforms.centerX] = bounds.left / density + center.x
                energyShaderConfig[ShaderUniforms.centerY] = bounds.top / density + center.y
            } else {
                energyShaderConfig[ShaderUniforms.centerX] = center.x
                energyShaderConfig[ShaderUniforms.centerY] = center.y
            }
        }

        if (
            noiseCache != null &&
                initialConfig.dots != null &&
                !bounds.isEmpty &&
                energyShaderConfig.getTyped(ShaderUniforms.dotsAlpha, 0f) > 0f
        ) {
            val diagonal = sqrt((sizeDp.width.pow(2) + sizeDp.height.pow(2)).toDouble()).toInt()
            noiseCache.updateSize(Size(diagonal, diagonal), density)
            noiseCache.render(energyShaderConfig.getTyped(ShaderUniforms.time, 0f)) { bitmap ->
                if (initialConfig.dots != null) {
                    energyShader.setInputShader(
                        ShaderUniforms.cachedNoiseTexture.name,
                        BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP),
                    )
                }
            }
        }

        if (!timeAnimator.isStarted && timeUpdateElementsVisible(energyShaderConfig)) {
            creationTime = newCreationTime()
            timeAnimator.start()
        }

        val rect = RectF(bounds)
        val outset = -(energyShaderConfig.getTyped(ShaderUniforms.spread, 0f) * density)
        rect.inset(outset, outset)
        canvas.drawRect(rect, paint)
    }

    override fun isStateful(): Boolean = true

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        if (bounds.isEmpty) return
        if (
            initialConfig.dots != null &&
                !bounds.isEmpty &&
                energyShaderConfig[ShaderUniforms.resolution] == null
        ) {
            energyShaderConfig[ShaderUniforms.resolution] =
                floatArrayOf(bounds.width().toFloat(), bounds.height().toFloat())
        }
        val sizeDp = SizeF(bounds.width() / density, bounds.height() / density)
        val layout = initialConfig.layout
        val boundsSize =
            SizeF(
                if (layout.updateWidthForBounds) {
                    sizeDp.width - layout.margins.horizontal
                } else {
                    energyShaderConfig.getTyped(ShaderUniforms.width, sizeDp.width)
                },
                if (layout.updateHeightForBounds) {
                    sizeDp.height - layout.margins.vertical
                } else {
                    energyShaderConfig.getTyped(ShaderUniforms.height, sizeDp.height)
                },
            )
        var cornerRadii =
            energyShaderConfig.getTyped(ShaderUniforms.cornerRadii, floatArrayOf(0f, 0f, 0f, 0f))
        if (layout.limitRadiiByBounds) {
            cornerRadii = limitRadii(cornerRadii, boundsSize.width, boundsSize.height)
        }
        energyShaderConfig[ShaderUniforms.cornerRadii] = cornerRadii

        var panelWidth = boundsSize.width
        var panelHeight = boundsSize.height
        if (!layout.limitRadiiByBounds) {
            val minSize = minPanelSize()
            panelWidth = max(minSize.width, panelWidth)
            if (panelWidth > boundsSize.width) {
                Log.w(TAG, "Panel width is greater than bounds")
            }
            panelHeight = max(minSize.height, panelHeight)
            if (panelHeight > boundsSize.height) {
                Log.w(TAG, "Panel height is greater than bounds")
            }
        }
        energyShaderConfig[ShaderUniforms.width] = panelWidth
        energyShaderConfig[ShaderUniforms.height] = panelHeight
    }

    override fun onStateChange(state: IntArray): Boolean {
        val changed = super.onStateChange(state)
        interactionHandler.updateUniforms(state, energyShaderConfig)
        if (changed) {
            invalidateSelf()
        }
        return changed
    }

    override fun setAlpha(alpha: Int) {
        super.setAlpha(alpha)
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val changed = super.setVisible(visible, restart)
        if (changed && !visible) {
            cancelAllAnimations()
        }
        return changed
    }

    private fun applyStateImmediately(state: EffectState) {
        ongoingAnimation = null
        val targetValues =
            keyframesForStates[state]
                ?.transitions
                ?.flatMap { it.targetKeyFrames }
                ?.associate { it.uniform to it.value }
        energyShaderConfig.putAll(targetValues ?: emptyMap())
        shaderState.set(state)
        onStateUpdateFinishedCallback(state)
        endStateTrace()
    }

    private fun convertToAnimation(
        state: EffectState,
        startValues: Map<Uniform, Any>,
    ): AnimatorSet? {
        val sequence = keyframesForStates[state] ?: return null
        val animators = mutableListOf<Animator>()
        val values = startValues.toMutableMap()
        for (transition in sequence.transitions) {
            transition.buildAnimation(values.toMap())?.let { animators.add(it) }
            for (keyframe in transition.targetKeyFrames) {
                values[keyframe.uniform] = keyframe.value
            }
        }
        val animation =
            (if (animators.isEmpty()) null else AnimatorSet().apply { playSequentially(animators) })
                ?: return null
        animation.addListener(
            object : AnimatorListenerAdapter() {
                private var cancelled = false
                private val shouldRepeat = sequence.isRepeatable

                override fun onAnimationCancel(animator: Animator) {
                    if (ongoingAnimation?.animator == animator) {
                        ongoingAnimation = null
                    }
                    if (!animatorCancelledByStateChange) {
                        onAnimationCancelled?.invoke()
                        clearAnimationCallbacks()
                    }
                    animatorCancelledByStateChange = false
                    cancelled = true
                }

                override fun onAnimationEnd(animator: Animator) {
                    if (cancelled) return
                    if (ongoingAnimation?.animator == animator) {
                        ongoingAnimation = null
                    }
                    if (shaderState.get() != state) {
                        shaderState.set(state)
                        if (state == EffectState.EXIT) {
                            onAnimationEnded?.invoke()
                            clearAnimationCallbacks()
                        }
                        onStateUpdateFinishedCallback(state)
                    }
                    if (shouldRepeat && isVisible && ongoingAnimation?.animator == animator) {
                        val repeat = convertToAnimation(state, energyShaderConfig.toMap())
                        if (repeat != null) {
                            ongoingAnimation = OngoingAnimation(state, repeat)
                            repeat.start()
                        }
                    }
                }
            }
        )
        return animation
    }

    private fun KeyframeTransition.buildAnimation(startValues: Map<Uniform, Any>): AnimatorSet? {
        val animators = targetKeyFrames.mapNotNull {
            it.buildAnimation(duration, easing, startValues)
        }
        if (animators.isEmpty()) return null
        return AnimatorSet().apply {
            duration = this@buildAnimation.duration
            startDelay = delay
            interpolator = LinearInterpolator()
            playTogether(animators)
        }
    }

    private fun Keyframe.buildAnimation(
        duration: Long,
        parentInterpolation: Easing,
        startValues: Map<Uniform, Any>,
    ): ValueAnimator? {
        val startValue =
            startValues[uniform]
                ?: when (uniform) {
                    is FloatUniform -> 0f
                    is IntUniform,
                    is ColorUniform -> 0
                    is FloatArrayUniform -> FloatArray((value as FloatArray).size)
                    is ShaderUniform -> null
                }
        if (startValue == null || startValue == value) return null
        val animator =
            ValueAnimator.ofFloat(0f, 1f).apply {
                interpolator = LinearInterpolator()
                this.duration = duration
                addUpdateListener {
                    val fraction = (easing ?: parentInterpolation).transform(animatedFraction)
                    energyShaderConfig[uniform] =
                        UniformInterpolators.interpolate(uniform, startValue, value, fraction)
                }
            }
        return animator
    }

    private fun buildTimeAnimator(): TimeAnimator =
        TimeAnimator().apply {
            setTimeListener { _, _, _ ->
                if (timeUpdateElementsVisible(energyShaderConfig)) {
                    energyShaderConfig[ShaderUniforms.time] =
                        (timeSupplierMs() - creationTime) / DateUtils.SECOND_IN_MILLIS.toFloat()
                }
            }
        }

    // ??? Name: R8 inlined it into the constructor, draw() and updateConfig().
    private fun newCreationTime(): Long = timeSupplierMs() + (timeOffsetMs ?: Random.nextLong())

    // ??? Name: R8 inlined it into updateState() and applyStateImmediately().
    private fun endStateTrace() {
        val traceName = currentStateTraceName
        val cookie = currentStateTraceCookie
        if (traceName != null && cookie != null) {
            Trace.endAsyncSection(traceName, cookie)
            currentStateTraceName = null
            currentStateTraceCookie = null
        }
    }

    // ??? Name: R8 inlined it into the animator listener.
    private fun clearAnimationCallbacks() {
        onAnimationStarted = null
        onAnimationEnded = null
        onAnimationCancelled = null
    }

    /** The smallest panel the corner radii fit in, in dp. */
    // ??? Name: R8 inlined it into onBoundsChange().
    private fun minPanelSize(): SizeF {
        if (initialConfig.layout.limitRadiiByBounds) return SizeF(0f, 0f)
        val radii =
            energyShaderConfig.getTyped(ShaderUniforms.cornerRadii, floatArrayOf(0f, 0f, 0f, 0f))
        return SizeF(
            max(radii[3] + radii[1], radii[2] + radii[0]),
            max(radii[3] + radii[2], radii[1] + radii[0]),
        )
    }

    /** Scales [radii] down so that adjacent corners fit in [width] by [height]. */
    // ??? Name: R8 inlined it into onBoundsChange().
    private fun limitRadii(radii: FloatArray, width: Float, height: Float): FloatArray {
        if (radii.size != 4) return radii
        val r0 = max(0f, radii[0])
        val r1 = max(0f, radii[1])
        val r2 = max(0f, radii[2])
        val r3 = max(0f, radii[3])
        val maxWidth = max(0f, width)
        val maxHeight = max(0f, height)
        val widthSum1 = r3 + r1
        val widthSum2 = r2 + r0
        val heightSum1 = r3 + r2
        val heightSum2 = r1 + r0
        var scale = 1f
        if (widthSum1 > maxWidth && widthSum1 > MIN_RADII_SUM) {
            scale = min(scale, maxWidth / widthSum1)
        }
        if (widthSum2 > maxWidth && widthSum2 > MIN_RADII_SUM) {
            scale = min(scale, maxWidth / widthSum2)
        }
        if (heightSum1 > maxHeight && heightSum1 > MIN_RADII_SUM) {
            scale = min(scale, maxHeight / heightSum1)
        }
        if (heightSum2 > maxHeight && heightSum2 > MIN_RADII_SUM) {
            scale = min(scale, maxHeight / heightSum2)
        }
        if (scale == 1f) return radii
        return floatArrayOf(
            max(0f, radii[0]) * scale,
            max(0f, radii[1]) * scale,
            max(0f, radii[2]) * scale,
            max(0f, radii[3]) * scale,
        )
    }

    // ??? Name: R8 inlined it into the constructor.
    private fun RuntimeShader.setUniforms(
        uniforms: Map<Uniform, Any>,
        previousUniforms: Map<Uniform, Any> = emptyMap(),
    ) {
        for ((uniform, value) in uniforms) {
            if (value is FloatArray || value is IntArray || value != previousUniforms[uniform]) {
                UniformShaderSetter.setUniformByType(this, uniform, value)
            }
        }
    }

    companion object {
        val TAG = EnergyShaderDrawable::class.simpleName

        // ??? Names of the constants below.
        private const val FIRST_STATE_TRACE_COOKIE = 4000
        private const val MIN_RADII_SUM = 1e-6f
    }
}

/** Interpolates uniform values. */
// ??? Name of the object and its function: R8 inlined both into EnergyShaderDrawable.
private object UniformInterpolators {
    private const val TAG = "UniformInterpolators"

    fun interpolate(uniform: Uniform, start: Any, end: Any, fraction: Float): Any =
        when (uniform) {
            is FloatUniform -> fraction * (end as Float) + (1f - fraction) * (start as Float)
            is ColorUniform -> {
                val startColor =
                    when (start) {
                        is Color -> start
                        is Int -> Color(start)
                        else ->
                            throw IllegalArgumentException(
                                "Unsupported start color type: ${start::class.simpleName}"
                            )
                    }
                val endColor =
                    when (end) {
                        is Color -> end
                        is Int -> Color(end)
                        else ->
                            throw IllegalArgumentException(
                                "Unsupported end color type: ${end::class.simpleName}"
                            )
                    }
                when {
                    startColor.alpha == 0f ->
                        if (endColor.alpha == 0f) Color.Transparent
                        else endColor.copy(alpha = endColor.alpha * fraction)
                    endColor.alpha == 0f ->
                        startColor.copy(alpha = (1f - fraction) * startColor.alpha)
                    else -> lerp(startColor, endColor, fraction)
                }
            }
            is FloatArrayUniform -> {
                val startArray = start as FloatArray
                val endArray = end as FloatArray
                require(startArray.size == endArray.size) { "FloatArray sizes must match" }
                FloatArray(startArray.size) {
                    endArray[it] * fraction + (1f - fraction) * startArray[it]
                }
            }
            is IntUniform,
            is ShaderUniform -> {
                val message =
                    "Linear interpolation (lerp) is not supported for IntUniforms. Uniform name: " +
                        uniform.name
                Log.w(TAG, message)
                throw IllegalArgumentException(message)
            }
        }
}
