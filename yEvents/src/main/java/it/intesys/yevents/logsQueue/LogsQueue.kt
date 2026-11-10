package it.intesys.yevents.logsQueue

import android.content.Context
import java.io.Serializable
import java.util.*
import kotlin.NoSuchElementException


class LogsQueue<T : Serializable>(applicationContext: Context) : Queue<T> {
    var logsStorage = LogsStorage<T>(applicationContext)

    override val size: Int
        get() = logsStorage.size

    override fun add(element: T): Boolean {
        return logsStorage.append(element)
    }

    override fun addAll(elements: Collection<T>): Boolean {
        return logsStorage.append(elements)
    }

    override fun clear() {
        logsStorage.clear()
    }

    override fun iterator(): MutableIterator<T> {
        TODO("Not yet implemented")
    }

    @Throws(NoSuchElementException::class)
    override fun remove(): T {
        return logsStorage.pollFront() ?: throw NoSuchElementException("List is empty.")
    }

    override fun contains(element: T): Boolean {
        return logsStorage.contains(element)
    }

    override fun containsAll(elements: Collection<T>): Boolean {
        return logsStorage.containsAll(elements)
    }

    override fun isEmpty(): Boolean {
        return logsStorage.isEmpty
    }

    override fun remove(element: T): Boolean {
        return logsStorage.removeElement(element)
    }

    override fun removeAll(elements: Collection<T>): Boolean {
        return logsStorage.removeElements(elements)
    }

    override fun retainAll(elements: Collection<T>): Boolean {
        TODO("Not yet implemented")
    }

    override fun offer(element: T): Boolean {
        return logsStorage.append(element)
    }

    override fun poll(): T? {
        return logsStorage.pollFront()
    }

    @Throws(NoSuchElementException::class)
    override fun element(): T {
        return logsStorage.frontElement ?: throw NoSuchElementException()
    }

    override fun peek(): T? {
        return logsStorage.frontElement
    }

    fun isFrontDelivered(): Boolean {
        return logsStorage.isFrontDelivered()
    }

    fun markFrontDelivered() {
        logsStorage.markFrontDelivered()
    }
}



