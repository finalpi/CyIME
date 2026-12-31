package com.kingzcheung.xime.rime

import java.util.concurrent.CopyOnWriteArraySet

/**
 * Fork T9 optimization: event-driven wakeup bridge from C++ AsyncScorer to [T9InputController],
 * eliminating 16..100 ms polling tail latency once background sentence reranking finishes.
 */
internal object ForkT9Wakeup {
    private val listeners = CopyOnWriteArraySet<() -> Unit>()

    fun register(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun unregister(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun notifyReady() {
        for (listener in listeners) {
            runCatching { listener() }
        }
    }
}
