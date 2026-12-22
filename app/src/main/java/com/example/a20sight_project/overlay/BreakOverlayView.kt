package com.example.a20sight_project.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.core.content.ContextCompat
import com.example.a20sight_project.R

@SuppressLint("ViewConstructor")
class BreakOverlayView(
    context: Context,
    private val onStartBreakClick: () -> Unit,
    private val onSkipBreakClick: () -> Unit
) : FrameLayout(context) {

    private val ringView: CountdownRingView
    private val titleView: TextView
    private val subtitleView: TextView
    private val secondsTextView: TextView
    private val secondsUnitView: TextView
    private val startButton: Button
    private val skipButton: Button
    private val hintTextView: TextView

    private var backCallback: OnBackInvokedCallback? = null
    private var lastTotalSeconds: Int = 20

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        setBackgroundColor(Color.parseColor("#F5091918"))

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(48), dp(28), dp(36))
        }

        // Soft circular icon badge
        val iconBadge = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#2656C5B8"))
                setStroke(dp(1), Color.parseColor("#5556C5B8"))
            }
        }
        val iconImage = ImageView(context).apply {
            setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_eye_rest))
            setColorFilter(Color.parseColor("#7CE2D6"))
            val iconLp = LayoutParams(dp(34), dp(34), Gravity.CENTER)
            layoutParams = iconLp
        }
        iconBadge.addView(iconImage)
        content.addView(iconBadge, LinearLayout.LayoutParams(dp(68), dp(68)).apply {
            bottomMargin = dp(24)
        })

        // Heading
        titleView = TextView(context).apply {
            text = "Istirahatkan Matamu"
            setTextColor(Color.parseColor("#EFFAF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        content.addView(titleView, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })

        // Subtitle instructions
        subtitleView = TextView(context).apply {
            text = "Lihat objek yang berjarak ± 6 meter (20 kaki)\nselama 20 detik agar mata kembali rileks."
            setTextColor(Color.parseColor("#B5D2CE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        content.addView(subtitleView, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(36) })

        // Circular Countdown Container
        val ringSize = dp(220)
        val ringContainer = FrameLayout(context)
        ringView = CountdownRingView(context)
        ringContainer.addView(ringView, LayoutParams(ringSize, ringSize, Gravity.CENTER))

        val centerTextLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        secondsTextView = TextView(context).apply {
            text = "20"
            setTextColor(Color.parseColor("#FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 68f)
            typeface = Typeface.create("sans-serif-light", Typeface.BOLD)
            includeFontPadding = false
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
        }
        secondsUnitView = TextView(context).apply {
            text = "detik tersisa"
            setTextColor(Color.parseColor("#8AC7C0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
        }
        centerTextLayout.addView(secondsTextView)
        centerTextLayout.addView(secondsUnitView, LinearLayout.LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4) })

        ringContainer.addView(centerTextLayout, LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        content.addView(ringContainer, LinearLayout.LayoutParams(ringSize, ringSize).apply {
            bottomMargin = dp(40)
        })

        // Manual start button (shown only if auto-start is disabled)
        startButton = Button(context).apply {
            text = "Mulai Timer Istirahat"
            isAllCaps = false
            setTextColor(Color.parseColor("#042929"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#56C5B8"))
            }
            visibility = View.GONE
            setOnClickListener { onStartBreakClick() }
        }
        content.addView(startButton, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT,
            dp(54)
        ).apply {
            leftMargin = dp(12)
            rightMargin = dp(12)
            bottomMargin = dp(14)
        })

        // Skip / Dismiss button for flexibility
        skipButton = Button(context).apply {
            text = "Hiraukan & Reset Timer"
            isAllCaps = false
            setTextColor(Color.parseColor("#C7E1DE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#1AFFFFFF"))
                setStroke(dp(1), Color.parseColor("#44A5CCC7"))
            }
            setOnClickListener { onSkipBreakClick() }
        }
        content.addView(skipButton, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT,
            dp(48)
        ).apply {
            leftMargin = dp(24)
            rightMargin = dp(24)
            bottomMargin = dp(20)
        })

        // Bottom caption explaining lock behavior
        hintTextView = TextView(context).apply {
            text = "Tombol kembali dikunci • Layar otomatis terbuka saat timer 0"
            setTextColor(Color.parseColor("#7E9E9B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
        }
        content.addView(hintTextView, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.WRAP_CONTENT
        ))

        val contentLp = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        )
        addView(content, contentLp)
    }

    fun update(remainingSeconds: Int, totalSeconds: Int, waitingToStart: Boolean) {
        val safeTotal = totalSeconds.coerceAtLeast(1)
        val safeRemaining = remainingSeconds.coerceIn(0, safeTotal)
        if (lastTotalSeconds != safeTotal) {
            lastTotalSeconds = safeTotal
        }

        subtitleView.text =
            "Lihat objek yang berjarak ± 6 meter (20 kaki)\nselama $safeTotal detik agar mata kembali rileks."
        secondsTextView.text = safeRemaining.toString()

        val progress = safeRemaining.toFloat() / safeTotal.toFloat()
        ringView.setProgress(progress, animate = !waitingToStart)

        if (waitingToStart) {
            titleView.text = "Waktunya Istirahat Mata"
            secondsUnitView.text = "siap dimulai"
            startButton.text = "Mulai Timer $safeTotal Detik"
            startButton.visibility = View.VISIBLE
            hintTextView.text = "Tombol kembali dikunci • Tekan Mulai atau Hiraukan"
        } else {
            titleView.text = "Istirahatkan Matamu"
            secondsUnitView.text = if (safeRemaining == 0) "selesai!" else "detik tersisa"
            startButton.visibility = View.GONE
            hintTextView.text = "Tombol kembali dikunci • Layar terbuka otomatis saat 0"
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            // Consume Back presses to keep the user focused on eye rest
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestFocus()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val callback = OnBackInvokedCallback {
                    // Intentionally block predictive back gesture while overlay is active
                }
                backCallback = callback
                findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_OVERLAY,
                    callback
                )
            }
        }
    }

    override fun onDetachedFromWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = backCallback
            if (callback != null) {
                runCatching {
                    findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
                }
                backCallback = null
            }
        }
        ringView.cancelAnimation()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}

private class CountdownRingView(context: Context) : View(context) {

    private val strokePx = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        12f,
        resources.displayMetrics
    )

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        color = Color.parseColor("#2656C5B8")
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx + 14f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#2256C5B8")
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#56C5B8")
    }

    private val arcRect = RectF()
    private var displayedProgress: Float = 1f
    private var animator: ValueAnimator? = null

    fun setProgress(target: Float, animate: Boolean) {
        val clamped = target.coerceIn(0f, 1f)
        animator?.cancel()
        if (!animate) {
            displayedProgress = clamped
            invalidate()
            return
        }
        val start = displayedProgress
        animator = ValueAnimator.ofFloat(start, clamped).apply {
            duration = 320L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                displayedProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun cancelAnimation() {
        animator?.cancel()
        animator = null
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val inset = strokePx + 10f
        arcRect.set(inset, inset, w - inset, h - inset)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawOval(arcRect, trackPaint)
        val sweep = 360f * displayedProgress
        if (sweep > 0.5f) {
            canvas.drawArc(arcRect, -90f, sweep, false, glowPaint)
            canvas.drawArc(arcRect, -90f, sweep, false, progressPaint)
        }
    }
}
