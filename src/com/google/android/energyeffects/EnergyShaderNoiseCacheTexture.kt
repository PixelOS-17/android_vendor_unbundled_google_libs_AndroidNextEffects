/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.util.Size
import com.google.android.energyeffects.shader.EnergyShader
import java.util.concurrent.Executor
import kotlin.properties.Delegates

/** Caches the dots noise of [DotsImplementation.SimplexBuffered] in a texture. */
class EnergyShaderNoiseCacheTexture(private val mainExecutor: Executor, dotsConfig: DotsConfig) {
    private var size = Size(0, 0)
    private val noiseCacheGeneratorShader = RuntimeShader(EnergyShader.NOISE_CACHE_SHADER)
    private val frameBufferPaint = Paint().apply { shader = noiseCacheGeneratorShader }
    private var frameBuffer: FrameBuffer? = null
    private var dotsGridSize: Float by Delegates.notNull()
    private var expandedDotsGridSizeDp: Float by Delegates.notNull()

    init {
        val internalConfig = dotsConfig.internalDotsConfig
        noiseCacheGeneratorShader.setFloatUniform(
            "inDotsMotionNoiseScale",
            internalConfig.motionNoiseScaleX,
            internalConfig.motionNoiseScaleY,
        )
        noiseCacheGeneratorShader.setFloatUniform(
            "inDotsMotionNoiseSpeed",
            internalConfig.motionNoiseSpeedX,
            internalConfig.motionNoiseSpeedY,
            internalConfig.motionNoiseSpeedZ,
        )
        noiseCacheGeneratorShader.setFloatUniform(
            "inDotsSizeNoiseScale",
            internalConfig.sizeNoiseScaleX,
            internalConfig.sizeNoiseScaleY,
        )
        noiseCacheGeneratorShader.setFloatUniform("inDotsThresholdMin", internalConfig.thresholdMin)
        noiseCacheGeneratorShader.setFloatUniform("inDotsThresholdMax", internalConfig.thresholdMax)
        expandedDotsGridSizeDp = dotsGridSize + internalConfig.moveStrength
    }

    /** Resizes the cache for an effect of [size] pixels, one texel per expanded grid cell. */
    // ??? Name: R8 inlined it into EnergyShaderDrawable.draw().
    fun updateSize(size: Size, density: Float) {
        if (size == Size(0, 0)) return
        val cellSize = expandedDotsGridSizeDp * density
        val newSize = Size((size.width / cellSize).toInt(), (size.height / cellSize).toInt())
        if (newSize == this.size) return
        frameBuffer?.close()
        frameBuffer = FrameBuffer(newSize.width, newSize.height)
        this.size = newSize
    }

    /** Renders the noise at [time] and passes the texture to [onImageReady]. */
    // ??? Name: R8 inlined it into EnergyShaderDrawable.draw().
    fun render(time: Float, onImageReady: (Bitmap) -> Unit) {
        val frameBuffer = frameBuffer ?: return
        val canvas = frameBuffer.node.beginRecording()
        noiseCacheGeneratorShader.setFloatUniform("inTime", time)
        canvas.drawPaint(frameBufferPaint)
        frameBuffer.node.endRecording()
        frameBuffer.tryObtainingImage(mainExecutor, onImageReady)
    }
}
