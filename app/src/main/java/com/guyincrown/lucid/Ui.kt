package com.guyincrown.lucid

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.widget.TextView

val PURPLE = Color.parseColor("#A23BD6")
val DEEP = Color.parseColor("#F21B0836")

/** Slanted slab, cut to match the L in the logo. */
class Slab(private val color: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = this@Slab.color }
    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height().toFloat()
        c.drawPath(Path().apply { moveTo(24f, 0f); lineTo(w, 0f); lineTo(w - 24f, h); lineTo(0f, h); close() }, paint)
    }
    override fun setAlpha(a: Int) { paint.alpha = a }
    override fun setColorFilter(f: ColorFilter?) { paint.colorFilter = f }
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

fun slab(c: Context, label: String, color: Int, tap: (TextView) -> Unit) = TextView(c).apply {
    text = label; textSize = 17f; setTextColor(Color.WHITE)
    typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC)
    setPadding(56, 26, 56, 26); background = Slab(color)
    setOnClickListener {
        animate().scaleX(0.92f).scaleY(0.92f).setDuration(70).withEndAction {
            animate().scaleX(1f).scaleY(1f).setDuration(120).start()
        }.start()
        tap(this)
    }
    setOnTouchListener { v, e -> if (e.action == MotionEvent.ACTION_UP) v.performClick(); true }
}
