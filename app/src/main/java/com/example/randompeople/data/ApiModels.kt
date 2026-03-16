package com.example.randompeople.data

import retrofit2.http.GET
import retrofit2.http.Query

data class User(
    val name: Name,
    val email: String,
    val picture: Picture,
    val phone: String,
    val location: Location,
    val dob: Dob,
    val gender: String
)

data class Name(
    val first: String,
    val last: String
)

data class Picture(
    val large: String
)

data class Location(
    val city: String,
    val country: String
)

data class Dob(
    val age: Int
)

data class UserResponse(
    val results: List<User>
)

interface RandomUserApi {
    @GET("?results=50")
    suspend fun getUsers(@Query("page") page: Int = 1): UserResponse
}

object ApiClient {
    private const val BASE_URL = "https://randomuser.me/api/"

    val api: RandomUserApi by lazy {
        val okHttpClient = okhttp3.OkHttpClient.Builder()
            .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .build()

        retrofit2.Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create())
            .build()
            .create(RandomUserApi::class.java)
    }
}