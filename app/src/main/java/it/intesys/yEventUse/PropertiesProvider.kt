package it.intesys.yEventUse

import android.content.Context
import it.intesys.yevents.PropertiesProviderProtocol
import it.intesys.yevents.base.PropertiesWrapper

object PropertiesProvider : PropertiesProviderProtocol {

    override fun getProperties(context: Context): PropertiesWrapper {

        return AppPropertiesWrapper(
            environment = Environment.MOCK,
            os = "android",
            connectionType = ConnectionType.Mobile3g
        )
    }
}


