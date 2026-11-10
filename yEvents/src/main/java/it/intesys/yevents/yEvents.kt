package it.intesys.yevents

import android.content.Context
import it.intesys.yevents.base.BaseEvent
import it.intesys.yevents.base.PropertiesWrapper

//this key may be used to send event type/event tags along event
const val kEventsTagsKey = "yevents_event_tags"
const val kEventsTypeKey = "yevents_event_type"

//this key may be  used to send library version along event
const val kLibraryVersion = "yevents_version"

/**
 * generic protocol to log events
 */
interface EventManagerProtocol {
    fun logEvent(context: Context, event: BaseEvent)
}

/**
 * generic protocol for a class responsible of providing properties
 */
interface PropertiesProviderProtocol {
    fun getProperties(context: Context): PropertiesWrapper
}