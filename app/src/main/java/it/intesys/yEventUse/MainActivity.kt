package it.intesys.yEventUse

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.appbar.MaterialToolbar
import it.intesys.yevents.EventsManager

class MainActivity : AppCompatActivity() {

    var eventManager: EventsManager<ApplicationEvents>? = null

    var isConnected: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        // Edge-to-edge is enforced when targeting API 35+: draw behind the system bars and pad via insets
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = insets.left, right = insets.right, bottom = insets.bottom)
            toolbar.updatePadding(top = insets.top)
            WindowInsetsCompat.CONSUMED
        }

        val logEventButton = findViewById<Button>(R.id.logEvent1)
        val button = findViewById<Button>(R.id.switchConnection)

        logEventButton.setOnClickListener {
            eventManager?.logEvent(ApplicationEvents.OneParameterNoDomain("test"))

            val itemItem = ApplicationObjects.select_item_item(
                item_id = "mio id",
                item_name = "mio name",
                master_group = MasterGroup.Activity
            )


            val event = ApplicationEvents.select_item(
                master_group = MasterGroup.Activity,
                items = arrayOf(itemItem)
            )

            eventManager?.logEvent(
                event
            )
        }

        button.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                startActivityForResult(panelIntent, 0)
            } else {
                (applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager)?.apply {
                    @Suppress("DEPRECATION")
                    isWifiEnabled = !isConnected
                }
            }
        }

        eventManager = EventsManager(applicationContext)

        // Default demo transport: just log. See below for the embedded Retrofit sender.
        eventManager?.sendEventClosure = { _ ->
            println("1 event sent....")
        }

        // To deliver events over HTTP, use the library's embedded Retrofit sender instead:
        // eventManager?.useRetrofitSender(baseUrl = "https://your-backend.example/", path = "events")

        // Queue changes may arrive on a background thread — marshal UI updates to the main thread.
        eventManager?.eventsQueueChangedClosure = {
            runOnUiThread {
                findViewById<TextView>(R.id.number).text = it.toString()
            }
        }

        eventManager?.connectionStatusChangedClosure =  {
            update(it)
        }

        eventManager?.checkConnection()
    }

    override fun onPause() {
        super.onPause()
        try {
            eventManager?.pause()
        } catch (exception: Exception){
            Log.d("EventsManager", exception.message ?: "Unknown error unregistering connection monitor")
        }

    }

    override fun onResume() {
        super.onResume()
        eventManager?.resume()
    }

    @SuppressLint("SetTextI18n")
    private fun update(isConnected: Boolean){
        this.isConnected = isConnected

        val button = findViewById<Button>(R.id.switchConnection)

        runOnUiThread {
            findViewById<TextView>(R.id.info).text = if (isConnected) {
                "(•̀ᴗ•́)و ̑̑\n\nThe device is connected!"
            } else {
                "(﹡︠﹏ु﹡︡)\n\nThe device is not connected!"
            }

            if (isConnected) {
                button.text = "DISCONNECT"
            } else {
                button.text = "CONNECT"
            }
        }
    }
}