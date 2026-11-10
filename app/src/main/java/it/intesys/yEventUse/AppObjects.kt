package it.intesys.yEventUse

import it.intesys.yevents.base.BaseObject
import it.intesys.yevents.base.BaseParameter

sealed class ApplicationObjects(objectProperties: Array<out BaseParameter>) : BaseObject(
    objectProperties
) {

    class select_item_item(
        item_id: String,
        item_name: String,
        master_group: MasterGroup
    ) : ApplicationObjects(
        objectProperties = arrayOf(
            BaseParameter.String(
                "item_id",
                item_id
            ),
            BaseParameter.String(
                "item_name",
                item_name
            ),
            BaseParameter.DomainValue(
                "item_list_id",
                master_group
            )
        )
    )

}

