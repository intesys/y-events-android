package it.intesys.yevents

import android.app.Application
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import it.intesys.yevents.logsQueue.LogsQueue

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*
import java.lang.Exception

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class QueueTests {

    @Test
    fun testQueueAdd() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.clear()
        queue.add("test")
        val description = queue.logsStorage.dataDescriptionShort
        assertEquals("chunk1:test|", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testQueueAddTwice() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.clear()
        queue.add("test")
        queue.add("test2")
        assertEquals("chunk1:test|test2|", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testQueueAddOnFullQueue() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.maxNumOfChunks = 2
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.clear()
        queue.add("test1")
        queue.add("test2")
        queue.add("test3")
        queue.add("test4")
        queue.add("test5")
        queue.add("test6")
        assertEquals(
            "chunk1:test3|test4|chunk2:test5|test6|",
            queue.logsStorage.dataDescriptionShort
        )
        queue.logsStorage.clear()
    }

    @Test
    fun testQueueAddAll() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.clear()
        queue.addAll(listOf("test1", "test2", "test3"))
        assertEquals("chunk1:test1|test2|test3|", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testQueueAddAllFullQueue() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.maxNumOfChunks = 2
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.clear()
        queue.addAll(listOf("test1", "test2", "test3"))
        queue.addAll(listOf("test4", "test5", "test6"))
        assertEquals(
            "chunk1:test3|test4|chunk2:test5|test6|",
            queue.logsStorage.dataDescriptionShort
        )
        queue.logsStorage.clear()
    }

    @Test
    fun testQueueChunks() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertEquals(
            "chunk1:test1|test2|chunk2:test3|test4|chunk3:test5|test6|chunk4:test7|test8|chunk5:test9|test10|chunk6:test11|test12|",
            queue.logsStorage.dataDescriptionShort
        )
        queue.logsStorage.clear()
    }

    @Test
    fun testClear() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        queue.logsStorage.clear()
        assertEquals("", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testRemove() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        var removed = queue.remove()
        assertEquals("test1", removed)
        assertEquals(
            "chunk1:test2|chunk2:test3|test4|chunk3:test5|test6|chunk4:test7|test8|chunk5:test9|test10|chunk6:test11|test12|",
            queue.logsStorage.dataDescriptionShort
        )
        removed = queue.remove()
        assertEquals("test2", removed)
        assertEquals(
            "chunk1:test3|test4|chunk2:test5|test6|chunk3:test7|test8|chunk4:test9|test10|chunk5:test11|test12|",
            queue.logsStorage.dataDescriptionShort
        )
        removed = queue.remove()
        assertEquals("test3", removed)
        removed = queue.remove()
        assertEquals("test4", removed)
        removed = queue.remove()
        assertEquals("test5", removed)
        removed = queue.remove()
        assertEquals("test6", removed)
        assertEquals(
            "chunk1:test7|test8|chunk2:test9|test10|chunk3:test11|test12|",
            queue.logsStorage.dataDescriptionShort
        )
        queue.logsStorage.clear()
    }

    @Test
    fun testRemoveOnEmpty() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.clear()
        try {
            queue.remove()
        } catch (exception: Exception) {
            assertEquals("List is empty.", exception.message)
        }

        assertEquals("", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testSize() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()

        assertEquals(0, queue.size)

        for (i in 1..12) {
            queue.add("test$i")
        }

        assertEquals(12, queue.size)

        queue.add("test13")
        queue.add("test14")
        queue.add("test15")

        assertEquals(15, queue.size)
        queue.logsStorage.clear()
    }

    @Test
    fun testContains() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertTrue(queue.contains("test9"))
        assertFalse(queue.contains("test13"))
        queue.logsStorage.clear()
    }

    @Test
    fun testContainsAll() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertTrue(queue.containsAll(mutableListOf("test7", "test8", "test9")))
        assertFalse(queue.containsAll(mutableListOf("test7", "test8", "test13")))
        queue.logsStorage.clear()
    }

    @Test
    fun testIsEmpty() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertTrue(queue.containsAll(mutableListOf("test7", "test8", "test9")))
        assertFalse(queue.containsAll(mutableListOf("test7", "test8", "test13")))
        queue.logsStorage.clear()
    }

    @Test
    fun testRemoveElement() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertTrue(queue.remove("test7"))
        assertEquals("chunk1:test1|test2|chunk2:test3|test4|chunk3:test5|test6|chunk4:test8|chunk5:test9|test10|chunk6:test11|test12|", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testRemoveInvalidElement() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        val result = queue.remove("test13")
        assertFalse(result)
        assertEquals("chunk1:test1|test2|chunk2:test3|test4|chunk3:test5|test6|chunk4:test7|test8|chunk5:test9|test10|chunk6:test11|test12|", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testRemoveAllElement() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        val result = queue.removeAll(mutableListOf("test5", "test6", "test7"))
        assertTrue(result)
        assertEquals("chunk1:test1|test2|chunk2:test3|test4|chunk3:test8|chunk4:test9|test10|chunk5:test11|test12|", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testOffer() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        assertTrue(queue.offer("test1"))
        assertTrue(queue.offer("test2"))
        assertTrue(queue.offer("test3"))
        assertTrue(queue.offer("test4"))
        assertTrue(queue.offer("test5"))
        assertEquals("chunk1:test1|test2|chunk2:test3|test4|chunk3:test5|", queue.logsStorage.dataDescriptionShort)
        queue.logsStorage.clear()
    }

    @Test
    fun testPoll() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertEquals("test1", queue.poll())
        assertEquals(
            "chunk1:test2|chunk2:test3|test4|chunk3:test5|test6|chunk4:test7|test8|chunk5:test9|test10|chunk6:test11|test12|",
            queue.logsStorage.dataDescriptionShort
        )
        assertEquals("test2", queue.poll())
        assertEquals(
            "chunk1:test3|test4|chunk2:test5|test6|chunk3:test7|test8|chunk4:test9|test10|chunk5:test11|test12|",
            queue.logsStorage.dataDescriptionShort
        )
        queue.logsStorage.clear()
    }

    @Test
    fun testPollEmpty() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        assertNull(queue.poll())
        queue.logsStorage.clear()
    }

    @Test
    fun testElement() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertEquals("test1", queue.element())
        assertEquals("test1", queue.element())
        assertEquals("test1", queue.element())
        queue.logsStorage.clear()
    }

    @Test
    fun testElementEmpty() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        try {
            queue.element()
        } catch (exception: Exception) {
            assertTrue(exception is NoSuchElementException)
        }
        queue.logsStorage.clear()
    }

    @Test
    fun testPeek() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        for (i in 1..12) {
            queue.add("test$i")
        }
        assertEquals("test1", queue.element())
        assertEquals("test1", queue.element())
        assertEquals("test1", queue.element())
        queue.logsStorage.clear()
    }

    @Test
    fun testPeekEmpty() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val queue = LogsQueue<String>(appContext)
        queue.logsStorage.numberOfElementsPerChunk = 2
        queue.logsStorage.maxNumOfChunks = 10
        queue.logsStorage.clear()
        assertNull(queue.peek())
        queue.logsStorage.clear()
    }

}