package com.ghosttypewriter

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.sin

/**
 * Draws the realistic vintage mechanical typewriter lever bars behind the keys.
 * When any key is struck, the lever directly behind it kicks downward with a metallic flash!
 */
class TypewriterMechanismView(context: Context) : View(context) {

    private val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#111316")
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A000000")
    }
    private val leverPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val leverEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D8DCE0")
        strokeWidth = 2f
    }

    private val numLevers = 14
    private val kickAmounts = FloatArray(numLevers)

    fun triggerLeverAtNormalizedX(normX: Float) {
        val idx = (normX * numLevers).toInt().coerceIn(0, numLevers - 1)
        kickAmounts[idx] = 1f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        canvas.drawColor(Color.parseColor("#EBEEF0"))
        val marginX = w * 0.06f
        val usableW = w - marginX * 2f
        val step = usableW / (numLevers - 1)
        var needsAnim = false

        for (i in 0 until numLevers) {
            val kick = kickAmounts[i]
            if (kick > 0.01f) {
                kickAmounts[i] *= 0.78f
                needsAnim = true
            } else {
                kickAmounts[i] = 0f
            }
            val cx = marginX + i * step
            val topSlotW = 9f
            val topSlotH = 26f
            canvas.drawRoundRect(
                RectF(cx - topSlotW / 2f, 4f, cx + topSlotW / 2f, 4f + topSlotH),
                4f, 4f, slotPaint
            )
            val spread = ((i - (numLevers - 1) / 2f) / numLevers) * 28f
            val startX = cx
            val endX = cx - spread * 0.65f
            val offsetY = kick * 18f
            val barW = 10f
            canvas.drawLine(startX + 4f, topSlotH + offsetY, endX + 4f, h - 8f + offsetY, shadowPaint.apply { strokeWidth = barW + 2f })
            val shader = LinearGradient(
                startX - barW / 2f, 0f, startX + barW / 2f, 0f,
                intArrayOf(
                    Color.parseColor("#4D5258"),
                    Color.parseColor(if (kick > 0.2f) "#FFFFFF" else "#BCC3C9"),
                    Color.parseColor("#6B727A"),
                    Color.parseColor("#3B3F44")
                ),
                floatArrayOf(0f, 0.35f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
            leverPaint.shader = shader
            leverPaint.strokeWidth = barW
            leverPaint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(startX, topSlotH * 0.8f + offsetY, endX, h - 10f + offsetY, leverPaint)
            canvas.drawLine(startX - 1.5f, topSlotH * 0.85f + offsetY, endX - 1.5f, h - 12f + offsetY, leverEdgePaint)
        }

        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A8188")
        }
        canvas.drawRoundRect(RectF(w * 0.31f, h - 28f, w * 0.39f, h - 4f), 6f, 6f, bracketPaint)
        canvas.drawRoundRect(RectF(w * 0.61f, h - 28f, w * 0.69f, h - 4f), 6f, 6f, bracketPaint)
        if (needsAnim) postInvalidateOnAnimation()
    }
}

/**
 * Sleek glowing voice waveform ribbon for Ghost Mode (matches the user's screenshot).
 */
class GhostWaveView(context: Context) : View(context) {

    private var phase = 0f
    private var amplitude = 0.15f
    private var targetAmplitude = 0.15f
    private var listening = false
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    fun setListening(active: Boolean) {
        listening = active
        if (!active) targetAmplitude = 0.08f
        invalidate()
    }

    fun updateRms(rmsDb: Float) {
        targetAmplitude = ((rmsDb + 2f) / 11f).coerceIn(0.12f, 1.0f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val midY = h / 2f
        amplitude += (targetAmplitude - amplitude) * 0.25f
        phase += if (listening) 0.18f else 0.05f
        val topPath = Path()
        val botPath = Path()
        val steps = 40
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val envelope = sin(t * Math.PI).toFloat()
            val wave = sin(t * 9.0 + phase).toFloat() * 0.5f +
                       sin(t * 15.0 - phase * 1.4).toFloat() * 0.5f
            val thick = 2.5f + (h * 0.38f * amplitude * envelope * (0.45f + 0.55f * kotlin.math.abs(wave)))
            if (i == 0) {
                topPath.moveTo(x, midY - thick)
                botPath.moveTo(x, midY + thick)
            } else {
                topPath.lineTo(x, midY - thick)
                botPath.lineTo(x, midY + thick)
            }
        }
        val ribbon = Path(topPath)
        for (i in steps downTo 0) {
            val t = i.toFloat() / steps
            val x = t * w
            val envelope = sin(t * Math.PI).toFloat()
            val wave = sin(t * 9.0 + phase).toFloat() * 0.5f +
                       sin(t * 15.0 - phase * 1.4).toFloat() * 0.5f
            val thick = 2.5f + (h * 0.38f * amplitude * envelope * (0.45f + 0.55f * kotlin.math.abs(wave)))
            ribbon.lineTo(x, midY + thick)
        }
        ribbon.close()
        corePaint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(
                Color.parseColor("#90CAF9"),
                Color.parseColor("#1976D2"),
                Color.parseColor("#0B0B0D"),
                Color.parseColor("#FF7043"),
                Color.parseColor("#FFB74D")
            ),
            floatArrayOf(0f, 0.25f, 0.52f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(ribbon, corePaint)
        glowPaint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(
                Color.parseColor("#64B5F6"),
                Color.parseColor("#FF8A65"),
                Color.parseColor("#FFD54F")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(topPath, glowPaint)
        if (listening) postInvalidateOnAnimation()
    }
}
