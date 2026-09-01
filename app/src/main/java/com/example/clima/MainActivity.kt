package com.example.clima

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.google.android.gms.location.LocationServices

import kotlinx.coroutines.launch

import android.location.Geocoder
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.Main
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextFieldDefaults
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                WeatherApp()
            }
        }
    }
}

@Composable
fun WeatherApp() {

    val context = LocalContext.current

    val weather = remember {
        mutableStateOf<WeatherResponse?>(null)
    }

    val error = remember {
        mutableStateOf<String?>(null)
    }

    val searchResults = remember {
        mutableStateOf<List<CityResult>>(emptyList())
    }

    val isSearching = remember {
        mutableStateOf(false)
    }

    val cityName = remember {
        mutableStateOf("Minha localização")
    }

    val locationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun getWeatherFromLocation() {

        try {

            val locationRequest =
                com.google.android.gms.location.LocationRequest.Builder(
                    com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                    1000
                )
                    .setMaxUpdates(1)
                    .build()

            val locationCallback =
                object :
                    com.google.android.gms.location.LocationCallback() {

                    override fun onLocationResult(
                        result: com.google.android.gms.location.LocationResult
                    ) {

                        val location =
                            result.lastLocation

                        if (location != null) {

                            try {

                                val geocoder = Geocoder(context)

                                val addresses = geocoder.getFromLocation(
                                    location.latitude,
                                    location.longitude,
                                    1
                                )

                                if (!addresses.isNullOrEmpty()) {

                                    val address = addresses[0]

                                    val city = address.locality
                                        ?: address.subAdminArea
                                        ?: "Minha localização"

                                    val state = address.adminArea

                                    cityName.value =
                                        if (state != null) {
                                            "$city, $state"
                                        } else {
                                            city
                                        }
                                }

                            } catch (e: Exception) {

                                cityName.value = "Minha localização"
                            }

                            kotlinx.coroutines.CoroutineScope(
                                kotlinx.coroutines.Dispatchers.Main
                            ).launch {

                                try {

                                    weather.value =
                                        WeatherRepository.getWeather(
                                            latitude = location.latitude,
                                            longitude = location.longitude
                                        )

                                } catch (e: Exception) {

                                    error.value =
                                        "Erro ao buscar clima: ${e.message}"
                                }
                            }

                        } else {

                            error.value =
                                "Não foi possível obter sua localização."
                        }

                        locationClient.removeLocationUpdates(this)
                    }
                }

            locationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                android.os.Looper.getMainLooper()
            )

        } catch (e: SecurityException) {

            error.value =
                "Permissão de localização não concedida."
        }
    }


    fun searchCity(name: String) {

        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.Dispatchers.Main
        ).launch {

            try {

                isSearching.value = true
                error.value = null

                val results =
                    WeatherRepository.searchCity(name)

                searchResults.value = results

                isSearching.value = false

                println("RESULTADOS: ${results.size}")

                results.forEach { city ->
                    println(
                        "${city.name} - ${city.admin1} - ${city.country}"
                    )
                }

            } catch (e: Exception) {

                isSearching.value = false

                error.value =
                    "Erro ao pesquisar cidade: ${e.message}"

                println("ERRO PESQUISA: ${e.message}")
            }
        }
    }



    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val granted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) {

                getWeatherFromLocation()

            } else {

                error.value =
                    "Permissão de localização negada."
            }
        }

    LaunchedEffect(Unit) {


        val fineGranted =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {

            getWeatherFromLocation()

        } else {

            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    if (weather.value == null) {

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = error.value
                    ?: "Obtendo sua localização..."
            )
        }

        return
    }

    val isDay = weather.value!!.current.is_day == 1

    WeatherScreenReal(
        weather = weather.value!!,
        cityName = cityName.value,
        searchResults = searchResults.value,
        isSearching = isSearching.value,
        isDay = isDay,
        onSearch = { city ->
            searchCity(city)
        },
        onCitySelected = { city ->

            kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.Dispatchers.Main
            ).launch {

                try {

                    error.value = null

                    weather.value =
                        WeatherRepository.getWeather(
                            latitude = city.latitude,
                            longitude = city.longitude
                        )

                    cityName.value =
                        "${city.name}, ${city.admin1 ?: city.country ?: ""}"

                    searchResults.value = emptyList()

                } catch (e: Exception) {

                    error.value =
                        "Erro ao buscar clima: ${e.message}"
                }
            }
        }
    )
}

@Composable
fun LocationHeader() {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {

        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = "Localização",
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )

        Spacer(modifier = Modifier.width(5.dp))

        Text(
            text = "Fortaleza, CE",
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun CurrentWeather() {

    val transition = rememberInfiniteTransition(
        label = "weather"
    )

    val scale by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sunAnimation"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Icon(
            imageVector = Icons.Default.WbSunny,
            contentDescription = "Ensolarado",
            tint = Color(0xFFFFD76A),
            modifier = Modifier
                .size(105.dp)
                .scale(scale)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "28°",
            color = Color.White,
            fontSize = 88.sp,
            fontWeight = FontWeight.Light
        )

        Text(
            text = "Ensolarado",
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Sensação de 30°",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 15.sp
        )
    }
}

@Composable
fun WeatherDetails() {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        WeatherDetailCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.WaterDrop,
            title = "Umidade",
            value = "72%"
        )

        WeatherDetailCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Air,
            title = "Vento",
            value = "14 km/h"
        )

        WeatherDetailCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.WbSunny,
            title = "UV",
            value = "Moderado"
        )
    }
}

@Composable
fun WeatherDetailCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String
) {

    Card(
        modifier = modifier.height(115.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.20f)
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = title,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = value,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

data class HourWeather(
    val hour: String,
    val temperature: String,
    val icon: ImageVector
)



@Composable
fun HourCard(
    weather: HourWeather,
    selected: Boolean
) {

    Card(
        modifier = Modifier
            .width(82.dp)
            .height(125.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(
                alpha = if (selected) 0.32f else 0.17f
            )
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = weather.hour,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Icon(
                imageVector = weather.icon,
                contentDescription = null,
                tint = if (selected) {
                    Color(0xFFFFD76A)
                } else {
                    Color.White
                },
                modifier = Modifier.size(30.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = weather.temperature,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun WeatherScreenReal(
    weather: WeatherResponse,
    cityName: String,
    searchResults: List<CityResult>,
    isSearching: Boolean,
    isDay: Boolean,
    onSearch: (String) -> Unit,
    onCitySelected: (CityResult) -> Unit
){

    var useFahrenheit by remember {
        mutableStateOf(false)
    }

    val current = weather.current

    val isDay = current.is_day == 1

    val description = weatherDescription(
        current.weather_code
    )

    val icon = weatherIcon(
        current.weather_code,
        isDay
    )

    // ============================================================
    // FUNDO DINÂMICO
    // ============================================================

    val background = if (isDay) {

        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F2C6E),
                Color(0xFF1D4ED8),
                Color(0xFF3B82F6),
                Color(0xFF93C5FD)
            )
        )

    } else {

        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF020617),
                Color(0xFF0F172A),
                Color(0xFF172554),
                Color(0xFF1E3A5F)
            )
        )
    }

    // ============================================================
    // TELA
    // ============================================================

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
    ) {










        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 20.dp,
                    vertical = 30.dp
                ),

            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // ====================================================
            // HEADER
            // ====================================================

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 15.dp,
                        bottom = 10.dp
                    ),

                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column {

                    TextButton(
                        onClick = {
                            useFahrenheit = !useFahrenheit
                        }
                    ) {
                        Text(
                            text = if (useFahrenheit) "°F" else "°C",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Clima",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 15.sp
                    )

                    Spacer(
                        modifier = Modifier.height(2.dp)
                    )

                    Text(
                        text = cityName,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {

                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Localização",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(22.dp)
                    )
                }
            }


            Spacer(
                modifier = Modifier.height(15.dp)
            )

            SearchCityBar(
                isDay = isDay,
                onSearch = onSearch
            )

            if (isSearching) {

                Text(
                    text = "Pesquisando...",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )

            } else if (searchResults.isNotEmpty()) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {

                    searchResults.forEach { city ->

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    onCitySelected(city)
                                },
                            shape = RoundedCornerShape(15.dp),
                            color = Color.White.copy(alpha = 0.15f)
                        ) {

                            Column(
                                modifier = Modifier.padding(14.dp)
                            ) {

                                Text(
                                    text = city.name,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "${city.admin1 ?: ""}, ${city.country ?: ""}",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(20.dp)
            )



            Spacer(
                modifier = Modifier.height(35.dp)
            )

            // ====================================================
            // CARD PRINCIPAL
            // ====================================================

            Surface(
                modifier = Modifier
                    .fillMaxWidth(),

                shape = RoundedCornerShape(35.dp),

                color = Color.White.copy(
                    alpha = if (isDay) 0.18f else 0.12f
                )
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 25.dp,
                            vertical = 30.dp
                        ),

                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        text = "AGORA",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Spacer(
                        modifier = Modifier.height(15.dp)
                    )

                    if (current.weather_code == 1 || current.weather_code == 2) {

                        PartlyCloudyIcon(
                            modifier = Modifier.size(115.dp)
                        )

                    } else if (current.weather_code == 0 && !isDay) {

                        ClearNightIcon(
                            modifier = Modifier.size(115.dp)
                        )

                    } else {




                        if (
                            current.weather_code == 95 ||
                            current.weather_code == 96 ||
                            current.weather_code == 99
                        ) {

                            StormIcon(
                                modifier = Modifier.size(115.dp)
                            )

                        } else if (current.weather_code == 65) {

                            HeavyRainIcon(
                                modifier = Modifier.size(115.dp)
                            )

                        } else if (current.weather_code in 61..63) {

                            RainIcon(
                                modifier = Modifier.size(115.dp)
                            )

                        } else if (current.weather_code in 80..82) {

                            StormIcon(
                                modifier = Modifier.size(115.dp)
                            )

                        } else {

                            Icon(
                                imageVector = icon,
                                contentDescription = description,

                                tint = if (isDay) {
                                    Color(0xFFFFD76A)
                                } else {
                                    Color(0xFFE5EBFF)
                                },

                                modifier = Modifier.size(115.dp)
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.height(5.dp)
                    )

                    Text(
                        text = "${convertTemperature(
                            current.temperature_2m,
                            useFahrenheit
                        )}°${if (useFahrenheit) "F" else "C"}",
                        color = Color.White,
                        fontSize = 60.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-3).sp
                    )

                    Text(
                        text = description,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(
                        modifier = Modifier.height(7.dp)
                    )

                    Text(
                        text = "Sensação de ${current.apparent_temperature.toInt()}°",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(18.dp)
            )

            // ====================================================
            // DETALHES
            // ====================================================

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                WeatherDetailCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.WaterDrop,
                    title = "Umidade",
                    value = "${current.relative_humidity_2m.toInt()}%"
                )

                WeatherDetailCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Air,
                    title = "Vento",
                    value = "${current.wind_speed_10m.toInt()} km/h"
                )
            }

            Spacer(
                modifier = Modifier.height(30.dp)
            )

            // ====================================================
            // PREVISÃO POR HORA
            // ====================================================

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Previsão por hora",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Hoje",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 14.sp
                )
            }

            Spacer(
                modifier = Modifier.height(15.dp)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.12f)
            ) {

                HourlyForecast(
                    weather = weather.hourly,
                    timezone = weather.timezone,
                    currentTime = weather.current.time,
                    useFahrenheit = useFahrenheit
                )
            }

            Spacer(
                modifier = Modifier.height(30.dp)
            )

            // ====================================================
            // PRÓXIMOS DIAS
            // ====================================================

            Text(
                text = "Previsão de Chuva",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(
                modifier = Modifier.height(15.dp)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.12f)
            ) {

                DailyForecast(
                    weather = weather.daily,
                    useFahrenheit = useFahrenheit
                )
            }

            Spacer(
                modifier = Modifier.height(30.dp)
            )
        }
    }
}

@Composable
fun SearchCityBar(
    isDay: Boolean,
    onSearch: (String) -> Unit
) {

    var city by remember {
        mutableStateOf("")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        OutlinedTextField(
            value = city,
            onValueChange = {
                city = it
            },
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = {
                Text("Pesquisar cidade")
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = if (isDay) Color.Black else Color.White,
                unfocusedTextColor = if (isDay) Color.Black else Color.White
            )
        )

        Button(
            onClick = {

                if (city.isNotBlank()) {
                    onSearch(city)
                }

            }
        ) {
            Text("Buscar")
        }
    }
}


fun weatherDescription(code: Int): String {

    return when (code) {

        0 -> "Céu limpo"

        1, 2 -> "Parcialmente nublado"

        3 -> "Nublado"

        45, 48 -> "Neblina"

        51, 53, 55 -> "Chuvisco"

        61, 63, 65 -> "Chuva"

        71, 73, 75 -> "Neve"

        80, 81, 82 -> "Pancadas de chuva"

        95, 96, 99 -> "Tempestade"

        else -> "Condição desconhecida"
    }
}

fun weatherIcon(
    code: Int,
    isDay: Boolean
): ImageVector {

    return when (code) {

        // ☀️ Céu limpo
        0 -> {
            if (isDay) {
                Icons.Default.WbSunny
            } else {
                Icons.Default.NightsStay
            }
        }

        // 🌤️ Parcialmente nublado
        1, 2 -> {
            Icons.Default.CloudQueue
        }

        // ☁️ Nublado
        3 -> {
            Icons.Default.Cloud
        }

        // 🌫️ Névoa
        45, 48 -> {
            Icons.Default.CloudQueue
        }

        // 🌦️ Chuvisco
        51, 53, 55 -> {
            Icons.Default.WaterDrop
        }

        // 🌧️ Chuvisco congelante
        56, 57 -> {
            Icons.Default.WaterDrop
        }

        // 🌧️ Chuva
        61, 63, 65 -> {
            Icons.Default.WaterDrop
        }

        // 🌧️ Chuva congelante
        66, 67 -> {
            Icons.Default.WaterDrop
        }

        // 🌦️ Pancadas de chuva
        80, 81, 82 -> {
            Icons.Default.WaterDrop
        }

        // ❄️ Neve
        71, 73, 75 -> {
            Icons.Default.AcUnit
        }

        // ❄️ Neve em grãos
        77 -> {
            Icons.Default.AcUnit
        }

        // ❄️ Pancadas de neve
        85, 86 -> {
            Icons.Default.AcUnit
        }

        // ⛈️ Tempestade
        95, 96, 99 -> {
            Icons.Default.Thunderstorm
        }

        // Código desconhecido
        else -> {
            if (isDay) {
                Icons.Default.WbSunny
            } else {
                Icons.Default.NightsStay
            }
        }
    }
}

@Composable
fun PartlyCloudyIcon(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {

        Icon(
            imageVector = Icons.Default.WbSunny,
            contentDescription = "Parcialmente nublado",
            tint = Color(0xFFFFD76A),
            modifier = Modifier
                .size(65.dp)
                .align(Alignment.TopStart)
        )

        Icon(
            imageVector = Icons.Default.Cloud,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(65.dp)
                .align(Alignment.BottomEnd)
        )
    }
}

@Composable
fun ClearNightIcon(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {

        Box(
            modifier = Modifier
                .size(75.dp)
                .background(
                    color = Color(0xFFE5EBFF),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(75.dp)
                .offset(
                    x = 22.dp,
                    y = (-12).dp
                )
                .background(
                    Color(0xFF354060),
                    shape = CircleShape
                )
        )
    }
}

@Composable
fun HourlyForecast(
    weather: HourlyWeather,
    timezone: String,
    currentTime: String,
    useFahrenheit: Boolean
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(
                rememberScrollState()
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        println("HORARIOS API: ${weather.time.take(15)}")

        val currentHour = currentTime
            .substringAfter("T")
            .substringBefore(":")
            .toInt()

        val startIndex = weather.time.indexOfFirst { time ->
            time.substringAfter("T")
                .substringBefore(":")
                .toInt() > currentHour
        }

        val firstIndex = if (startIndex == -1) {
            0
        } else {
            startIndex
        }

        val amount = minOf(
            firstIndex + 12,
            weather.time.size
        )

        for (i in firstIndex until amount) {

            val hour = weather.time[i]
                .substringAfter("T")
                .substringBefore(":")

            val temperature = convertTemperature(
                weather.temperature_2m[i],
                useFahrenheit
            )

            val icon = weatherIcon(
                weather.weather_code[i],
                weather.is_day[i] == 1
            )

            val description = weatherDescription(
                weather.weather_code[i]
            )

            Column(
                modifier = Modifier
                    .width(85.dp)
                    .background(
                        Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(
                        vertical = 15.dp,
                        horizontal = 5.dp
                    ),

                horizontalAlignment =
                    Alignment.CenterHorizontally
            ) {

                Text(
                    text = "${hour}h",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 13.sp
                )

                Spacer(
                    modifier = Modifier.height(10.dp)
                )

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFFFFD76A),
                    modifier = Modifier.size(32.dp)
                )

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                Text(
                    text = description,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    lineHeight = 9.sp,
                    modifier = Modifier.height(20.dp)
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    text = "${temperature}°${if (useFahrenheit) "F" else "C"}",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DailyForecast(
    weather: DailyWeather,
    useFahrenheit: Boolean
) {

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        val amount = minOf(
            7,
            weather.time.size
        )

        for (i in 0 until amount) {

            val date = weather.time[i]

            val day = date
                .substringAfter("-")
                .replace("-", "/")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(
                        horizontal = 18.dp,
                        vertical = 14.dp
                    )
            ) {

                // DATA
                Text(
                    text = day,
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier.align(
                        Alignment.CenterStart
                    )
                )

                // NUVEM + 3 GOTAS + PORCENTAGEM
                Column(
                    horizontalAlignment =
                        Alignment.CenterHorizontally,
                    modifier = Modifier.align(
                        Alignment.Center
                    )
                ) {

                    Box(
                        modifier = Modifier.size(32.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        // Nuvem
                        Icon(
                            imageVector = Icons.Filled.Cloud,
                            contentDescription = "Chuva",
                            tint = Color.White,
                            modifier = Modifier
                                .size(30.dp)
                                .offset(y = (-3).dp)
                        )

                        // Três gotas
                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(2.dp),
                            modifier = Modifier.offset(
                                y = 11.dp
                            )
                        ) {

                            Icon(
                                imageVector =
                                    Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = Color(0xFF64B5F6),
                                modifier = Modifier.size(7.dp)
                            )

                            Icon(
                                imageVector =
                                    Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = Color(0xFF64B5F6),
                                modifier = Modifier.size(7.dp)
                            )

                            Icon(
                                imageVector =
                                    Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = Color(0xFF64B5F6),
                                modifier = Modifier.size(7.dp)
                            )
                        }
                    }

                    // Porcentagem
                    Text(
                        text =
                            "${weather.precipitation_probability_max[i]}%",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // TEMPERATURAS
                Text(
                    text =
                        "${convertTemperature(
                            weather.temperature_2m_min[i],
                            useFahrenheit
                        )}° / " +
                                "${convertTemperature(
                                    weather.temperature_2m_max[i],
                                    useFahrenheit
                                )}°${if (useFahrenheit) "F" else "C"}",

                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,

                    modifier = Modifier.align(
                        Alignment.CenterEnd
                    )
                )
            }
        }
    }
}

@Composable
fun RainIcon(
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Icon(
            imageVector = Icons.Default.Cloud,
            contentDescription = "Chuva",
            tint = Color.White,
            modifier = Modifier.size(65.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {

            repeat(3) {

                Icon(
                    imageVector = Icons.Default.WaterDrop,
                    contentDescription = null,
                    tint = Color(0xFF8FD3FF),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}


@Composable
fun HeavyRainIcon(
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Icon(
            imageVector = Icons.Default.Cloud,
            contentDescription = "Chuva forte",
            tint = Color.White,
            modifier = Modifier.size(65.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {

            repeat(5) {

                Icon(
                    imageVector = Icons.Default.WaterDrop,
                    contentDescription = null,
                    tint = Color(0xFF75C9FF),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}


@Composable
fun StormIcon(
    modifier: Modifier = Modifier
) {

    Icon(
        imageVector = Icons.Default.Thunderstorm,
        contentDescription = "Tempestade",
        tint = Color(0xFFFFD54F),
        modifier = modifier
    )
}


fun convertTemperature(
    celsius: Double,
    useFahrenheit: Boolean
): Int {
    return if (useFahrenheit) {
        (celsius * 9 / 5 + 32).toInt()
    } else {
        celsius.toInt()
    }
}