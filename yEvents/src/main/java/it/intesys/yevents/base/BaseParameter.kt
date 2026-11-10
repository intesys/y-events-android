package it.intesys.yevents.base

import java.io.Serializable

sealed class BaseParameter(val parameterKey: kotlin.String, val parameterValue: Any?): Serializable {

    abstract val parameterStringValue: kotlin.String?

    class String(key: kotlin.String, val value: kotlin.String?) : BaseParameter(key, value) {

        override val parameterStringValue: kotlin.String?
            get() = value
    }

    class DomainValue(key: kotlin.String, val value: BaseDomain?) : BaseParameter(key, value) {

        override val parameterStringValue: kotlin.String?
            get() = value?.stringValue
    }

    class ObjectValue(key: kotlin.String, val value: Array<BaseObject>?) : BaseParameter(key, value) {
        override val parameterStringValue: kotlin.String?
            get() = null
    }
}