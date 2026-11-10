package it.intesys.yEventUse

import it.intesys.yevents.base.BaseProperty
import it.intesys.yevents.base.PropertiesWrapper

enum class Property(val propertyName: String) : BaseProperty {

    ENVIRONMENT("environment"),
    OS("os"),
    CONNECTION_TYPE("connection.type");

    override val stringName: String
        get() = propertyName
}

class AppPropertiesWrapper(
    private val environment: Environment?,
    private val os: String?,
    private val connectionType: ConnectionType?
) : PropertiesWrapper {

    override fun toMap(): Map<String, String> {

        val result = mutableMapOf<String, String>()

        result[Property.ENVIRONMENT.stringName] = environment?.stringValue ?: ""
        result[Property.OS.stringName] = os ?: ""
        result[Property.CONNECTION_TYPE.stringName] = connectionType?.stringValue ?: ""

        return result
    }
}