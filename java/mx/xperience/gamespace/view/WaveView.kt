/*
 * Copyright (C) 2026 The XPerience Project
 * SPDX-License-Identifier: Apache-2.0
 */

package mx.xperience.gamespace.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.math.sqrt

class WaveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var accentColor = Color.parseColor("#00D2FF")
    private var lastWidth = 0
    private var lastHeight = 0

    private val maxSamples = 24
    private val samples = FloatArray(maxSamples)
    private val ptX = FloatArray(maxSamples)
    private val ptY = FloatArray(maxSamples)

    private var phase = 0f
    private var pulseRadius = 0f
    private var pulseAlpha = 0f
    private var lastAmplitude = 0.22f
    private var attached = false

    init {
        // Semilla para que el HUD llene todo el ancho desde el primer frame
        samples.fill(0.22f)
    }

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!attached) return
                if (!isShown) {
                    postDelayed(this, 150L)
                    return
                }
                phase += 0.09f
                if (phase > 6283.18f) phase = 0f

                    if (pulseAlpha > 0f) {
                        pulseRadius += 2.1f
                        pulseAlpha = (pulseAlpha - 0.055f).coerceAtLeast(0f)
                    }
                    invalidate()
                    postOnAnimation(this)
        }
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val glowWidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(42, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        style = Paint.Style.STROKE
        strokeWidth = 9f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val glowMidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(92, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(32, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1f
        pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
    }

    private val scannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(130, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
        pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
    }

    private val dotGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(135, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        style = Paint.Style.FILL
    }

    private val dotCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val pulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val linePath = Path()
    private val fillPath = Path()

    fun setWaveAmplitude(targetAmplitude: Float) {
        val clamped = targetAmplitude.coerceIn(0.05f, 1.0f)
        if (clamped - lastAmplitude > 0.15f) {
            pulseRadius = 8f
            pulseAlpha = 0.9f
        }
        lastAmplitude = clamped

        System.arraycopy(samples, 1, samples, 0, maxSamples - 1)
        samples[maxSamples - 1] = clamped
        invalidate()
    }

    fun setWaveColor(color: Int) {
        if (accentColor == color && fillPaint.shader != null && barPaint.shader != null) return
            accentColor = color
            val r = Color.red(color)
            val g = Color.green(color)
            val b = Color.blue(color)

            glowWidePaint.color = Color.argb(42, r, g, b)
            glowMidPaint.color = Color.argb(92, r, g, b)
            scannerPaint.color = Color.argb(130, r, g, b)
            dotGlowPaint.color = Color.argb(135, r, g, b)
            pulsePaint.color = color

            updateShaders(width, height)
            invalidate()
    }

    private fun updateShaders(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
            lastWidth = w
            lastHeight = h
            val r = Color.red(accentColor)
            val g = Color.green(accentColor)
            val b = Color.blue(accentColor)

            fillPaint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                                              Color.argb(125, r, g, b),
                                              Color.TRANSPARENT,
                                              Shader.TileMode.CLAMP
            )

            barPaint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                                             Color.argb(78, r, g, b),
                                             Color.argb(22, r, g, b),
                                             Shader.TileMode.CLAMP
            )

            val isWarm = r > b
            val c0 = if (isWarm) Color.parseColor("#9B51E0") else Color.parseColor("#3A7BD5")
            val c1 = if (isWarm) Color.parseColor("#FF2A85") else Color.parseColor("#00E5FF")
            val c2 = if (isWarm) Color.parseColor("#FF8A00") else Color.parseColor("#7AF4FF")

            linePaint.shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                                              intArrayOf(c0, c1, c2, Color.WHITE),
                                              floatArrayOf(0f, 0.55f, 0.85f, 1f),
                                              Shader.TileMode.CLAMP
            )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShaders(w, h)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        postOnAnimation(frameRunnable)
    }

    override fun onDetachedFromWindow() {
        attached = false
        removeCallbacks(frameRunnable)
        super.onDetachedFromWindow()
    }

    private fun visualLevel(raw: Float): Float {
        val r = raw.coerceIn(0f, 1f)
        // Piso bajo para que valores mínimos sigan visibles; resto lineal
        return (0.07f + 0.90f * r).coerceIn(0.07f, 0.97f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

            if (width != lastWidth || height != lastHeight || fillPaint.shader == null) {
                updateShaders(width, height)
            }

            val padLeft = 6f
            val padTop = 12f
            val padBottom = 8f
            val padRight = 16f
            val drawW = (w - padLeft - padRight).coerceAtLeast(1f)
            val drawH = (h - padTop - padBottom).coerceAtLeast(1f)
            val baseY = padTop + drawH

            // Guías HUD punteadas
            canvas.drawLine(0f, padTop + drawH * 0.32f, w, padTop + drawH * 0.32f, gridPaint)
            canvas.drawLine(0f, padTop + drawH * 0.68f, w, padTop + drawH * 0.68f, gridPaint)
            canvas.drawLine(0f, h - 1f, w, h - 1f, gridPaint)

            val count = maxSamples
            val stepX = drawW / (maxSamples - 1)

            var minS = samples[0]
            var maxS = samples[0]
            for (i in 1 until count) {
                val v = samples[i]
                if (v < minS) minS = v
                    if (v > maxS) maxS = v
            }
            val isFlat = (maxS - minS) < 0.015f

            // 1. Niveles visuales + micro-oscilación sobre la línea completa
            for (i in 0 until count) {
                val rawVisual = visualLevel(samples[i])
                val ripple = if (isFlat) {
                    sin(phase + i * 0.58f) * 0.090f + sin(phase * 1.7f - i * 0.34f) * 0.030f
                } else {
                    val tailWeight = i.toFloat() / (count - 1)
                    sin(phase - (count - 1 - i) * 0.45f) * 0.012f * tailWeight
                }
                ptX[i] = padLeft + stepX * i
                ptY[i] = (padTop + drawH * (1f - (rawVisual + ripple))).coerceIn(padTop, baseY)
            }

            // 2. Barras EQ redondeadas
            val halfBar = (stepX * 0.36f).coerceIn(2f, 5.5f)
            for (i in 0 until count) {
                val x = ptX[i]
                val level = ((baseY - ptY[i]) / drawH).coerceIn(0.22f, 0.95f)
                val barTop = baseY - drawH * level
                canvas.drawRoundRect(x - halfBar, barTop, x + halfBar, baseY, 2.5f, 2.5f, barPaint)
            }

            // 3. Curva Catmull-Rom -> Bezier
            linePath.reset()
            fillPath.reset()
            linePath.moveTo(ptX[0], ptY[0])
            for (i in 1 until count) {
                val p0x = if (i >= 2) ptX[i - 2] else ptX[i - 1]
                val p0y = if (i >= 2) ptY[i - 2] else ptY[i - 1]
                val p1x = ptX[i - 1]
                val p1y = ptY[i - 1]
                val p2x = ptX[i]
                val p2y = ptY[i]
                val p3x = if (i + 1 < count) ptX[i + 1] else ptX[i]
                val p3y = if (i + 1 < count) ptY[i + 1] else ptY[i]

                val c1x = p1x + (p2x - p0x) / 6f
                val c1y = p1y + (p2y - p0y) / 6f
                val c2x = p2x - (p3x - p1x) / 6f
                val c2y = p2y - (p3y - p1y) / 6f
                linePath.cubicTo(c1x, c1y, c2x, c2y, p2x, p2y)
            }

            fillPath.addPath(linePath)
            fillPath.lineTo(ptX[count - 1], baseY)
            fillPath.lineTo(ptX[0], baseY)
            fillPath.close()

            canvas.drawPath(fillPath, fillPaint)

            // 4. Doble glow + trazo neón
            canvas.drawPath(linePath, glowWidePaint)
            canvas.drawPath(linePath, glowMidPaint)
            canvas.drawPath(linePath, linePaint)

            // 5. Scanner vertical en la punta viva
            val liveX = ptX[count - 1]
            val liveY = ptY[count - 1]
            canvas.drawLine(liveX, 2f, liveX, h - 1f, scannerPaint)

            // 6. Punta cometa
            canvas.drawCircle(liveX, liveY, 7.5f, dotGlowPaint)
            canvas.drawCircle(liveX, liveY, 2.8f, dotCorePaint)

            // 7. Anillo de pulso con radio limitado para que no se recorte
            if (pulseAlpha > 0f) {
                val maxFit = minOf(liveX, liveY, w - liveX, h - liveY).coerceAtLeast(4f)
                val rDraw = pulseRadius.coerceAtMost(maxFit)
                pulsePaint.alpha = (pulseAlpha * 255).toInt().coerceIn(0, 255)
                canvas.drawCircle(liveX, liveY, rDraw, pulsePaint)
            }
    }
}
