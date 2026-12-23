package com.example.a20sight_project.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.LocaleList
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
import com.example.a20sight_project.data.AppPreferences
import java.util.Locale

@SuppressLint("ViewConstructor")
class BreakOverlayView(
    context: Context,
    private val onStartBreakClick: () -> Unit,
    private val onSkipBreakClick: () -> Unit
) : FrameLayout(context) {

    private val localizedContext: Context by lazy {
        val prefs = AppPreferences(context)
        val lang = prefs.loadSettings().language
        val locale = if (lang == "id" || lang == "in") Locale("in", "ID") else Locale("en", "US")
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                setLocales(LocaleList(locale))
            } else {
                setLocale(locale)
            }
        }
        context.createConfigurationContext(config)
    }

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
            text = localizedContext.getString(R.string.rest_your_eyes)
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
            text = localizedContext.getString(R.string.look_away_desc, 20)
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
            text = localizedContext.getString(R.string.seconds_remaining)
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
            text = localizedContext.getString(R.string.start_break_timer)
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
            text = localizedContext.getString(R.string.skip)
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
            text = localizedContext.getString(R.string.hint_timer_running)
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

        subtitleView.text = localizedContext.getString(R.string.look_away_desc, safeTotal)
        secondsTextView.text = safeRemaining.toString()

        val progress = safeRemaining.toFloat() / safeTotal.toFloat()
        ringView.setProgress(progress, animate = !waitingToStart)

        if (waitingToStart) {
            titleView.text = localizedContext.getString(R.string.time_for_eye_break)
            secondsUnitView.text = localizedContext.getString(R.string.ready_to_start)
            startButton.text = localizedContext.getString(R.string.start_timer_format, safeTotal)
            startButton.visibility = View.VISIBLE
            hintTextView.text = localizedContext.getString(R.string.hint_waiting_to_start)
        } else {
            titleView.text = localizedContext.getString(R.string.rest_your_eyes)
            secondsUnitView.text = if (safeRemaining == 0) localizedContext.getString(R.string.done_exclamation) else localizedContext.getString(R.string.seconds_remaining)
            startButton.visibility = View.GONE
            hintTextView.text = localizedContext.getString(R.string.hint_timer_running)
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
            runCatching {
                backCallback?.let {
                    findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(it)
                }
            }
            backCallback = null
        }
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    /**
     * Minimal custom View drawing a smooth circular progress track and animated indicator.
     */
    private class CountdownRingView(context: Context) : View(context) {

        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(8f)
            color = Color.parseColor("#3356C5B8")
            strokeCap = Paint.Cap.ROUND
        }

        private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(8f)
            color = Color.parseColor("#56C5B8")
            strokeCap = Paint.Cap.ROUND
        }

        private val oval = RectF()
        private var currentProgress: Float = 1.0f
        val animator: ValueAnimator = ValueAnimator.ofFloat(1.0f, 1.0f).apply {
            duration = 300
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                currentProgress = it.animatedValue as Float
                invalidate()
            }
        }

        fun setProgress(targetProgress: Float, animate: Boolean) {
            val safeTarget = targetProgress.coerceIn(0f, 1f)
            if (!animate) {
                animator.cancel()
                currentProgress = safeTarget
                invalidate()
                return
            }
            if (animator.isRunning) {
                animator.cancel()
            }
            animator.setFloatValues(currentProgress, safeTarget)
            animator.start()
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            val stroke = trackPaint.strokeWidth
            val halfStroke = stroke / 2f
            oval.set(halfStroke, halfStroke, w - halfStroke, h - halfStroke)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawOval(oval, trackPaint)
            val sweepAngle = currentProgress * 360f
            canvas.drawArc(oval, -90f, sweepAngle, false, progressPaint)
        }

        private fun dpToPx(dp: Float): Float {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)
        }
    }
}
