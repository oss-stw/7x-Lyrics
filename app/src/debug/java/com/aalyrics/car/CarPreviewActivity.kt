package com.aalyrics.car

import android.app.Activity
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import androidx.car.app.SurfaceContainer
import com.aalyrics.LyricsEngine
import com.aalyrics.source.NowPlayingTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Debug builds only: draws the car screen without a car, to check its layout. Shows one of
 * [DemoMode]'s songs on a surface of a chosen size:
 *   adb shell am start -n com.aalyrics.view/com.aalyrics.car.CarPreviewActivity --ei w 800 --ei h 400 --ei dpi 160 --es song en
 */
class CarPreviewActivity : Activity() {
    private val scope = CoroutineScope(Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val width = intent.getIntExtra("w", 800)
        val height = intent.getIntExtra("h", 400)
        val dpi = intent.getIntExtra("dpi", 160)
        File(filesDir, "demo").writeText(intent.getStringExtra("song") ?: "en")

        val renderer = LyricsRenderer(this)
        val view = SurfaceView(this)
        view.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) = Unit
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
                renderer.onSurfaceAvailable(SurfaceContainer(holder.surface, w, h, dpi))
                renderer.onVisibleAreaChanged(Rect(0, 0, w, h))
            }
            override fun surfaceDestroyed(holder: SurfaceHolder) = renderer.onSurfaceDestroyed(SurfaceContainer(holder.surface, 0, 0, 0))
        })
        view.setOnTouchListener { v, event ->
            if (event.actionMasked == android.view.MotionEvent.ACTION_UP) { renderer.onClick(event.x, event.y); v.performClick() }
            true
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(view, FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.START))
        })
        // Keep the phone's own bars off the picture, so a screenshot shows only the car screen.
        if (android.os.Build.VERSION.SDK_INT >= 30) window.insetsController?.hide(android.view.WindowInsets.Type.systemBars())
        scope.launch {
            DemoMode.wrap(this@CarPreviewActivity, emptyFlow<Pair<NowPlayingTracker.Source, LyricsEngine.Display>>()).collect { (source, display) ->
                renderer.update(source, display)
            }
        }
    }

    override fun onDestroy() {
        File(filesDir, "demo").delete()
        scope.cancel()
        super.onDestroy()
    }
}
