package com.example.a20sight_project.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.view.KeyEvent
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
    import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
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

    private var backCallback: OnBackInvokedCallback? = null
    
    private var remainingSecondsState by mutableIntStateOf(20)
    private var totalSecondsState by mutableIntStateOf(20)
    private var waitingToStartState by mutableStateOf(false)

    private val lifecycleOwner = OverlayLifecycleOwner()

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true

        // 1. Daftarkan LifecycleOwner buatan agar Compose mau berjalan di WindowManager
        this.setViewTreeLifecycleOwner(lifecycleOwner)
        this.setViewTreeViewModelStoreOwner(lifecycleOwner)
        this.setViewTreeSavedStateRegistryOwner(lifecycleOwner)

        val composeView = ComposeView(localizedContext).apply {
            setContent {
                OverlayContent(
                    remainingSeconds = remainingSecondsState,
                    totalSeconds = totalSecondsState,
                    waitingToStart = waitingToStartState,
                    onStartBreakClick = onStartBreakClick,
                    onSkipBreakClick = onSkipBreakClick
                )
            }
        }
        addView(composeView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun update(remainingSeconds: Int, totalSeconds: Int, waitingToStart: Boolean) {
        remainingSecondsState = remainingSeconds
        totalSecondsState = totalSeconds
        waitingToStartState = waitingToStart
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            // Memblokir tombol back
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // 2. Beri tahu Compose bahwa view ini mulai tampil (Resumed)
        lifecycleOwner.onCreate()
        lifecycleOwner.onStart()
        lifecycleOwner.onResume()
        requestFocus()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val callback = OnBackInvokedCallback {
                    // Intentionally block predictive back gesture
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
        
        // 3. Beri tahu Compose bahwa view ini dihancurkan
        lifecycleOwner.onPause()
        lifecycleOwner.onStop()
        lifecycleOwner.onDestroy()
        super.onDetachedFromWindow()
    }
}

@Composable
private fun OverlayContent(
    remainingSeconds: Int,
    totalSeconds: Int,
    waitingToStart: Boolean,
    onStartBreakClick: () -> Unit,
    onSkipBreakClick: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Safe limits
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val safeRemaining = remainingSeconds.coerceIn(0, safeTotal)
    val progress by animateFloatAsState(
        targetValue = if (waitingToStart) 1f else safeRemaining.toFloat() / safeTotal.toFloat(),
        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
        label = "ring_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5091918))
    ) {
        if (isLandscape) {
            // Layout Landscape: Bersebelahan Kiri & Kanan (Adaptif)
            Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Kiri: Ring Timer
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CountdownRing(progress, safeRemaining, waitingToStart)
                }

                // Kanan: Teks & Tombol
                Column(
                    modifier = Modifier.weight(1f).padding(start = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    HeaderSection(safeTotal, waitingToStart)
                    Spacer(modifier = Modifier.height(24.dp))
                    ActionButtons(safeTotal, waitingToStart, onStartBreakClick, onSkipBreakClick)
                    Spacer(modifier = Modifier.height(8.dp))
                    HintText(waitingToStart)
                }
            }
        } else {
            // Layout Portrait: Atas ke Bawah (Seperti sebelumnya)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                HeaderSection(safeTotal, waitingToStart)
                Spacer(modifier = Modifier.height(32.dp))
                CountdownRing(progress, safeRemaining, waitingToStart)
                Spacer(modifier = Modifier.height(40.dp))
                ActionButtons(safeTotal, waitingToStart, onStartBreakClick, onSkipBreakClick)
                Spacer(modifier = Modifier.height(16.dp))
                HintText(waitingToStart)
            }
        }
    }
}

@Composable
private fun HeaderSection(safeTotal: Int, waitingToStart: Boolean) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .background(Color(0x2656C5B8), shape = CircleShape)
            .border(1.dp, Color(0x5556C5B8), shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_eye_rest),
            contentDescription = null,
            tint = Color(0xFF7CE2D6),
            modifier = Modifier.size(34.dp)
        )
    }
    Spacer(modifier = Modifier.height(24.dp))
    Text(
        text = if (waitingToStart) stringResource(R.string.time_for_eye_break) else stringResource(R.string.rest_your_eyes),
        color = Color(0xFFEFFAF8),
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.look_away_desc, safeTotal),
        color = Color(0xFFB5D2CE),
        fontSize = 15.sp,
        textAlign = TextAlign.Center,
        lineHeight = 22.sp
    )
}

@Composable
private fun CountdownRing(progress: Float, safeRemaining: Int, waitingToStart: Boolean) {
    Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            progress = { 1f },
            modifier = Modifier.fillMaxSize(),
            color = Color(0x3356C5B8),
            strokeWidth = 8.dp,
            strokeCap = StrokeCap.Round
        )
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF56C5B8),
            strokeWidth = 8.dp,
            strokeCap = StrokeCap.Round
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = safeRemaining.toString(),
                color = Color.White,
                fontSize = 68.sp,
                fontWeight = FontWeight.Light
            )
            Text(
                text = if (waitingToStart) stringResource(R.string.ready_to_start) 
                       else if (safeRemaining == 0) stringResource(R.string.done_exclamation) 
                       else stringResource(R.string.seconds_remaining),
                color = Color(0xFF8AC7C0),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun ActionButtons(
    safeTotal: Int,
    waitingToStart: Boolean,
    onStartBreakClick: () -> Unit,
    onSkipBreakClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (waitingToStart) {
            Button(
                onClick = onStartBreakClick,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF56C5B8))
            ) {
                Text(
                    text = stringResource(R.string.start_timer_format, safeTotal),
                    color = Color(0xFF042929),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
        
        Button(
            onClick = onSkipBreakClick,
            modifier = Modifier.fillMaxWidth(0.8f).height(48.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0x1AFFFFFF),
                contentColor = Color(0xFFC7E1DE)
            ),
            border = BorderStroke(1.dp, Color(0x44A5CCC7))
        ) {
            Text(
                text = stringResource(R.string.skip),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun HintText(waitingToStart: Boolean) {
    Text(
        text = if (waitingToStart) stringResource(R.string.hint_waiting_to_start) else stringResource(R.string.hint_timer_running),
        color = Color(0xFF7E9E9B),
        fontSize = 12.sp,
        textAlign = TextAlign.Center
    )
}

/**
 * LifecycleOwner buatan agar Jetpack Compose bisa berjalan di dalam WindowManager
 * tanpa mengalami crash IllegalStateException (ViewTreeLifecycleOwner not found).
 */
class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    fun onCreate() {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun onStart() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    fun onResume() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onPause() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    fun onStop() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}
