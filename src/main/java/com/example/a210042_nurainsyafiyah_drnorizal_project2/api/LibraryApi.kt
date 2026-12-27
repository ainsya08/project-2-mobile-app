package com.example.a210042_nurainsyafiyah_drnorizal_project2.api

import kotlinx.coroutines.CancellationException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

// Response daripada Overpass API
data class OverpassResponse(
    val elements: List<OverpassElement> = emptyList()
)

// Maklumat lokasi library daripada OpenStreetMap
data class OverpassElement(
    val id: Long = 0,
    val type: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenter? = null,
    val tags: Map<String, String>? = null
) {
    // Node menggunakan lat/lon; way dan relation biasanya menggunakan center.
    val bestLat: Double? get() = lat ?: center?.lat
    val bestLon: Double? get() = lon ?: center?.lon
}

data class OverpassCenter(
    val lat: Double? = null,
    val lon: Double? = null
)

// Endpoint Overpass API
interface LibraryApiService {
    @FormUrlEncoded
    @POST("api/interpreter")
    suspend fun findNearbyLibraries(
        @Field("data") data: String
    ): OverpassResponse
}

object LibraryApiClient {

    private val userAgentInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .header("User-Agent", "StudyTracker/1.0 (a210042@student.ukm.my)")
            .header("Accept", "application/json")
            .build()

        chain.proceed(request)
    }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(userAgentInterceptor)
        .build()

    private fun create(baseUrl: String): LibraryApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LibraryApiService::class.java)
    }

    // Cuba server utama dahulu, kemudian server alternatif.
    // Semua URL mesti berakhir dengan / kerana Retrofit memerlukannya.
    private val services: List<LibraryApiService> by lazy {
        listOf(
            create("https://overpass.private.coffee/"),
            create("https://overpass-api.de/")
        )
    }

    /**
     * Cari objek OpenStreetMap yang ditandakan sebagai amenity=library,
     * mempunyai nama, dan berada dalam radius yang ditetapkan.
     */
    suspend fun searchLibraries(
        lat: Double,
        lon: Double,
        radiusMeters: Int = 5000
    ): OverpassResponse {
        require(lat in -90.0..90.0) { "Latitude is invalid" }
        require(lon in -180.0..180.0) { "Longitude is invalid" }
        require(radiusMeters > 0) { "Search radius must be greater than zero" }

        val query = """
            [out:json][timeout:25];
            nwr["amenity"="library"]["name"](around:$radiusMeters,$lat,$lon);
            out center tags;
        """.trimIndent()

        var lastError: Exception? = null

        for (service in services) {
            try {
                return service.findNearbyLibraries(query)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }

        throw lastError ?: IllegalStateException("No Overpass server is available")
    }
}