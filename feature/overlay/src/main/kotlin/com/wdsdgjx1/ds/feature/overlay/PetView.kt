package com.wdsdgjx1.ds.feature.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.sin

/**
 * 桌宠绘制视图：全部用 Canvas 画，不依赖图片资源。
 * - 心情决定表情与颜色，饱食度过低时变成饿的嘴形
 * - 空闲时定时眨眼；被抚摸/喂食时跳一下并冒气泡
 */
class PetView(context: Context) : View(context) {

    var state: PetState = PetState.INITIAL
        set(value) { field = value; invalidate() }

    private val density = resources.displayMetrics.density
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33261E") }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#66FF8A80") }
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2FFFFFF") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33261E")
        textAlign = Paint.Align.CENTER
        textSize = 12f * density
    }

    private var blink = false
    private var bouncePx = 0f
    private var bubble: String? = null
    private var bounceAnim: ValueAnimator? = null
    private val bubbleRect = RectF()

    private val blinker = object : Runnable {
        override fun run() {
            blink = true
            invalidate()
            postDelayed({ blink = false; invalidate() }, 140L)
            postDelayed(this, 3_600L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        postDelayed(blinker, 1_500L)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(blinker)
        bounceAnim?.cancel()
        super.onDetachedFromWindow()
    }

    /** 互动后向上跳一下并冒一个短气泡。 */
    fun react(text: String) {
        bubble = text
        bounceAnim?.cancel()
        bounceAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 620L
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                bouncePx = sin(t * Math.PI).toFloat() * 10f * density
                invalidate()
            }
            start()
        }
        postDelayed({ if (bubble == text) { bubble = null; invalidate() } }, 1_800L)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val r = minOf(w, h) * 0.30f
        val baseY = h - r - 12f * density - bouncePx

        // 气泡
        bubble?.let { text ->
            val tw = textPaint.measureText(text) + 16f * density
            val th = 11f * density
            val left = (cx - tw / 2f).coerceAtLeast(2f * density)
            bubbleRect.set(left, 2f * density, left + tw, 2f * density + 2f * th)
            canvas.drawRoundRect(bubbleRect, th, th, bubblePaint)
            canvas.drawText(text, bubbleRect.centerX(), bubbleRect.centerY() + 4f * density, textPaint)
        }

        val mood = state.mood
        val hungry = state.fullness <= 15
        bodyPaint.color = when {
            hungry -> Color.parseColor("#B8C4CC")
            mood >= 80 -> Color.parseColor("#FFD86B")
            mood >= 55 -> Color.parseColor("#FFC27A")
            mood >= 30 -> Color.parseColor("#E8C29A")
            else -> Color.parseColor("#C9BFAE")
        }

        // 猫耳
        canvas.drawPath(
            android.graphics.Path().apply {
                moveTo(cx - r * 0.75f, baseY - r * 0.55f)
                lineTo(cx - r * 0.45f, baseY - r * 1.5f)
                lineTo(cx - r * 0.08f, baseY - r * 0.85f)
                close()
            },
            bodyPaint,
        )
        canvas.drawPath(
            android.graphics.Path().apply {
                moveTo(cx + r * 0.75f, baseY - r * 0.55f)
                lineTo(cx + r * 0.45f, baseY - r * 1.5f)
                lineTo(cx + r * 0.08f, baseY - r * 0.85f)
                close()
            },
            bodyPaint,
        )
        // 身体
        canvas.drawOval(RectF(cx - r, baseY - r, cx + r, baseY + r * 0.9f), bodyPaint)

        // 眼睛
        val eyeY = baseY - r * 0.18f
        val eyeDx = r * 0.42f
        if (blink) {
            canvas.drawLine(cx - eyeDx - r * 0.14f, eyeY, cx - eyeDx + r * 0.14f, eyeY, darkPaint)
            canvas.drawLine(cx + eyeDx - r * 0.14f, eyeY, cx + eyeDx + r * 0.14f, eyeY, darkPaint)
        } else {
            canvas.drawCircle(cx - eyeDx, eyeY, r * 0.19f, eyePaint)
            canvas.drawCircle(cx + eyeDx, eyeY, r * 0.19f, eyePaint)
            canvas.drawCircle(cx - eyeDx, eyeY, r * 0.10f, darkPaint)
            canvas.drawCircle(cx + eyeDx, eyeY, r * 0.10f, darkPaint)
        }
        // 腮红
        if (mood >= 55) {
            canvas.drawCircle(cx - r * 0.62f, baseY + r * 0.18f, r * 0.14f, blushPaint)
            canvas.drawCircle(cx + r * 0.62f, baseY + r * 0.18f, r * 0.14f, blushPaint)
        }
        // 嘴
        val mouthY = baseY + r * 0.30f
        val mouthW = r * (if (hungry || mood < 30) 0.16f else 0.34f)
        canvas.drawArc(
            RectF(cx - mouthW, mouthY - r * 0.22f, cx + mouthW, mouthY + r * 0.22f),
            if (mood < 30 || hungry) 200f else 20f,
            if (mood < 30 || hungry) 140f else 140f,
            false,
            darkPaint,
        )
    }
}
