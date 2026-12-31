package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenErApiResponse(
    @Json(name = "result") val result: String? = null,
    @Json(name = "time_last_update_unix") val timeLastUpdateUnix: Long? = null,
    @Json(name = "base_code") val baseCode: String? = null,
    @Json(name = "rates") val rates: Map<String, Double>? = null
)

@JsonClass(generateAdapter = true)
data class FrankfurterResponse(
    @Json(name = "base") val base: String? = null,
    @Json(name = "date") val date: String? = null,
    @Json(name = "rates") val rates: Map<String, Double>? = null
)

@JsonClass(generateAdapter = true)
data class FrankfurterTimeSeriesResponse(
    @Json(name = "base") val base: String? = null,
    @Json(name = "start_date") val startDate: String? = null,
    @Json(name = "end_date") val endDate: String? = null,
    @Json(name = "rates") val rates: Map<String, Map<String, Double>>? = null
)

@JsonClass(generateAdapter = true)
data class FawazEurResponse(
    @Json(name = "date") val date: String? = null,
    @Json(name = "eur") val eur: Map<String, Double>? = null
)

interface OpenErApiService {
    @GET("v6/latest/USD")
    suspend fun getLatestUsdRates(): OpenErApiResponse
}

interface FrankfurterApiService {
    @GET("latest")
    suspend fun getLatestRates(@Query("from") base: String = "USD"): FrankfurterResponse

    @GET("{range}")
    suspend fun getTimeSeries(
        @Path("range") range: String,
        @Query("from") base: String = "EUR",
        @Query("to") target: String
    ): FrankfurterTimeSeriesResponse
}

interface FawazHistoricalApiService {
    @GET("npm/@fawazahmed0/currency-api@{date}/v1/currencies/eur.json")
    suspend fun getEurRatesForDate(@Path("date") date: String): FawazEurResponse
}

object ExchangeRateNetworkClient {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val openErApi: OpenErApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenErApiService::class.java)
    }

    val frankfurterApi: FrankfurterApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.frankfurter.app/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FrankfurterApiService::class.java)
    }

    val fawazHistoricalApi: FawazHistoricalApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://cdn.jsdelivr.net/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FawazHistoricalApiService::class.java)
    }
}
