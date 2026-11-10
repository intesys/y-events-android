package it.intesys.yevents

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import it.intesys.yevents.connectivity.ConnectivityMonitor

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*
import java.lang.Thread.sleep

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */

class ConnectivityMonitorTest(onConnectionAvailable: () -> Unit, onConnectionLost: () -> Unit) : ConnectivityMonitor(
    onConnectionAvailable,
    onConnectionLost
) {
    var isOn = false

    override fun isConnected(context: Context): Boolean {
        return isOn
    }

    override fun start(context: Context) {
    }

    override fun stop(context: Context) {
    }

    fun changeConnectionState(context: Context, state: Boolean) {
        isOn = state
        checkConnection(context)
        sleep(100)
    }
}

@RunWith(AndroidJUnit4::class)
class EventsManagerTests {

    @Test
    fun testFromConnectedToDisconnected() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val eventsManager = EventsManager<String>(appContext)
        eventsManager.connectivityMonitor = ConnectivityMonitorTest(
            { eventsManager.update(isConnected = true) },
            { eventsManager.update(isConnected = false) }
        )
        val eventsSent = mutableListOf<String>()
        eventsManager.sendEventClosure = { event ->
            eventsSent.add(event)
            print("1 event sent")
        }
        (eventsManager.connectivityMonitor as? ConnectivityMonitorTest)?.changeConnectionState(appContext, true)
        eventsManager.eventsQueue.logsStorage.maxNumOfChunks = 2
        eventsManager.eventsQueue.logsStorage.numberOfElementsPerChunk = 2
        //connection is on so it is sent immediately
        eventsManager.logEvent("test1")
        assertEquals("", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test2")
        assertEquals("", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test3")
        assertEquals("", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test4")
        assertEquals("", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        (eventsManager.connectivityMonitor as? ConnectivityMonitorTest)?.changeConnectionState(appContext,false)
        assertEquals("", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        //connection is off so the messages queues
        eventsManager.logEvent("test5")
        assertEquals("chunk1:test5|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test6")
        assertEquals("chunk1:test5|test6|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test7")
        assertEquals("chunk1:test5|test6|chunk2:test7|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test8")
        assertEquals("chunk1:test5|test6|chunk2:test7|test8|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        (eventsManager.connectivityMonitor as? ConnectivityMonitorTest)?.changeConnectionState(appContext,true)
        //connection is on so messages are sent
        assertEquals("", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        assertEquals(arrayListOf("test1", "test2", "test3", "test4", "test5", "test6", "test7", "test8"), eventsSent)
        eventsManager.eventsQueue.clear()
    }

    @Test
    fun testFromDisconnectedToConnected() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val eventsManager = EventsManager<String>(appContext)
        eventsManager.connectivityMonitor = ConnectivityMonitorTest(
            { eventsManager.update(isConnected = true) },
            { eventsManager.update(isConnected = false) }
        )
        val eventsSent = mutableListOf<String>()
        eventsManager.sendEventClosure = { event ->
            eventsSent.add(event)
            print("1 event sent")
        }
        (eventsManager.connectivityMonitor as? ConnectivityMonitorTest)?.changeConnectionState(appContext, false)
        eventsManager.eventsQueue.logsStorage.maxNumOfChunks = 2
        eventsManager.eventsQueue.logsStorage.numberOfElementsPerChunk = 2

        eventsManager.logEvent("test1")
        assertEquals("chunk1:test1|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test2")
        assertEquals("chunk1:test1|test2|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test3")
        assertEquals("chunk1:test1|test2|chunk2:test3|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        eventsManager.logEvent("test4")
        assertEquals("chunk1:test1|test2|chunk2:test3|test4|", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        (eventsManager.connectivityMonitor as? ConnectivityMonitorTest)?.changeConnectionState(appContext,true)
        assertEquals("", eventsManager.eventsQueue.logsStorage.dataDescriptionShort)
        assertEquals(arrayListOf("test1", "test2", "test3", "test4"), eventsSent)
        eventsManager.eventsQueue.clear()
    }
}