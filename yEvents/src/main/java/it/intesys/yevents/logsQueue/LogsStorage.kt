package it.intesys.yevents.logsQueue

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable

/**
 * FIFO persisted as chunk files of serialized lists.
 *
 * Every public operation runs under a process-wide lock, since all instances share the same
 * directory and are called both from the caller's thread and from connectivity callbacks.
 * Chunks that cannot be deserialized (e.g. an event class changed between app versions, or a
 * write interrupted by process death) or that are left empty are deleted when encountered, so
 * they can never block the queue.
 */
class LogsStorage<T : Serializable>(applicationContext: Context) {
    val context = applicationContext
    var numberOfElementsPerChunk = 10
    private val directoryName = "/logs"
    var maxNumOfChunks = 100

    //Return the list of chunk files on disk (pack of numberOfItemsPerChunk logs to send)
    private val chunksStored: MutableList<String>
    get() {
        val chunks = mutableListOf<String>()
        val directory = logsDirectory
        if (!directory.exists()) {
            directory.mkdir()
        }
        directory.walk().forEach {
            // skip temporary files of an in-progress or interrupted write
            if (it.isFile && it.name.toLongOrNull() != null) {
                chunks.add(it.name)
            }
        }
        val nameComparator = Comparator { str1: String, str2: String ->
            if (str1.toLong() > str2.toLong()) {
                return@Comparator 1
            } else if (str1.toLong() < str2.toLong()) {
                return@Comparator -1
            }
            else {
                return@Comparator 0
            }
        }
        chunks.sortWith(nameComparator)
        return chunks
    }

    val numberOfChunks: Int
    get() = synchronized(lock) {
        chunksStored.count()
    }

    private val timeStampString: String
    get() {
        return System.nanoTime().toString()
    }

    private val rearChunk: String
    get() {
        return chunksStored.maxOrNull() ?: timeStampString
    }

    private val rearChunkData: MutableList<T>
    get() {
        return readChunk(rearChunk)
    }

    val frontElement: T?
    get() = synchronized(lock) {
        frontChunk()?.second?.first()
    }

    private val logsDirectory: File
    get() {
        return File(context.noBackupFilesDir.toString() + directoryName)
    }

    val dataDescription: String
    get() = synchronized(lock) {
        var description = ""
        val stored = chunksStored
        stored.forEach {
            description += it + "\n"
            val chunk = readChunk(it)
            chunk.forEach { element ->
                description += "\t\t-> " + element.toString() + "\n"
            }
        }
        description
    }

    val dataDescriptionShort: String
    get() = synchronized(lock) {
        var description = ""
        val stored = chunksStored
        var position = 1
        stored.forEach {
            description += "chunk$position:"
            val chunk = readChunk(it)
            chunk.forEach { element ->
                description += element.toString() + "|"
            }
            position++
        }
        description
    }

    val isEmpty: Boolean
    get() = synchronized(lock) {
        frontChunk() == null
    }

    val size: Int
    get() = synchronized(lock) {
        var result = 0
        val stored = chunksStored
        stored.forEach {
            val chunk = readChunk(it)
            result += chunk.count()
        }
        result
    }

    //Return the first chunk holding at least one element, deleting empty or unreadable ones on the way
    private fun frontChunk(): Pair<String, MutableList<T>>? {
        chunksStored.forEach { name ->
            val chunk = readChunk(name)
            if (chunk.isNotEmpty()) {
                return Pair(name, chunk)
            }
            deleteChunk(name)
        }
        return null
    }

    //Remove and return front element, or null if the storage is empty
    fun pollFront(): T? = synchronized(lock) {
        val (name, chunk) = frontChunk() ?: return null
        // removeAt(0), not removeFirst(): with compileSdk 35+ removeFirst() binds to the
        // Java 21 List method, which is missing below API 35 (NoSuchMethodError)
        val element = chunk.removeAt(0)
        if (chunk.isEmpty()) {
            deleteChunk(name)
        } else {
            writeChunk(name, chunk)
        }
        deleteDeliveredMarker(name)
        element
    }

    /**
     * True when the current front event was already handed to the sender and the
     * following removal did not persist. A later drain must retry removal only.
     */
    fun isFrontDelivered(): Boolean = synchronized(lock) {
        val front = frontChunk() ?: return false
        deliveredMarker(front.first).exists()
    }

    @Throws(IOException::class)
    fun markFrontDelivered() {
        synchronized(lock) {
            val front = frontChunk() ?: return
            val marker = deliveredMarker(front.first)
            if (!marker.exists() && !marker.createNewFile()) {
                throw IOException("Unable to mark chunk ${front.first} as delivered")
            }
        }
    }

    //Remove front element
    @Throws(IOException::class)
    fun removeFrontElement() {
        synchronized(lock) {
            if (frontChunk() == null) throw NoSuchElementException("List is empty.")
            pollFront()
        }
    }

    //Return a file by name
    private fun getFile(name: String): File {
        return File(context.noBackupFilesDir.toString() + directoryName, name)
    }

    //Write a chunk to file; written to a temporary file and renamed, so a chunk is never left half-written
    @Throws(IOException::class)
    private fun writeChunk(name: String, chunk: MutableList<T>) {
        if (failNextChunkWrite) {
            failNextChunkWrite = false
            throw IOException("simulated chunk write failure")
        }
        val temporaryFile = getFile("$name.tmp")
        ObjectOutputStream(temporaryFile.outputStream()).use {
            it.writeObject(chunk)
        }
        if (!temporaryFile.renameTo(getFile(name))) {
            temporaryFile.delete()
            throw IOException("Unable to write chunk $name")
        }
    }

    //Delete a chunk to file
    private fun deleteChunk(name: String) {
        getFile(name).delete()
        deleteDeliveredMarker(name)
    }

    private fun deliveredMarker(chunkName: String): File {
        return getFile("$chunkName.delivered")
    }

    private fun deleteDeliveredMarker(chunkName: String) {
        deliveredMarker(chunkName).delete()
    }

    //Read a chunk from file; an unreadable chunk is deleted since its content cannot be recovered
    private fun readChunk(name: String): MutableList<T> {
        val file = getFile(name)
        if (!file.exists()) {
            return mutableListOf()
        }
        return try {
            ObjectInputStream(file.inputStream()).use {
                @Suppress("UNCHECKED_CAST")
                it.readObject() as? MutableList<T>
            } ?: mutableListOf()
        } catch (exception: Exception) {
            Log.w(TAG, "Discarding unreadable chunk $name", exception)
            deleteChunk(name)
            mutableListOf()
        }
    }

    //Append item in the last opened chunk (or a newly created)
    fun append(element: T): Boolean = synchronized(lock) {
        try {
            val chunk = rearChunkData
            val chunkName = rearChunk
            if (chunk.count() < numberOfElementsPerChunk) {
                chunk.add(element)
                writeChunk(chunkName, chunk)
            } else {
                if (chunksStored.count() >= maxNumOfChunks) {
                    chunksStored.minOrNull()?.let {
                        deleteChunk(it)
                    }
                }
                writeChunk(timeStampString, mutableListOf(element))
            }
            true
        } catch (exception: Exception){
            false
        }
    }

    fun append(elements: Collection<T>): Boolean = synchronized(lock) {
        try {
            elements.forEach {
                append(it)
            }
            true
        } catch (exception: Exception){
            false
        }
    }

    private fun deleteDirectory(directory: File) {
        directory.listFiles()?.let {
            for (file in it) {
                if (!file.isDirectory) {
                    file.delete()
                }
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            deleteDirectory(logsDirectory)
        }
    }

    fun contains(element: T): Boolean = synchronized(lock) {
        val stored = chunksStored
        stored.forEach { name ->
            val chunk = readChunk(name)
            chunk.forEach {
                if(it?.equals(element) == true)
                    return true
            }
        }
        false
    }

    fun containsAll(elements: Collection<T>): Boolean = synchronized(lock) {
        val elementsList = elements.toMutableList()
        val stored = chunksStored
        stored.forEach { name ->
            val chunk = readChunk(name)
            chunk.forEach {
                elementsList.remove(it)
            }
        }
        elementsList.isEmpty()
    }

    fun removeElement(element: T): Boolean = synchronized(lock) {
        val stored = chunksStored
        stored.forEach { name ->
            val chunk = readChunk(name)
            if (chunk.remove(element)) {
                if (chunk.isEmpty()) {
                    deleteChunk(name)
                } else {
                    writeChunk(name, chunk)
                }
                return true
            }
        }
        false
    }

    @Throws(IOException::class)
    fun removeElements(elements: Collection<T>): Boolean = synchronized(lock) {
        val elementsList = elements.toMutableList()
        val removedElements = mutableListOf<T>()
        val stored = chunksStored
        stored.forEach { name ->
            val chunk = readChunk(name)
            elementsList.forEach {
                if (chunk.remove(it)) {
                    removedElements.add(it)
                    if (chunk.isEmpty()) {
                        deleteChunk(name)
                    } else {
                        writeChunk(name, chunk)
                    }
                }
            }
            elementsList.removeAll(removedElements)
            removedElements.clear()
        }
        elementsList.isEmpty()
    }

    fun retainAll(elements: Collection<T>): MutableList<T> = synchronized(lock) {
        val elementsList = elements.toMutableList()
        val result = mutableListOf<T>()
        val stored = chunksStored
        stored.forEach { name ->
            val chunk = readChunk(name)
            chunk.forEach {
                result.add(it)
                elementsList.remove(it)
            }
        }
        result
    }

    // Instrumented tests set this so one chunk rewrite fails after a successful send.
    internal var failNextChunkWrite = false

    companion object {
        private const val TAG = "yEvents"

        // shared by all instances: they all read and write the same directory
        private val lock = Any()
    }
}
