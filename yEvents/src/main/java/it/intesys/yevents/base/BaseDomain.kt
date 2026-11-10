package it.intesys.yevents.base

import java.io.Serializable

abstract class BaseDomain(private val value: String) : Serializable {

    val stringValue: String
        get() {
            return value
        }
}

