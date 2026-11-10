package it.intesys.yevents.base

import java.io.Serializable

abstract class BaseEvent(
    val eventParameters: Array<out BaseParameter>,
    val type: Type,
    val tags: List<String>
): Serializable {
    val name: String = this.javaClass.simpleName

    enum class Type {
        error,
        event
    }
}

