package com.hyakei.tftcompanion.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.math.roundToInt

/**
 * Owns the two overlay windows (main panel + minimized bubble) and all
 * geometry: drag, resize grip, bounds clamping (including display-cutout
 * safe insets), rotation re-placement from stored position ratios, and
 * the FLAG_NOT_FOCUSABLE toggle used for search keyboard focus.
 */
class OverlayWindowManager(
    private val context: Context,
    private val holder: OverlayStateHolder
) {
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density

    private var mainView: ComposeView? = null
    private var bubbleView: ComposeView? = null
    private var mainOwner: OverlayLifecycleOwner? = null
    private var bubbleOwner: OverlayLifecycleOwner? = null

    private val mainParams = overlayParams(focusable = false)
    private val bubbleParams = overlayParams(focusable = false).apply {
        width = dp(BUBBLE_DP)
        height = dp(BUBBLE_DP)
    }

    private fun overlayParams(focusable: Boolean) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        },
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            if (focusable) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()

    /** Usable screen rect: full display minus cutout/status safe insets. */
    private data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
    }

    private fun bounds(): Bounds {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.displayCutout() or WindowInsets.Type.statusBars()
            )
            val b = metrics.bounds
            return Bounds(
                left = b.left + insets.left,
                top = b.top + insets.top,
                right = b.right - insets.right,
                bottom = b.bottom - insets.bottom
            )
        }
        val metrics = context.resources.displayMetrics
        return Bounds(0, 0, metrics.widthPixels, metrics.heightPixels)
    }

    fun showMain(content: @ComposableContent) {
        if (mainView == null) {
            val owner = OverlayLifecycleOwner().also { it.onCreate() }
            mainOwner = owner
            mainView = ComposeView(context).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setContent { content() }
            }
            placeMainInitial()
            windowManager.addView(mainView, mainParams)
            owner.onStart()
        }
        mainView?.visibility = View.VISIBLE
        bubbleView?.visibility = View.GONE
        holder.minimized = false
    }

    fun showBubble(content: @ComposableContent) {
        if (bubbleView == null) {
            val owner = OverlayLifecycleOwner().also { it.onCreate() }
            bubbleOwner = owner
            bubbleView = ComposeView(context).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setContent { content() }
            }
            placeBubble()
            windowManager.addView(bubbleView, bubbleParams)
            owner.onStart()
        }
        bubbleView?.visibility = View.VISIBLE
        mainView?.visibility = View.GONE
        holder.minimized = true
    }

    fun destroy() {
        mainView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        mainOwner?.onDestroy()
        bubbleOwner?.onDestroy()
        mainView = null
        bubbleView = null
    }

    // ------------------------------------------------------------ geometry

    private fun placeMainInitial() {
        val b = bounds()
        if (holder.widthPx == 0) {
            holder.widthPx = (b.width * 0.92f).roundToInt()
            holder.heightPx = (b.height * 0.72f).roundToInt()
        }
        applyMainGeometry(b)
    }

    private fun applyMainGeometry(b: Bounds = bounds()) {
        holder.widthPx = holder.widthPx.coerceIn(dp(MIN_WIDTH_DP), b.width)
        holder.heightPx = holder.heightPx.coerceIn(dp(MIN_HEIGHT_DP), b.height)
        mainParams.width = holder.widthPx
        mainParams.height = holder.heightPx
        mainParams.x = b.left +
            ((b.width - holder.widthPx) * holder.xPercent).roundToInt()
        mainParams.y = b.top +
            ((b.height - holder.heightPx) * holder.yPercent).roundToInt()
        clampMain(b)
        mainView?.let { runCatching { windowManager.updateViewLayout(it, mainParams) } }
    }

    private fun clampMain(b: Bounds) {
        mainParams.x = mainParams.x.coerceIn(b.left, maxOf(b.left, b.right - mainParams.width))
        mainParams.y = mainParams.y.coerceIn(b.top, maxOf(b.top, b.bottom - mainParams.height))
        val travelX = (b.width - mainParams.width).coerceAtLeast(1)
        val travelY = (b.height - mainParams.height).coerceAtLeast(1)
        holder.xPercent = ((mainParams.x - b.left).toFloat() / travelX).coerceIn(0f, 1f)
        holder.yPercent = ((mainParams.y - b.top).toFloat() / travelY).coerceIn(0f, 1f)
    }

    /** Drag the main window by a pixel delta, clamped to the safe bounds. */
    fun moveMainBy(dx: Float, dy: Float) {
        val b = bounds()
        mainParams.x += dx.roundToInt()
        mainParams.y += dy.roundToInt()
        clampMain(b)
        mainView?.let { runCatching { windowManager.updateViewLayout(it, mainParams) } }
    }

    /** Resize from the corner grip, clamped to min size and screen bounds. */
    fun resizeMainBy(dx: Float, dy: Float) {
        val b = bounds()
        holder.widthPx = (holder.widthPx + dx.roundToInt())
            .coerceIn(dp(MIN_WIDTH_DP), b.right - mainParams.x)
        holder.heightPx = (holder.heightPx + dy.roundToInt())
            .coerceIn(dp(MIN_HEIGHT_DP), b.bottom - mainParams.y)
        mainParams.width = holder.widthPx
        mainParams.height = holder.heightPx
        clampMain(b)
        mainView?.let { runCatching { windowManager.updateViewLayout(it, mainParams) } }
    }

    private fun placeBubble() {
        val b = bounds()
        bubbleParams.x = b.left +
            ((b.width - bubbleParams.width) * holder.bubbleXPercent).roundToInt()
        bubbleParams.y = b.top +
            ((b.height - bubbleParams.height) * holder.bubbleYPercent).roundToInt()
        clampBubble(b)
        bubbleView?.let { runCatching { windowManager.updateViewLayout(it, bubbleParams) } }
    }

    private fun clampBubble(b: Bounds) {
        bubbleParams.x =
            bubbleParams.x.coerceIn(b.left, maxOf(b.left, b.right - bubbleParams.width))
        bubbleParams.y =
            bubbleParams.y.coerceIn(b.top, maxOf(b.top, b.bottom - bubbleParams.height))
        val travelX = (b.width - bubbleParams.width).coerceAtLeast(1)
        val travelY = (b.height - bubbleParams.height).coerceAtLeast(1)
        holder.bubbleXPercent =
            ((bubbleParams.x - b.left).toFloat() / travelX).coerceIn(0f, 1f)
        holder.bubbleYPercent =
            ((bubbleParams.y - b.top).toFloat() / travelY).coerceIn(0f, 1f)
    }

    fun moveBubbleBy(dx: Float, dy: Float) {
        val b = bounds()
        bubbleParams.x += dx.roundToInt()
        bubbleParams.y += dy.roundToInt()
        clampBubble(b)
        bubbleView?.let { runCatching { windowManager.updateViewLayout(it, bubbleParams) } }
    }

    /** Rotation: re-place both windows from their stored position ratios. */
    fun onConfigurationChanged() {
        val b = bounds()
        if (mainView != null) applyMainGeometry(b)
        if (bubbleView != null) placeBubble()
    }

    /**
     * Default FLAG_NOT_FOCUSABLE keeps touches outside the window going to
     * the game. While the search field is focused the flag is cleared so
     * the keyboard can attach, then restored on blur.
     */
    fun setSearchFocused(focused: Boolean) {
        holder.searchFocused = focused
        mainParams.flags = if (focused) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        mainView?.let { runCatching { windowManager.updateViewLayout(it, mainParams) } }
    }

    companion object {
        private const val MIN_WIDTH_DP = 300
        private const val MIN_HEIGHT_DP = 380
        private const val BUBBLE_DP = 56
    }
}

/** Compose content lambda typealias to keep the manager UI-agnostic. */
typealias ComposableContent = @androidx.compose.runtime.Composable () -> Unit
