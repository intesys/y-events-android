package it.intesys.yEventUse

import it.intesys.yevents.base.BaseEvent
import it.intesys.yevents.base.BaseObject
import it.intesys.yevents.base.BaseParameter

sealed class ApplicationEvents(
    vararg parameters: BaseParameter,
    type: Type,
    eventTags: List<String>
) :
    BaseEvent(parameters, type, eventTags) {


    object NoParameter : ApplicationEvents(
        type = Type.error,
        eventTags = listOf("a", "b", "c")
    )

    class OneParameterNoDomain(domain: String?) : ApplicationEvents(
        BaseParameter.String(
            key = "domain",
            value = domain
        ),
        type = Type.error,
        eventTags = listOf("a", "b", "c")
    )

    @Suppress("UNCHECKED_CAST")
    class select_item(master_group: MasterGroup?, items: Array<ApplicationObjects.select_item_item>?) : ApplicationEvents(
        BaseParameter.DomainValue(
            key = "master_group",
            value = master_group
        ),
        BaseParameter.ObjectValue(
            key = "items",
            value = items as Array<BaseObject>
        ),
        type = Type.event,
        eventTags = listOf()
    )

}
