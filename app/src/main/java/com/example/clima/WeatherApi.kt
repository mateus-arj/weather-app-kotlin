package com.example.clima

import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {

    @GET("v1/forecast")
    suspend fun getWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,

        @Query("current")
        current: String =
            "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day",

        @Query("hourly")
        hourly: String =
            "temperature_2m,weather_code,is_day",

        @Query("daily")
        daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",

        @Query("timezone")
        timezone: String = "auto"
    ): WeatherResponse
}

interface GeocodingApi {

    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 5,
        @Query("language") language: String = "pt",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}