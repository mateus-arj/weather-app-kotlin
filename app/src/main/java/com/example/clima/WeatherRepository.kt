package com.example.clima

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object WeatherRepository {

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api =
        retrofit.create(WeatherApi::class.java)


    private val geocodingRetrofit = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val geocodingApi =
        geocodingRetrofit.create(GeocodingApi::class.java)


    suspend fun getWeather(
        latitude: Double,
        longitude: Double
    ): WeatherResponse {

        return api.getWeather(
            latitude = latitude,
            longitude = longitude
        )
    }


    suspend fun searchCity(
        name: String
    ): List<CityResult> {

        return geocodingApi
            .searchCity(name)
            .results
            ?: emptyList()
    }
}