/*
 * Copyright (C) 2026 The XPerience Project
 * SPDX-License-Identifier: Apache-2.0
 */

package mx.xperience.gamespace.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class WaveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var accentColor = Color.parseColor("#4a9cf7")
    private var lastHeight = 0

    private val maxSamples = 24
    private val samples = FloatArray(maxSamples)
    private var sampleCount = 0

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(32, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val dotGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val linePath = Path()
    private val fillPath = Path()

    fun setWaveAmplitude(targetAmplitude: Float) {
        val clamped = targetAmplitude.coerceIn(0.05f, 1.0f)
        if (sampleCount < maxSamples) {
            samples[sampleCount++] = clamped
        } else {
            System.arraycopy(samples, 1, samples, 0, maxSamples - 1)
            samples[maxSamples - 1] = clamped
        }
        invalidate()
    }

    fun setWaveColor(color: Int) {
        if (accentColor == color && fillPaint.shader != null) return
        accentColor = color
        linePaint.color = color
        dotGlowPaint.color = Color.argb(
            110,
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        )
        updateGradient(height)
        invalidate()
    }

    private fun updateGradient(h: Int) {
        if (h <= 0) return
        lastHeight = h
        val topColor = Color.argb(
            95,
            Color.red(accentColor),
            Color.green(accentColor),
            Color.blue(accentColor)
        )
        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            topColor, Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGradient(h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        if (height != lastHeight || fillPaint.shader == null) {
            updateGradient(height)
        }

        // Subtle mid & bottom telemetry guide lines
        canvas.drawLine(0f, h * 0.5f, w, h * 0.5f, gridPaint)
        canvas.drawLine(0f, h - 1f, w, h - 1f, gridPaint)

        if (sampleCount == 0) return

        val padTop = 6f
        val padBottom = 4f
        val padRight = 6f
        val drawW = (w - padRight).coerceAtLeast(1f)
        val drawH = (h - padTop - padBottom).coerceAtLeast(1f)

        linePath.reset()
        fillPath.reset()

        val count = sampleCount.coerceAtLeast(1)
        val stepX = if (count > 1) drawW / (maxSamples - 1) else 0f
        val startX = drawW - stepX * (count - 1)

        var prevX = startX
        var prevY = padTop + drawH * (1f - samples[0])

        linePath.moveTo(prevX, prevY)
        fillPath.moveTo(prevX, h)
        fillPath.lineTo(prevX, prevY)

        for (i in 1 until count) {
            val x = startX + stepX * i
            val y = padTop + drawH * (1f - samples[i])
            val midX = (prevX + x) * 0.5f
            linePath.cubicTo(midX, prevY, midX, y, x, y)
            fillPath.cubicTo(midX, prevY, midX, y, x, y)
            prevX = x
            prevY = y
        }

        fillPath.lineTo(prevX, h)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)

        // Glowing live sample indicator at the right tip
        canvas.drawCircle(prevX, prevY, 6.5f, dotGlowPaint)
        canvas.drawCircle(prevX, prevY, 3f, dotCorePaint)
    }
}
