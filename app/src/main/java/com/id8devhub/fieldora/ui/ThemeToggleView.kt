package com.id8devhub.fieldora.ui

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.accessibility.AccessibilityEvent
import android.util.AttributeSet
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.id8devhub.fieldora.R
import kotlin.math.min

/** Compact Fieldora theme control with a sliding thumb and custom sun/moon glyphs. */
class ThemeToggleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val density = resources.displayMetrics.density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val trackRect = RectF()
    private val moonPath = Path()
    private val argb = ArgbEvaluator()
    private var darkMode = false
    private var thumbProgress = 0f
    private var onThemeChanged: ((Boolean) -> Unit)? = null

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = "Dark mode off. Switch to dark mode."
    }

    fun setOnThemeChangedListener(listener: (Boolean) -> Unit) {
        onThemeChanged = listener
    }

    fun setDarkMode(enabled: Boolean, animate: Boolean = false) {
        darkMode = enabled
        contentDescription = if (enabled) "Dark mode on. Switch to light mode." else "Dark mode off. Switch to dark mode."
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED)
        val target = if (enabled) 1f else 0f
        if (!animate) {
            thumbProgress = target
            invalidate()
            return
        }
        ValueAnimator.ofFloat(thumbProgress, target).apply {
            duration = 190L
            addUpdateListener {
                thumbProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val width = width.toFloat()
        val height = height.toFloat()
        val radius = height / 2f
        val offTrack = color(R.color.toggle_track_light)
        val onTrack = color(R.color.toggle_track_dark)
        val offThumb = color(R.color.toggle_thumb_light)
        val onThumb = color(R.color.toggle_thumb_dark)
        trackPaint.color = argb.evaluate(thumbProgress, offTrack, onTrack) as Int
        trackRect.set(0f, 0f, width, height)
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        val thumbRadius = maxOf(0f, radius - dp(4f))
        val left = radius
        val right = width - radius
        val thumbCenterX = left + (right - left) * thumbProgress
        val centerY = height / 2f
        thumbPaint.color = argb.evaluate(thumbProgress, offThumb, onThumb) as Int
        canvas.drawCircle(thumbCenterX, centerY, thumbRadius, thumbPaint)

        val glyphSize = min(dp(18f), thumbRadius * 1.25f)
        drawSun(canvas, thumbCenterX, centerY, glyphSize, 1f - thumbProgress)
        drawMoon(canvas, thumbCenterX, centerY, glyphSize, thumbProgress)
    }

    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, size: Float, visibility: Float) {
        if (visibility <= 0f) return
        val color = color(R.color.theme_sun)
        val alpha = (visibility * 255).toInt()
        iconPaint.color = color
        iconPaint.alpha = alpha
        rayPaint.color = color
        rayPaint.alpha = alpha
        rayPaint.strokeWidth = dp(1.6f)
        val centerRadius = size * 0.22f
        val inner = size * 0.36f
        val outer = size * 0.48f
        canvas.drawCircle(cx, cy, centerRadius, iconPaint)
        for (index in 0 until 8) {
            val angle = Math.toRadians(index * 45.0)
            val dx = kotlin.math.cos(angle).toFloat()
            val dy = kotlin.math.sin(angle).toFloat()
            canvas.drawLine(cx + dx * inner, cy + dy * inner, cx + dx * outer, cy + dy * outer, rayPaint)
        }
    }

    private fun drawMoon(canvas: Canvas, cx: Float, cy: Float, size: Float, visibility: Float) {
        if (visibility <= 0f) return
        val radius = size / 2f
        moonPath.reset()
        moonPath.moveTo(cx + radius * 0.55f, cy - radius * 0.92f)
        moonPath.cubicTo(cx - radius * 0.35f, cy - radius * 0.86f, cx - radius * 0.75f, cy + radius * 0.28f, cx + radius * 0.12f, cy + radius * 0.88f)
        moonPath.cubicTo(cx + radius * 0.62f, cy + radius * 0.94f, cx + radius * 0.98f, cy + radius * 0.60f, cx + radius * 1.02f, cy + radius * 0.24f)
        moonPath.cubicTo(cx + radius * 0.26f, cy + radius * 0.50f, cx - radius * 0.08f, cy - radius * 0.22f, cx + radius * 0.55f, cy - radius * 0.92f)
        moonPath.close()
        iconPaint.color = color(R.color.theme_moon)
        iconPaint.alpha = (visibility * 255).toInt()
        canvas.drawPath(moonPath, iconPaint)
    }

    override fun performClick(): Boolean {
        super.performClick()
        setDarkMode(!darkMode, animate = true)
        onThemeChanged?.invoke(darkMode)
        return true
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.Switch"
        info.isCheckable = true
        info.isChecked = darkMode
    }

    private fun color(id: Int): Int = ContextCompat.getColor(context, id)
    private fun dp(value: Float): Float = value * density
}
