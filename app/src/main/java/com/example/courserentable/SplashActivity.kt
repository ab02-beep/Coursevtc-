package com.example.courserentable

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.TextView

class SplashActivity : Activity() {
    private val bgC = Color.parseColor("#0E1411")
    private val green = Color.parseColor("#5FD68C")
    private val muted = Color.parseColor("#9CAAA1")
    private var started = false
    private var anim: AnimatorSet? = null

    private class LogoView(c: Context, fillColor: Int, inkColor: Int) : View(c) {
        var circle = 0f
        var check = 0f
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            fill.color = fillColor
            fill.style = Paint.Style.FILL
            stroke.color = inkColor
            stroke.style = Paint.Style.STROKE
            stroke.strokeCap = Paint.Cap.ROUND
            stroke.strokeJoin = Paint.Join.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            canvas.drawCircle(w / 2, height / 2f, w * 0.5f * circle, fill)
            if (check <= 0f) return
            stroke.strokeWidth = w * 0.07f
            val x1 = w * 0.29f
            val y1 = w * 0.52f
            val x2 = w * 0.44f
            val y2 = w * 0.67f
            val x3 = w * 0.72f
            val y3 = w * 0.36f
            val l1 = Math.hypot((x2 - x1).toDouble(), (y2 - y1).toDouble()).toFloat()
            val l2 = Math.hypot((x3 - x2).toDouble(), (y3 - y2).toDouble()).toFloat()
            val d = check * (l1 + l2)
            val path = Path()
            path.moveTo(x1, y1)
            if (d <= l1) {
                val t = d / l1
                path.lineTo(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)
            } else {
                val t = (d - l1) / l2
                path.lineTo(x2, y2)
                path.lineTo(x2 + (x3 - x2) * t, y2 + (y3 - y2) * t)
            }
            canvas.drawPath(path, stroke)
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        actionBar?.hide()
        window.statusBarColor = bgC
        window.navigationBarColor = bgC
        val d = resources.displayMetrics.density
        val size = (150 * d).toInt()
        val wrap = LinearLayout.LayoutParams.WRAP_CONTENT

        val logo = LogoView(this, green, bgC)
        val title = TextView(this).apply {
            text = "Course rentable"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#ECF1ED"))
            gravity = Gravity.CENTER
            alpha = 0f
        }
        val sub = TextView(this).apply {
            text = "Chaque course, un verdict"
            textSize = 15f
            setTextColor(muted)
            gravity = Gravity.CENTER
            alpha = 0f
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(bgC)
            addView(logo, LinearLayout.LayoutParams(size, size))
            addView(title, LinearLayout.LayoutParams(wrap, wrap).apply { topMargin = (28 * d).toInt() })
            addView(sub, LinearLayout.LayoutParams(wrap, wrap).apply { topMargin = (6 * d).toInt() })
            setOnClickListener { goNext() }
        }
        setContentView(root)

        val a1 = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650
            interpolator = OvershootInterpolator(1.4f)
            addUpdateListener {
                logo.circle = it.animatedValue as Float
                logo.invalidate()
            }
        }
        val a2 = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 450
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                logo.check = it.animatedValue as Float
                logo.invalidate()
            }
        }
        val a3 = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 500
            addUpdateListener {
                val v = it.animatedValue as Float
                title.alpha = v
                title.translationY = (1 - v) * 24 * d
                sub.alpha = v
            }
        }
        val set = AnimatorSet()
        set.playSequentially(a1, a2, a3)
        set.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                root.postDelayed({ goNext() }, 450)
            }
        })
        anim = set
        set.start()
    }

    private fun goNext() {
        if (started) return
        started = true
        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onDestroy() {
        started = true
        anim?.cancel()
        super.onDestroy()
    }
}
