package com.almastock.movil.datos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Error con un mensaje listo para mostrar al usuario. */
class ApiException(val status: Int, mensaje: String) : Exception(mensaje)

/**
 * Cliente de la API REST de AlmaStock (/api/v1). Todas las llamadas son suspend
 * y se ejecutan en el hilo de entrada/salida.
 */
class ApiCliente(
    urlServidor: String,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build(),
) {
    private val base: HttpUrl = urlServidor.trim().trimEnd('/').toHttpUrlOrNull()
        ?: throw ApiException(0, "La dirección del servidor no es válida")
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val tipoJson = "application/json".toMediaType()
    private var autorizacion: String? = null

    suspend fun iniciarSesion(usuario: String, clave: String) {
        autorizacion = Credentials.basic(usuario, clave)
        try {
            obtenerResumen()
        } catch (e: ApiException) {
            autorizacion = null
            throw if (e.status == 401) ApiException(401, "Usuario o contraseña incorrectos") else e
        }
    }

    suspend fun obtenerResumen(): ResumenInventario =
        json.decodeFromString(get("api/v1/inventario/resumen"))

    suspend fun listarProductos(buscar: String = ""): List<Producto> {
        val consulta = if (buscar.isBlank()) emptyMap() else mapOf("buscar" to buscar.trim())
        return json.decodeFromString(get("api/v1/productos", consulta))
    }

    suspend fun listarStockBajo(): List<Producto> =
        json.decodeFromString(get("api/v1/inventario/stock-bajo"))

    suspend fun obtenerKardex(productoId: Long): List<Movimiento> =
        json.decodeFromString(get("api/v1/inventario/movimientos/producto/$productoId"))

    suspend fun registrarMovimiento(solicitud: SolicitudMovimiento): Producto =
        json.decodeFromString(post("api/v1/inventario/movimientos", json.encodeToString(solicitud)))

    private suspend fun get(ruta: String, consulta: Map<String, String> = emptyMap()): String {
        val url = base.newBuilder().addPathSegments(ruta).apply {
            consulta.forEach { (k, v) -> addQueryParameter(k, v) }
        }.build()
        return ejecutar(Request.Builder().url(url).get())
    }

    private suspend fun post(ruta: String, cuerpo: String): String {
        val url = base.newBuilder().addPathSegments(ruta).build()
        return ejecutar(Request.Builder().url(url).post(cuerpo.toRequestBody(tipoJson)))
    }

    private suspend fun ejecutar(peticion: Request.Builder): String = withContext(Dispatchers.IO) {
        autorizacion?.let { peticion.header("Authorization", it) }
        peticion.header("Accept", "application/json")
        try {
            http.newCall(peticion.build()).execute().use { respuesta ->
                val cuerpo = respuesta.body?.string().orEmpty()
                if (!respuesta.isSuccessful) {
                    throw ApiException(respuesta.code, mensajeDeError(respuesta.code, cuerpo))
                }
                cuerpo
            }
        } catch (e: IOException) {
            throw ApiException(0, "No se pudo conectar con el servidor $base")
        }
    }

    private fun mensajeDeError(status: Int, cuerpo: String): String = when (status) {
        401 -> "Sesión no válida, vuelva a iniciar sesión"
        403 -> "No tiene permisos para esta acción"
        else -> try {
            json.decodeFromString<RespuestaError>(cuerpo).mensaje
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        } ?: "Error del servidor ($status)"
    }
}
