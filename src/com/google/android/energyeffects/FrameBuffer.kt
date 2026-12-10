/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.HardwareBufferRenderer
import android.graphics.RenderNode
import android.hardware.HardwareBuffer
import java.time.Duration
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** An offscreen hardware buffer that a [RenderNode] is rendered into. */
class FrameBuffer(width: Int, height: Int) {
    val buffer: HardwareBuffer =
        HardwareBuffer.create(
            width,
            height,
            HardwareBuffer.RGBA_8888,
            1,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
        )
    val renderer = HardwareBufferRenderer(buffer)
    val node =
        RenderNode("content").apply {
            setPosition(0, 0, width, height)
            renderer.setContentRoot(this)
        }
    val executor: ExecutorService = Executors.newFixedThreadPool(1)
    val colorSpace: ColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)

    // ??? Name: R8 inlined it into EnergyShaderDrawable.draw().
    fun close() {
        buffer.close()
        renderer.close()
        executor.shutdown()
    }

    /** Renders [node] and passes the result to [onImageReady] on [callbackExecutor]. */
    fun tryObtainingImage(callbackExecutor: Executor, onImageReady: (Bitmap) -> Unit) {
        if (renderer.isClosed) return
        renderer.obtainRenderRequest().setColorSpace(colorSpace).draw(executor) { result ->
            if (result.status == HardwareBufferRenderer.RenderResult.SUCCESS) {
                result.fence.await(Duration.ofMillis(RENDER_TIMEOUT_MS))
                if (buffer.isClosed) return@draw
                Bitmap.wrapHardwareBuffer(buffer, colorSpace)?.let {
                    callbackExecutor.execute { onImageReady(it) }
                }
            }
        }
    }

    private companion object {
        // ??? Name.
        const val RENDER_TIMEOUT_MS = 3000L
    }
}
