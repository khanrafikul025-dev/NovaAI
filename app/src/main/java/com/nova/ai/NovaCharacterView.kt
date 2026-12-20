package com.nova.ai

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.sin

class NovaCharacterView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var isSpeaking = false
    var isListening = false

    private var animTime = 0f
    private var blinkProgress = 0f

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFFFFF")
        style = Paint.Style.FILL
        setShadowLayer(25f, 0f, 10f, Color.parseColor("#4000E5FF"))
    }

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#111827")
        style = Paint.Style.FILL
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        style = Paint.Style.FILL
        setShadowLayer(18f, 0f, 0f, Color.parseColor("#00E5FF"))
    }

    private val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF80AB")
        alpha = 150
        style = Paint.Style.FILL
    }

    private val headphonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF4081")
        style = Paint.Style.FILL
        setShadowLayer(15f, 0f, 0f, Color.parseColor("#FF4081"))
    }

    private val animator = ValueAnimator.ofFloat(0f, 1000f).apply {
        duration = 100000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            animTime += 0.08f
            val cycle = (animTime % 28f)
            blinkProgress = if (cycle in 26.5f..28f) {
                sin(((cycle - 26.5f) / 1.5f) * Math.PI).toFloat()
            } else 0f
            invalidate()
        }
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        animator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val floatOffset = sin(animTime.toDouble()).toFloat() * 14f
        val cy = h / 2f + floatOffset
        val r = (minOf(w, h) * 0.34f)

        // নিয়ন গ্লো কালার পরিবর্তন (কথা বলা / শোনার সময়)
        val activeColor = when {
            isSpeaking -> Color.parseColor("#FF4081")
            isListening -> Color.parseColor("#00FF87")
            else -> Color.parseColor("#00E5FF")
        }
        glowPaint.color = activeColor
        glowPaint.setShadowLayer(20f, 0f, 0f, activeColor)

        // কিউট হেডফোন / কানের অংশ (বাম ও ডান)
        canvas.drawRoundRect(
            RectF(cx - r * 1.18f, cy - r * 0.35f, cx - r * 0.85f, cy + r * 0.35f),
            30f, 30f, headphonePaint
        )
        canvas.drawRoundRect(
            RectF(cx + r * 0.85f, cy - r * 0.35f, cx + r * 1.18f, cy + r * 0.35f),
            30f, 30f, headphonePaint
        )

        // অ্যান্টেনা
        val antPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, cy - r * 0.9f, cx, cy - r * 1.25f, antPaint)
        canvas.drawCircle(cx, cy - r * 1.28f, r * 0.12f, glowPaint)

        // সাদা গোল রোবট মাথা
        canvas.drawRoundRect(
            RectF(cx - r, cy - r * 0.9f, cx + r, cy + r * 0.85f),
            r * 0.65f, r * 0.65f, bodyPaint
        )

        // কালো স্ক্রিন ফেস
        canvas.drawRoundRect(
            RectF(cx - r * 0.78f, cy - r * 0.58f, cx + r * 0.78f, cy + r * 0.52f),
            r * 0.45f, r * 0.45f, facePaint
        )

        // কিউট ব্লাশ (গোলাপি গাল)
        canvas.drawOval(
            RectF(cx - r * 0.62f, cy + r * 0.08f, cx - r * 0.36f, cy + r * 0.22f),
            blushPaint
        )
        canvas.drawOval(
            RectF(cx + r * 0.36f, cy + r * 0.08f, cx + r * 0.62f, cy + r * 0.22f),
            blushPaint
        )

        // চোখ (মিটমিট অ্যানিমেশনসহ)
        val eyeHeight = (r * 0.22f) * (1f - blinkProgress * 0.85f)
        val eyeWidth = r * 0.17f
        val eyeY = cy - r * 0.12f

        // বাম চোখ
        canvas.drawRoundRect(
            RectF(cx - r * 0.46f - eyeWidth / 2f, eyeY - eyeHeight, cx - r * 0.46f + eyeWidth / 2f, eyeY + eyeHeight),
            eyeWidth, eyeWidth, glowPaint
        )
        // ডান চোখ
        canvas.drawRoundRect(
            RectF(cx + r * 0.46f - eyeWidth / 2f, eyeY - eyeHeight, cx + r * 0.46f + eyeWidth / 2f, eyeY + eyeHeight),
            eyeWidth, eyeWidth, glowPaint
        )

        // মুখ (কথা বলার সময় নড়বে)
        val mouthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
        }
        if (isSpeaking) {
            val talkH = r * (0.06f + Math.abs(sin((animTime * 4f).toDouble())).toFloat() * 0.12f)
            canvas.drawRoundRect(
                RectF(cx - r * 0.22f, cy + r * 0.24f - talkH, cx + r * 0.22f, cy + r * 0.24f + talkH),
                20f, 20f, glowPaint
            )
        } else {
            val smileRect = RectF(cx - r * 0.22f, cy + r * 0.08f, cx + r * 0.22f, cy + r * 0.34f)
            canvas.drawArc(smileRect, 15f, 150f, false, mouthPaint)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator.cancel()
    }
}
