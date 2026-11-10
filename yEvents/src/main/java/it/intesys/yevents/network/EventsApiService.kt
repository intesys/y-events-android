package it.intesys.yevents.network

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url

/**
 * Retrofit endpoint used by [RetrofitEventSender] to deliver events.
 *
 * The path is passed per-call via [Url] so the same service instance can post
 * to any endpoint relative to the configured base URL.
 */
interface EventsApiService {

    @POST
    fun sendEvent(@Url path: String, @Body body: RequestBody): Call<ResponseBody>
}
