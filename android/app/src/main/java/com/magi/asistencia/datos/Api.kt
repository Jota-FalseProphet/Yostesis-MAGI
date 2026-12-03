package com.magi.asistencia.datos

import com.magi.asistencia.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Cualquier fallo de la API, con un mensaje que se puede enseñar tal cual. */
class ErrorApi(mensaje: String) : Exception(mensaje)

object Api {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable private data class Fallo(val error: String? = null)

    suspend fun entrar(dni: String, password: String): Entrada =
        leer("POST", "auth/login", json.encodeToString(Credenciales(dni, password)))

    suspend fun cambiarPassword(actual: String, nueva: String): Entrada =
        leer("PUT", "auth/password", json.encodeToString(CambioPassword(actual, nueva)))

    suspend fun inicio(): Inicio = leer("GET", "inicio")
    suspend fun fichar(entrada: Boolean): Fichaje = leer("POST", if (entrada) "fichajes/entrada" else "fichajes/salida")

    suspend fun guardias(): List<Guardia> = leer("GET", "guardias")
    suspend fun historial(): List<GuardiaHecha> = leer("GET", "guardias/historico")
    suspend fun cubrir(idSesion: Int) { enviar("POST", "guardias/$idSesion") }

    suspend fun docentes(): List<Docente> = leer("GET", "docentes")
    suspend fun grupos(): List<Grupo> = leer("GET", "grupos")
    suspend fun crearDocente(d: DocenteNuevo) { enviar("POST", "docentes", json.encodeToString(d)) }
    suspend fun passwordDocente(dni: String, nueva: String) {
        enviar("PUT", "docentes/$dni/password", json.encodeToString(PasswordNueva(nueva)))
    }

    suspend fun sesiones(idDocente: Int, fecha: String): List<Sesion> =
        leer("GET", "ausencias/sesiones?idDocente=$idDocente&fecha=$fecha")
    suspend fun registrar(a: Ausencia) { enviar("POST", "ausencias", json.encodeToString(a)) }

    suspend fun faltas(filtro: String): List<Falta> = leer("GET", "informes/faltas?$filtro")

    /** Descarga el informe en "pdf" o "xlsx" y deja solo ese en la caché. */
    suspend fun informe(filtro: String, nombre: String, extension: String): File {
        val datos = enviar("GET", "informes/faltas.$extension?$filtro")
        return withContext(Dispatchers.IO) {
            Cuenta.informes.deleteRecursively()
            Cuenta.informes.mkdirs()
            File(Cuenta.informes, "$nombre.$extension").apply { writeBytes(datos) }
        }
    }

    private suspend inline fun <reified T> leer(metodo: String, ruta: String, cuerpo: String? = null): T {
        val texto = enviar(metodo, ruta, cuerpo).decodeToString()
        try {
            return json.decodeFromString(texto)
        } catch (_: SerializationException) {
            throw ErrorApi("El servidor ha respondido algo inesperado. Prueba más tarde.")
        }
    }

    private suspend fun enviar(metodo: String, ruta: String, cuerpo: String? = null): ByteArray {
        val token = Cuenta.token
        val (codigo, datos) = try {
            withContext(Dispatchers.IO) { pedir(metodo, ruta, cuerpo, token) }
        } catch (_: IOException) {
            throw ErrorApi("No hay conexión con M.A.G.I. Comprueba tu red y vuelve a probar.")
        }
        if (codigo in 200..299) return datos
        if (codigo == 401 && token != null) {
            val caducada = "Tu sesión ha caducado. Vuelve a entrar."
            if (token == Cuenta.token) Cuenta.cerrar(caducada)
            throw ErrorApi(caducada)
        }
        val error = runCatching { json.decodeFromString<Fallo>(datos.decodeToString()).error }.getOrNull()
        throw ErrorApi(error ?: "No se ha podido completar. Prueba dentro de un momento.")
    }

    private fun pedir(metodo: String, ruta: String, cuerpo: String?, token: String?): Pair<Int, ByteArray> {
        val conexion = URL("${BuildConfig.API}/api/$ruta").openConnection() as HttpURLConnection
        try {
            conexion.requestMethod = metodo
            conexion.connectTimeout = 10_000
            conexion.readTimeout = 20_000
            conexion.instanceFollowRedirects = false // el token no viaja a otro sitio
            if (token != null) conexion.setRequestProperty("Authorization", "Bearer $token")
            if (metodo != "GET") {
                conexion.doOutput = true
                if (cuerpo != null) conexion.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conexion.outputStream.use { it.write(cuerpo.orEmpty().toByteArray()) }
            }
            val codigo = conexion.responseCode
            val respuesta = if (codigo < 400) conexion.inputStream else conexion.errorStream
            return codigo to (respuesta?.use { it.readBytes() } ?: ByteArray(0))
        } finally {
            conexion.disconnect()
        }
    }
}
