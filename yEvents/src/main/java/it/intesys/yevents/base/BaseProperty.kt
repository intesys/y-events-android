package it.intesys.yevents.base

import java.io.Serializable

interface BaseProperty: Serializable {
    val stringName: String
}

interface PropertiesWrapper {

    fun toMap(): Map<String, String>

}

