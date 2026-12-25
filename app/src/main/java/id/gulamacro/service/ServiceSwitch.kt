package id.gulamacro.service

/**
 * Turns a foreground service on and off. Android crashes the app when such a service is stopped between its start and
 * the moment it shows its notification, so a stop waits for [onForeground].
 *
 * [stop] gets the id of the newest start that was delivered, and must do nothing when a newer one is on its way.
 */
class ServiceSwitch(private val start: () -> Unit, private val stop: (startId: Int) -> Unit) {
    private var isWanted = false
    private var deliveredId: Int? = null

    @Synchronized
    fun set(running: Boolean) {
        isWanted = running
        if (running) start() else deliveredId?.let(stop)
    }

    @Synchronized
    fun onForeground(startId: Int) {
        deliveredId = startId
        if (!isWanted) stop(startId)
    }

    @Synchronized
    fun onDestroyed() {
        deliveredId = null
    }
}
