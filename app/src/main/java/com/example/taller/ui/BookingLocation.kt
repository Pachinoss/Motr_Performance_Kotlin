package com.example.taller.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume

@Composable
internal fun BookingLocation(location: Location?, update: (Location?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val request = {
        loading = true
        error = ""
        scope.launch {
            try {
                val result = withTimeout(12_000L) { approximateLocation(context) }
                update(result)
                if (result == null) error = "No se pudo obtener tu ubicación."
            } catch (_: TimeoutCancellationException) {
                error = "No se pudo obtener tu ubicación a tiempo."
            } catch (_: SecurityException) {
                error = "El permiso de ubicación no está disponible."
            } catch (_: IllegalArgumentException) {
                error = "No hay un proveedor de ubicación disponible."
            } finally {
                loading = false
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) request() else error = "Puedes solicitar la cita sin compartir tu ubicación."
    }

    Kicker("03 · Ubicación opcional")
    Text("La ubicación aproximada solo se adjunta si eliges compartirla al enviar la solicitud.")
    if (location != null) {
        Text("Ubicación lista para adjuntar.")
        TextButton(onClick = { update(null) }) { Text("Quitar ubicación") }
    } else {
        TextButton(onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                request()
            } else {
                permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }, enabled = !loading) { Text(if (loading) "Obteniendo ubicación…" else "Compartir mi ubicación") }
    }
    FormError(error)
}

@SuppressLint("MissingPermission")
private suspend fun approximateLocation(context: Context): Location? = suspendCancellableCoroutine { continuation ->
    val manager = context.getSystemService(LocationManager::class.java)
    val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        .firstOrNull { manager.isProviderEnabled(it) }
    if (provider == null) {
        continuation.resume(null)
    } else {
        val cancellation = CancellationSignal()
        continuation.invokeOnCancellation { cancellation.cancel() }
        LocationManagerCompat.getCurrentLocation(manager, provider, cancellation, ContextCompat.getMainExecutor(context)) {
            continuation.resume(it)
        }
    }
}

