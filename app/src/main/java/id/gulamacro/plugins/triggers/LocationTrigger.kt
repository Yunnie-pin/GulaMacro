package id.gulamacro.plugins.triggers

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import id.gulamacro.core.plugin.requireInt
import id.gulamacro.core.plugin.requirePlace
import id.gulamacro.plugins.frugalProvider

/**
 * Params: place ("latitude,longitude"), radius in metres (100-1000), state ("enter"/"exit").
 *
 * Asks for balanced-power updates (accurate to about a block) instead of using LocationManager.addProximityAlert, which Android may delay by up to
 * half an hour and which reports "enter" again every time it is registered.
 */
class LocationTrigger(private val context: Context) : TriggerProvider {
    override val type = "location"
    override val needsForegroundService = true

    private val locationManager = context.getSystemService(LocationManager::class.java)
    private var listener: LocationListenerCompat? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        val provider = locationManager.frugalProvider() ?: return
        val areas = configs.mapNotNull { config ->
            try {
                Triple(config, config.params.requirePlace("place"), AreaCrossing(config.params.requireInt("radius", RADIUS)))
            } catch (e: IllegalArgumentException) {
                null
            }
        }
        val newListener = LocationListenerCompat { location ->
            areas.forEach { (config, place, crossing) ->
                val distance = FloatArray(1)
                Location.distanceBetween(location.latitude, location.longitude, place.latitude, place.longitude, distance)
                val state = crossing.update(distance[0], location.accuracy) ?: return@forEach
                if (config.params["state"] == state) onFire(config, mapOf("state" to state))
            }
        }
        val request = LocationRequestCompat.Builder(INTERVAL_MILLIS)
            .setQuality(LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY)
            .build()
        try {
            LocationManagerCompat.requestLocationUpdates(
                locationManager,
                provider,
                request,
                newListener,
                context.mainLooper,
            )
            listener = newListener
        } catch (e: SecurityException) {
            // Not granted yet: the Permissions screen asks for it, and Automation restarts the trigger afterwards.
        }
    }

    @SuppressLint("MissingPermission") // There is only a listener to remove when the permission was granted.
    @Synchronized
    override fun stop() {
        listener?.let { LocationManagerCompat.removeUpdates(locationManager, it) }
        listener = null
    }

    companion object {
        val RADIUS = 100..1000
        private const val INTERVAL_MILLIS = 3 * 60 * 1000L
    }
}

/** Turns distances to a place into "enter"/"exit"; the first clear reading is a baseline. */
class AreaCrossing(private val radius: Int) {
    private var inside: Boolean? = null

    /** [accuracy] is the possible error of the reading in metres; unclear readings change nothing. */
    fun update(distance: Float, accuracy: Float): String? {
        val before = inside
        val now = when {
            distance <= radius && accuracy <= radius -> true
            distance - accuracy > radius -> false
            else -> return null
        }
        inside = now
        return if (before == null || before == now) null else if (now) "enter" else "exit"
    }
}
