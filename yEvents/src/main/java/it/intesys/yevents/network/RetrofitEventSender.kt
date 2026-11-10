package it.intesys.yevents.network

import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

/**
 * Embedded Retrofit-based event sender.
 *
 * Serializes an event of type [T] to JSON and delivers it with an HTTP POST.
 * This replaces the previously-required private network library: consumers can
 * either wire it manually or via [it.intesys.yevents.EventsManager.useRetrofitSender].
 *
 * @param baseUrl base URL of the backend, must end with `/`.
 * @param path endpoint path, resolved relative to [baseUrl].
 * @param gson serializer used for the request body.
 */
class RetrofitEventSender<T>(
    baseUrl: String,
    private val path: String = "events",
    private val gson: Gson = Gson()
) {

    private val api: EventsApiService = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(EventsApiService::class.java)

    /**
     * Serializes [event] as JSON and POSTs it. Blocking call — invoke off the main thread.
     *
     * @throws IOException on transport failure or a non-2xx response.
     */
    @Throws(IOException::class)
    fun send(event: T) {
        val json = gson.toJson(event)
        val body = json.toRequestBody(JSON_MEDIA_TYPE)
        val response = api.sendEvent(path, body).execute()
        if (!response.isSuccessful) {
            throw IOException("Event send failed with HTTP ${response.code()}")
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
