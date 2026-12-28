package com.guyincrown.lucid

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.widget.TextView

val PURPLE = Color.parseColor("#A23BD6")
val DEEP = Color.parseColor("#F21B0836")

/** Rounded surface with a soft purple edge. */
fun Slab(color: Int): Drawable = GradientDrawable().apply {
    setColor(color); cornerRadius = 44f; setStroke(2, Color.parseColor("#55D9A6F5"))
}

fun slab(c: Context, label: String, color: Int, tap: (TextView) -> Unit) = TextView(c).apply {
    text = label; textSize = 17f; setTextColor(Color.WHITE)
    typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    gravity = android.view.Gravity.CENTER
    setPadding(20, 26, 20, 26); background = Slab(color)
    setOnClickListener {
        animate().scaleX(0.92f).scaleY(0.92f).setDuration(70).withEndAction {
            animate().scaleX(1f).scaleY(1f).setDuration(120).start()
        }.start()
        tap(this)
    }
    setOnTouchListener { v, e -> if (e.action == MotionEvent.ACTION_UP) v.performClick(); true }
}
