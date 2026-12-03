package com.example.system

import android.app.Activity
import android.content.Context
import android.os.Build
import android.view.Display
import android.view.WindowManager

object DisplayRefreshHelper {

    fun applyTargetFps(activity: Activity, targetFps: Int): Int {
        val window = activity.window ?: return targetFps
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            (activity.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
        } ?: return targetFps

        val modes = display.supportedModes
        val selectedMode: Display.Mode? = if (modes.isNotEmpty()) {
            // Pick mode matching current resolution width/height closest to targetFps
            val current = display.mode
            val sameRes = modes.filter {
                it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
            }.ifEmpty { modes.toList() }

            sameRes.minByOrNull { mode ->
                kotlin.math.abs(mode.refreshRate - targetFps.toFloat())
            }
        } else {
            null
        }

        val params = window.attributes
        if (selectedMode != null) {
            params.preferredDisplayModeId = selectedMode.modeId
            params.preferredRefreshRate = selectedMode.refreshRate
        } else {
            params.preferredRefreshRate = targetFps.toFloat()
        }
        window.attributes = params
        return selectedMode?.refreshRate?.toInt() ?: targetFps
    }

    fun getMaxSupportedRefreshRate(activity: Activity): Int {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            (activity.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
        } ?: return 60
        return display.supportedModes.maxOfOrNull { it.refreshRate.toInt() } ?: 60
    }
}
