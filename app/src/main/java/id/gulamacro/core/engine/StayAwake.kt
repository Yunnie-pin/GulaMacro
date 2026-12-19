package id.gulamacro.core.engine

/** Keeps the processor awake for as long as at least one running macro needs it. */
class StayAwake(private val turnOn: () -> Unit, private val turnOff: () -> Unit) {
    private var holders = 0

    @Synchronized
    fun hold() {
        holders++
        turnOn()
    }

    @Synchronized
    fun release() {
        holders--
        if (holders == 0) turnOff()
    }
}
