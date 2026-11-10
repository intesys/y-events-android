package it.intesys.yevents.base

import java.io.Serializable

abstract class BaseObject(
    val objectProperties: Array<out BaseParameter>
): Serializable {
    val name: String = this.javaClass.simpleName
}

