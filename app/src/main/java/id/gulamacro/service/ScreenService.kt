package id.gulamacro.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager.NameNotFoundException
import android.view.accessibility.AccessibilityEvent
import id.gulamacro.GulaApp

/** Tells the "app_opened" trigger which app is in front and lets actions control the screen. Bound once the user allows it. */
class ScreenService : AccessibilityService() {

    private val graph get() = (application as GulaApp).graph

    override fun onServiceConnected() {
        graph.appOpenedTrigger.reset(rootInActiveWindow?.packageName?.toString())
        graph.screenService = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        val className = event.className?.toString() ?: return
        if (isActivity(ComponentName(packageName, className))) graph.appOpenedTrigger.onFront(packageName)
    }

    // The keyboard, dialogs and the notification shade report windows too, but only an app's own screen is an activity.
    private fun isActivity(component: ComponentName) = try {
        packageManager.getActivityInfo(component, 0)
        true
    } catch (_: NameNotFoundException) {
        false
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        graph.screenService = null
        graph.appOpenedTrigger.reset(null)
        return super.onUnbind(intent)
    }
}
