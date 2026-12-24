package com.artwidj.genshinmacro.data

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.WindowInsets
import android.view.WindowManager
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import com.artwidj.genshinmacro.domain.model.ViewportInfo

object ViewportHelper {
    fun currentOrientation(context: Context): ScreenOrientation {
        return when (context.resources.configuration.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> ScreenOrientation.LANDSCAPE
            else -> ScreenOrientation.PORTRAIT
        }
    }

    /**
     * Reads current display viewport dimensions and optional system/cutout insets.
     * Safe to call from both Activity and Service contexts on API 26+.
     */
    fun currentViewport(
        context: Context,
        includeSystemInsets: Boolean = false
    ): ViewportInfo {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val orientation = currentOrientation(context)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val bounds = metrics.bounds
            val width = bounds.width()
            val height = bounds.height()
            if (includeSystemInsets) {
                val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                ViewportInfo(
                    widthPx = width,
                    heightPx = height,
                    orientation = orientation,
                    insetLeftPx = insets.left,
                    insetTopPx = insets.top,
                    insetRightPx = insets.right,
                    insetBottomPx = insets.bottom
                )
            } else {
                ViewportInfo(
                    widthPx = width,
                    heightPx = height,
                    orientation = orientation
                )
            }
        } else {
            val metrics = context.resources.displayMetrics
            ViewportInfo(
                widthPx = metrics.widthPixels,
                heightPx = metrics.heightPixels,
                orientation = orientation
            )
        }
    }
}
