package mx.edu.utez.parkalert.data.remote

import  okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    /**
     * URL base de la API REST (Spring Boot, carpeta backend/parkalert-api).
     * - Producción: servidor Hostinger por IP (nginx puerto 80 -> Spring Boot 127.0.0.1:8080).
     * - Pruebas locales con emulador: "http://10.0.2.2:8080/api/v1/" (10.0.2.2 = localhost de tu PC).
     * IMPORTANTE: debe terminar en "/".
     */
    const val BASE_URL = "http://82.180.161.33/api/v1/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
