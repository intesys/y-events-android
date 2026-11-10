package it.intesys.yEventUse

import it.intesys.yevents.base.BaseDomain


sealed class Environment(domainValue: String) : BaseDomain(domainValue) {
    object MOCK : Environment("mock")
    object STAGING : Environment("staging")
    object TEST : Environment("test")
}

sealed class ConnectionType(domainValue: String) : BaseDomain(domainValue) {
    object Wifi : ConnectionType("wi-fi")
    object Mobile3g : ConnectionType("3G")
}

sealed class DeviceType(domainValue: String) : BaseDomain(domainValue) {
    object Phone : DeviceType("smartphone")
    object Tablet : DeviceType("tablet")
}

sealed class MasterGroup(domainValue: String) : BaseDomain(domainValue) {
    object Activity : MasterGroup("Activity")
    object Community : MasterGroup("Community")
}