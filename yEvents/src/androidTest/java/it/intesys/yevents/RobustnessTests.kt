package it.intesys.yevents

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import it.intesys.yevents.logsQueue.LogsQueue
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.io.ObjectOutputStream
import java.io.Serializable
import java.util.Collections
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread

@RunWith(AndroidJUnit4::class)
class RobustnessTests {

    private val appContext: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val logsDirectory = File(appContext.noBackupFilesDir, "logs")

    @Before
    fun setUp() {
        LogsQueue<String>(appContext).clear()
    }

    @After
    fun tearDown() {
        LogsQueue<String>(appContext).clear()
    }

    // EventsManager with the real monitor stopped and replaced by the fake one, starting offline
    private fun offlineEventsManager(sent: MutableList<String>): EventsManager<String> {
        val eventsManager = EventsManager<String>(appContext)
        eventsManager.connectivityMonitor?.stop(appContext)
        eventsManager.connectivityMonitor = ConnectivityMonitorTest(
            { eventsManager.update(isConnected = true) },
            { eventsManager.update(isConnected = false) }
        )
        eventsManager.sendEventClosure = { sent.add(it) }
        return eventsManager
    }

    private fun writeCorruptedChunk(name: String) {
        logsDirectory.mkdirs()
        File(logsDirectory, name).writeBytes(byteArrayOf(0x00, 0x13, 0x37))
    }

    @Test(timeout = 10_000)
    fun testCorruptedChunkDoesNotBlockFlush() {
        val sent = Collections.synchronizedList(mutableListOf<String>())
        val eventsManager = offlineEventsManager(sent)
        eventsManager.logEvent("test1")
        // older than any chunk written by append, so it is the front of the queue
        writeCorruptedChunk("1")

        eventsManager.update(isConnected = true)

        assertEquals(listOf("test1"), sent)
        assertTrue(eventsManager.eventsQueue.isEmpty())
        assertEquals(0, logsDirectory.listFiles()?.size ?: 0)
    }

    @Test(timeout = 10_000)
    fun testEmptyChunkDoesNotBlockFlush() {
        val sent = Collections.synchronizedList(mutableListOf<String>())
        val eventsManager = offlineEventsManager(sent)
        eventsManager.logEvent("test1")
        eventsManager.eventsQueue.remove("test1")

        assertTrue(eventsManager.eventsQueue.isEmpty())
        eventsManager.update(isConnected = true)
        assertEquals(emptyList<String>(), sent)
    }

    @Test(timeout = 10_000)
    fun testQueueSkipsCorruptedChunk() {
        val queue = LogsQueue<String>(appContext)
        writeCorruptedChunk("1")
        queue.add("test1")
        queue.add("test2")

        assertEquals(2, queue.size)
        assertEquals("test1", queue.poll())
        assertEquals("test2", queue.poll())
        assertEquals(null, queue.poll())
    }

    @Test(timeout = 60_000)
    fun testConcurrentFlushesSendEachEventOnce() {
        val sent = Collections.synchronizedList(mutableListOf<String>())
        val eventsManager = offlineEventsManager(sent)
        val expected = (1..60).map { "test$it" }
        expected.forEach { eventsManager.logEvent(it) }

        val start = CountDownLatch(1)
        val flushers = (1..4).map {
            thread {
                start.await()
                eventsManager.update(isConnected = true)
            }
        }
        start.countDown()
        flushers.forEach { it.join() }

        assertEquals(expected, sent.toList())
        assertTrue(eventsManager.eventsQueue.isEmpty())
    }

    @Test(timeout = 60_000)
    fun testLogDuringFlushSendsEachEventOnce() {
        val sent = Collections.synchronizedList(mutableListOf<String>())
        val eventsManager = offlineEventsManager(sent)
        (eventsManager.connectivityMonitor as ConnectivityMonitorTest).isOn = true
        val expected = (1..60).map { "test$it" }

        val start = CountDownLatch(1)
        val logger = thread {
            start.await()
            expected.forEach { eventsManager.logEvent(it) }
        }
        val flusher = thread {
            start.await()
            repeat(30) { eventsManager.update(isConnected = true) }
        }
        start.countDown()
        logger.join()
        flusher.join()

        assertEquals(expected, sent.toList())
        assertTrue(eventsManager.eventsQueue.isEmpty())
    }

    @Test(timeout = 10_000)
    fun testUnsetSenderKeepsTheEventQueued() {
        val eventsManager = EventsManager<String>(appContext)
        eventsManager.connectivityMonitor?.stop(appContext)
        eventsManager.connectivityMonitor = ConnectivityMonitorTest(
            { eventsManager.update(isConnected = true) },
            { eventsManager.update(isConnected = false) }
        )
        (eventsManager.connectivityMonitor as ConnectivityMonitorTest).isOn = true

        assertTrue(eventsManager.logEvent("kept"))

        assertEquals(1, eventsManager.eventsQueue.size)
        assertEquals("kept", eventsManager.eventsQueue.peek())
    }

    @Test(timeout = 10_000)
    fun testLogEventReturnsFalseWhenTheEventCannotBeStored() {
        val eventsManager = EventsManager<UnwritableEvent>(appContext)
        eventsManager.connectivityMonitor?.stop(appContext)
        eventsManager.connectivityMonitor = ConnectivityMonitorTest(
            { eventsManager.update(isConnected = true) },
            { eventsManager.update(isConnected = false) }
        )

        assertFalse(eventsManager.logEvent(UnwritableEvent()))
        assertTrue(eventsManager.eventsQueue.isEmpty())
    }

    @Test(timeout = 10_000)
    fun testFailedRemovalDoesNotResendTheEvent() {
        val sent = Collections.synchronizedList(mutableListOf<String>())
        val eventsManager = offlineEventsManager(sent)
        assertTrue(eventsManager.logEvent("a"))
        assertTrue(eventsManager.logEvent("b"))
        eventsManager.eventsQueue.logsStorage.failNextChunkWrite = true
        (eventsManager.connectivityMonitor as ConnectivityMonitorTest).isOn = true

        eventsManager.update(isConnected = true)

        assertEquals(listOf("a"), sent.toList())
        assertEquals(2, eventsManager.eventsQueue.size)

        eventsManager.update(isConnected = true)

        assertEquals(listOf("a", "b"), sent.toList())
        assertTrue(eventsManager.eventsQueue.isEmpty())
    }
}

private class UnwritableEvent : Serializable {
    @Suppress("UNUSED_PARAMETER")
    @Throws(IOException::class)
    private fun writeObject(output: ObjectOutputStream) {
        throw IOException("unwritable")
    }
}
