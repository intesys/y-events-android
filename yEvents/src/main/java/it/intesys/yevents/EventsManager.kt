package it.intesys.yevents

import android.content.Context
import android.os.Looper
import it.intesys.yevents.connectivity.ConnectivityMonitor
import it.intesys.yevents.logsQueue.LogsQueue
import it.intesys.yevents.network.RetrofitEventSender
import java.io.Serializable
import java.util.concurrent.Executors

/**
 * Buffers events and flushes them when connectivity is available.
 *
 * The queue is drained on a single background thread. A call from the main thread
 * only schedules that work, so a blocking sender cannot hit `NetworkOnMainThreadException`
 * or freeze the UI. A call from any other thread waits until the drain finishes.
 * [sendEventClosure], [eventsQueueChangedClosure] and [connectionStatusChangedClosure]
 * may therefore run off the main thread: UI updates must be marshalled back explicitly.
 *
 * An event leaves the queue only after [sendEventClosure] returns. A failure keeps it
 * queued and stops the current drain; the next [logEvent] or connectivity change retries it.
 * The default closure throws, so an unset sender does not drop events.
 */
class EventsManager<T : Serializable>(private val applicationContext: Context) {
    val eventsQueue = LogsQueue<T>(applicationContext)
    var connectivityMonitor : ConnectivityMonitor? = null

    var sendEventClosure: (T) -> Unit = {
        throw IllegalStateException("sendEventClosure is not set")
    }
    var eventsQueueChangedClosure: (Int) -> Unit = { }
    var connectionStatusChangedClosure: (Boolean) -> Unit = { }

    // One thread so overlapping logEvent() and connectivity callbacks cannot send the same event twice.
    private val senderExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, SENDER_THREAD)
    }

    init {
        connectivityMonitor = ConnectivityMonitor(
            { update(isConnected = true) },
            { update(isConnected = false) }
        )
        connectivityMonitor?.start(applicationContext)
    }

    @Throws(Exception::class)
    fun pause() {
        try {
            connectivityMonitor?.stop(applicationContext)
        } catch (exception: Exception) {
            throw exception
        }

    }

    fun resume() {
        connectivityMonitor?.start(applicationContext)
    }

    fun checkConnection() {
        connectivityMonitor?.checkConnection(applicationContext)
    }

    fun update(isConnected: Boolean){
        if (isConnected){
            sendEvents()
        }
        connectionStatusChangedClosure(isConnected)
    }

    private fun sendEvents() {
        if (Thread.currentThread().name == SENDER_THREAD) {
            drainQueue()
            return
        }
        val pending = senderExecutor.submit { drainQueue() }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return
        }
        try {
            pending.get()
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private fun drainQueue() {
        while (!eventsQueue.isEmpty()) {
            val event = eventsQueue.peek() ?: break
            if (!eventsQueue.isFrontDelivered()) {
                try {
                    sendEventClosure(event)
                } catch (exception: Exception) {
                    // Delivery failed: keep the event queued for a later retry and stop draining.
                    break
                }
                try {
                    // Persist the hand-off before removal. A failed poll must not send this event again.
                    eventsQueue.markFrontDelivered()
                } catch (exception: Exception) {
                    break
                }
            }
            try {
                // Remove from persistent storage only after a successful send.
                eventsQueue.poll()
            } catch (exception: Exception) {
                break
            }
            eventsQueueChangedClosure(eventsQueue.size)
        }
    }

    /**
     * Appends [event] and, when the device is online, runs the usual drain.
     *
     * @return false when the event could not be stored. The queue is left unchanged.
     */
    fun logEvent(event: T): Boolean {
        val stored = eventsQueue.add(event)
        eventsQueueChangedClosure(eventsQueue.size)
        checkConnection()
        return stored
    }

    /**
     * Wires the embedded Retrofit sender as the transport: each dequeued event is
     * serialized to JSON and POSTed to [baseUrl] + [path].
     *
     * @param baseUrl backend base URL, must end with `/`.
     * @param path endpoint path relative to [baseUrl].
     */
    fun useRetrofitSender(baseUrl: String, path: String = "events") {
        val sender = RetrofitEventSender<T>(baseUrl, path)
        sendEventClosure = { event -> sender.send(event) }
    }

    private companion object {
        const val SENDER_THREAD = "yevents-sender"
    }

}
