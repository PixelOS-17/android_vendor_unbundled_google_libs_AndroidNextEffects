/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorSpace
import android.graphics.HardwareBufferRenderer
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.util.Size
import android.util.SizeF
import java.time.Duration

/** The blurred Google colors gradient, rendered once into a hardware bitmap. */
object GoogleColorsGradient {
    private val googleColorColors =
        intArrayOf(
            0xFF4285F4.toInt(),
            0xFF4285F4.toInt(),
            0xFF9378FF.toInt(),
            0xFFF96BD6.toInt(),
            0xFFEA4335.toInt(),
            0xFFEA4335.toInt(),
            0xFFFF6B2B.toInt(),
            0xFFFBBC04.toInt(),
            0xFFFDD663.toInt(),
            0xFF88DE42.toInt(),
            0xFF5BB974.toInt(),
            0xFF5BB974.toInt(),
            0xFF00A99B.toInt(),
            0xFF669DF6.toInt(),
            0xFF4285F4.toInt(),
            0xFF4285F4.toInt(),
        )
    private val googleColorStops =
        floatArrayOf(
            0f,
            0.15f,
            0.22f,
            0.25f,
            0.3f,
            0.37f,
            0.43f,
            0.48f,
            0.58f,
            0.63f,
            0.69f,
            0.77f,
            0.82f,
            0.87f,
            0.96f,
            1f,
        )

    // ??? Names of the constants below.
    private const val GRADIENT_WIDTH = 1000f
    private const val GRADIENT_HEIGHT = 1f
    private const val BLUR_RADIUS = 40f
    private const val RENDER_TIMEOUT_MS = 3000L

    val googleColorsGradient: BitmapShader by lazy {
        val gradientSize = SizeF(GRADIENT_WIDTH, GRADIENT_HEIGHT)
        val gradient =
            LinearGradient(
                0f,
                0f,
                gradientSize.width,
                gradientSize.height,
                googleColorColors,
                googleColorStops,
                Shader.TileMode.CLAMP,
            )
        val size = Size(gradientSize.width.toInt(), gradientSize.height.toInt())
        val buffer =
            HardwareBuffer.create(
                size.width,
                size.height,
                HardwareBuffer.RGBA_8888,
                1,
                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
            )
        val renderer = HardwareBufferRenderer(buffer)
        val node = RenderNode("GoogleColorsGradient")
        node.setPosition(0, 0, size.width, size.height)
        node.setRenderEffect(RenderEffect.createBlurEffect(BLUR_RADIUS, 0f, Shader.TileMode.CLAMP))
        renderer.setContentRoot(node)
        val canvas = node.beginRecording()
        canvas.drawRect(
            0f,
            0f,
            gradientSize.width,
            gradientSize.height,
            Paint().apply { shader = gradient },
        )
        node.endRecording()
        val colorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        var bitmap: Bitmap? = null
        renderer.obtainRenderRequest().setColorSpace(colorSpace).draw({ it.run() }) { result ->
            if (result.status == HardwareBufferRenderer.RenderResult.SUCCESS) {
                result.fence.await(Duration.ofMillis(RENDER_TIMEOUT_MS))
                bitmap = Bitmap.wrapHardwareBuffer(buffer, colorSpace)
            }
        }
        renderer.close()
        val renderedBitmap =
            checkNotNull(bitmap) { "Failed to render GoogleColorsGradient into hardware bitmap" }
        BitmapShader(renderedBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
}
