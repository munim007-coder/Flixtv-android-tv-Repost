package com.flixtv.androidtv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.webkit.WebView
import android.widget.FrameLayout
import kotlin.math.max
import kotlin.math.min

/**
 * Wraps the WebView and provides an Android TV D-pad virtual cursor + smooth scrolling.
 * Toggle between Virtual Cursor mode and Direct D-pad mode using the MENU button.
 */
class TvCursorLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    var cursorEnabled: Boolean = true
    var cursorSpeedPx: Float = 24.0f

    private var cursorX: Float = 0f
    private var cursorY: Float = 0f
    private var initialized: Boolean = false

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 244, 63, 94)
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!initialized && w > 0 && h > 0) {
            cursorX = w / 2f
            cursorY = h / 2f
            initialized = true
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (cursorEnabled && initialized) {
            canvas.drawCircle(cursorX, cursorY, 14f, fillPaint)
            canvas.drawCircle(cursorX, cursorY, 14f, strokePaint)
        }
    }

    fun handleDpadKey(keyCode: Int, event: KeyEvent, webView: WebView): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU && event.action == KeyEvent.ACTION_DOWN) {
            cursorEnabled = !cursorEnabled
            invalidate()
            return true
        }
        if (!cursorEnabled) return false
        if (event.action != KeyEvent.ACTION_DOWN) return false

        val step = cursorSpeedPx * (1f + min(event.repeatCount, 8) * 0.25f)

        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                cursorX = max(8f, cursorX - step)
                invalidate()
                return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                cursorX = min(width - 8f, cursorX + step)
                invalidate()
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (cursorY <= 60f) {
                    webView.scrollBy(0, -140)
                } else {
                    cursorY = max(8f, cursorY - step)
                }
                invalidate()
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (cursorY >= height - 60f) {
                    webView.scrollBy(0, 140)
                } else {
                    cursorY = min(height - 8f, cursorY + step)
                }
                invalidate()
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                simulateTap(webView, cursorX, cursorY)
                return true
            }
        }
        return false
    }

    private fun simulateTap(webView: WebView, x: Float, y: Float) {
        val downTime = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val upEvent = MotionEvent.obtain(downTime, downTime + 45, MotionEvent.ACTION_UP, x, y, 0)
        webView.dispatchTouchEvent(downEvent)
        webView.dispatchTouchEvent(upEvent)
        downEvent.recycle()
        upEvent.recycle()
    }
}
