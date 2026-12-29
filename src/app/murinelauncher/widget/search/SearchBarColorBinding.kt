package app.murinelauncher.widget.search

/**
 * Owns the optional palette subscription for one attached search bar. Events are delivered
 * on the UI thread. Invalidating the generation before closing also drops a final event
 * delivered synchronously by a retiring subscription.
 */
internal class SearchBarColorBinding<C>(
    private val onColor: (C) -> Unit,
    private val onFallback: () -> Unit,
) {
    private var generation = 0L
    private var subscription: AutoCloseable? = null

    fun attach(observe: ((C) -> Unit) -> AutoCloseable?) {
        detach()
        val attached = generation
        val next = observe { color ->
            if (generation == attached) onColor(color)
        }
        // A synchronous first delivery may have detached the bar again.
        if (generation != attached) {
            next?.close()
            return
        }
        if (next == null) {
            generation++
            onFallback()
        } else subscription = next
    }

    fun detach() {
        generation++
        val retiring = subscription
        subscription = null
        retiring?.close()
    }
}
