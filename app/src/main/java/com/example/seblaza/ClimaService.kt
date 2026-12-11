@file:Suppress("SpellCheckingInspection")
package com.example.seblaza

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import kotlin.math.roundToInt

data class Clima(
    val temperatura: Int,
    val descripcion: String,
    val sensacion: Int,
    val humedad: Int,
    val viento: Int,
    val icono: Bitmap?
)

/** Consulta el clima actual de la oficina de SEBLAZA (Av. Argentina, Callao) en WeatherAPI. */
object ClimaService {

    private const val LATITUD = "-12.0435"
    private const val LONGITUD = "-77.1065"
    private const val VIGENCIA_MS = 10 * 60 * 1000L
    private const val TIEMPO_ESPERA_MS = 8000

    private val ejecutor = Executors.newSingleThreadExecutor()
    private val hiloPrincipal = Handler(Looper.getMainLooper())

    @Volatile
    private var ultimo: Clima? = null

    @Volatile
    private var ultimaHora = 0L

    /** El resultado siempre llega en el hilo principal. */
    fun obtener(forzar: Boolean, alTerminar: (Result<Clima>) -> Unit) {
        val guardado = ultimo
        if (!forzar && guardado != null && System.currentTimeMillis() - ultimaHora < VIGENCIA_MS) {
            alTerminar(Result.success(guardado))
            return
        }
        ejecutor.execute {
            val resultado = runCatching { consultar() }
            resultado.getOrNull()?.let {
                ultimo = it
                ultimaHora = System.currentTimeMillis()
            }
            hiloPrincipal.post { alTerminar(resultado) }
        }
    }

    fun mensajeDeError(error: Throwable): String = when (error) {
        is IOException -> "Sin conexión. Revisa tu internet e intenta de nuevo."
        is IllegalStateException -> error.message ?: "No se pudo cargar el clima."
        else -> error.message ?: "No se pudo cargar el clima."
    }

    private fun consultar(): Clima {
        val clave = BuildConfig.WEATHER_API_KEY.trim()
        check(clave.isNotBlank()) { "Falta la clave de WeatherAPI en local.properties." }

        val conexion = abrir("https://api.weatherapi.com/v1/current.json?key=$clave&q=$LATITUD,$LONGITUD&lang=es")
        try {
            val codigo = conexion.responseCode
            check(codigo == HttpURLConnection.HTTP_OK) {
                when (codigo) {
                    HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN ->
                        "La clave de WeatherAPI no es válida o no tiene acceso."
                    else -> "WeatherAPI respondió con el error $codigo."
                }
            }
            val jsonText = conexion.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            val json = JSONObject(jsonText)
            val actual = json.getJSONObject("current")
            val condicion = actual.getJSONObject("condition")
            return Clima(
                temperatura = actual.getDouble("temp_c").roundToInt(),
                descripcion = condicion.getString("text"),
                sensacion = actual.getDouble("feelslike_c").roundToInt(),
                humedad = actual.getInt("humidity"),
                viento = actual.getDouble("wind_kph").roundToInt(),
                icono = descargarIcono(condicion.optString("icon"))
            )
        } finally {
            conexion.disconnect()
        }
    }

    private fun abrir(direccion: String): HttpURLConnection {
        val conexion = URL(direccion).openConnection() as HttpURLConnection
        conexion.connectTimeout = TIEMPO_ESPERA_MS
        conexion.readTimeout = TIEMPO_ESPERA_MS
        conexion.setRequestProperty("User-Agent", "SeblazaApp/1.0")
        return conexion
    }

    private fun descargarIcono(ruta: String): Bitmap? {
        if (ruta.isBlank()) return null
        val base = if (ruta.startsWith("//")) "https:$ruta" else ruta
        // Se intenta primero la versión grande y, si no existe, la que devuelve la API
        for (candidato in listOf(base.replace("64x64", "128x128"), base)) {
            try {
                val conexion = abrir(candidato)
                try {
                    if (conexion.responseCode == HttpURLConnection.HTTP_OK) {
                        conexion.inputStream.use { return BitmapFactory.decodeStream(it) }
                    }
                } finally {
                    conexion.disconnect()
                }
            } catch (_: Exception) {
            }
        }
        return null
    }
}
