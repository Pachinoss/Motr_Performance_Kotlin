package com.example.taller.ui

import android.app.DatePickerDialog
import android.location.Location
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taller.data.items
import com.example.taller.data.json
import com.example.taller.viewmodel.TallerViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
internal fun Booking(
    vm: TallerViewModel,
    go: (String) -> Unit,
    hoodOpen: Boolean,
    hoodAvailable: Boolean,
    onToggleHood: () -> Unit
) = Page {
    val signedIn by vm.signedIn.collectAsStateWithLifecycle()
    val request by vm.request.collectAsStateWithLifecycle()
    val open = externalAction()
    val context = LocalContext.current
    var selected by rememberSaveable(stateSaver = listSaver<List<String>, String>(save = { it }, restore = { it })) {
        mutableStateOf(emptyList())
    }
    var date by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("") }
    var vehicleId by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var privacy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }
    var success by rememberSaveable { mutableStateOf(false) }
    var warning by rememberSaveable { mutableStateOf(false) }
    var location by remember { mutableStateOf<Location?>(null) }
    var vehicles by remember { mutableStateOf<List<JSONObject>?>(null) }
    val refresh = { vm.run { vehicles = vm.repository.get("vehicles").items() } }
    LaunchedEffect(signedIn) { if (signedIn) refresh() }

    val duration = bookingGroups.flatMap { it.second }.filter { it.key in selected }.sumOf { it.minutes }
    val zone = ZoneId.of("Europe/Madrid")
    val today = LocalDate.now(zone)
    val slots = date.takeIf { it.isNotBlank() }?.let { availableTimes(LocalDate.parse(it), duration, today, LocalTime.now(zone)) }.orEmpty()
    val submit: (Boolean) -> Unit = { accepted ->
        vm.run {
            val payload = json("vehiculo_id" to vehicleId, "fecha" to date,
                "hora" to time, "servicios" to JSONArray(selected), "descripcion" to description.trim(),
                "aviso_reprogramacion_aceptado" to accepted)
            location?.let {
                payload.put("latitud", it.latitude)
                payload.put("longitud", it.longitude)
            }
            vm.repository.change("appointments", payload)
            location = null
            success = true
        }
    }

    Kicker("Solicitar cita")
    Heading("Volvamos a poner\ntu coche a punto.")
    OutlinedButton(onClick = onToggleHood, enabled = hoodAvailable) {
        Text(if (hoodOpen) "Cerrar capó" else "Abrir capó")
    }
    if (success) {
        Block {
            Heading("Solicitud enviada")
            Text("La cita queda pendiente hasta que el taller confirme la disponibilidad.")
            Action("Ver mis citas") { go("vehicles") }
        }
    } else {
        Block {
            Kicker("01 · ¿Qué le pasa a tu coche?")
            Text("Selecciona entre 1 y 4 servicios · ${selected.size} de 4 seleccionados")
            bookingGroups.forEach { (group, services) ->
                var expanded by rememberSaveable { mutableStateOf(false) }
                TextButton(onClick = { expanded = !expanded }) { Text(group + if (expanded) "  −" else "  +") }
                if (expanded) services.forEach { service ->
                    val checked = service.key in selected
                    Check("${service.label}\n${service.detail}", checked, checked || selected.size < 4) { add ->
                        selected = if (add) selected + service.key else selected - service.key
                        time = ""
                    }
                }
            }
            Field(if ("otro" in selected) "Describe el problema (obligatorio)" else "Cuéntanos más (opcional)",
                description, { description = it }, limit = 2000, lines = 3)
        }
        Block {
            Kicker("02 · Tu coche y tu cita")
            if (!signedIn) {
                Text("Inicia sesión para seleccionar tu coche y solicitar la cita.")
                Action("Iniciar sesión") { go("login") }
                TextButton(onClick = { go("register") }) { Text("Crear una cuenta") }
            } else {
                val cars = vehicles
                when {
                    cars == null -> TextButton(onClick = refresh, enabled = !request.loading) { Text("Cargar mis coches") }
                    cars.isEmpty() -> TextButton(onClick = { go("vehicles") }) { Text("Añadir coche en Mis vehículos") }
                    else -> Choice("Selecciona tu coche", cars.firstOrNull { it.optString("id") == vehicleId }?.let(::carLabel).orEmpty(),
                        cars.map { it.optString("id") to carLabel(it) }) { vehicleId = it }
                }
                OutlinedButton(onClick = {
                    val initial = date.takeIf { it.isNotBlank() }?.let(LocalDate::parse) ?: today
                    DatePickerDialog(context, { _, year, month, day ->
                        val picked = LocalDate.of(year, month + 1, day)
                        if (picked.dayOfWeek in listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)) {
                            error = "El taller cierra sábados y domingos."
                        } else {
                            date = picked.toString()
                            time = ""
                            error = ""
                        }
                    }, initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
                        datePicker.minDate = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }.show()
                }) { Text(date.ifEmpty { "Elegir fecha" }) }
                if (duration > 0) Text("Duración aproximada · $duration min")
                if (slots.isNotEmpty()) {
                    Choice("Elige una hora", time, slots.map { it to it }) { time = it }
                } else if (date.isNotEmpty() && duration > 0) {
                    Text("No quedan turnos para esos servicios en la fecha elegida.")
                }
                Text("Horario de lunes a viernes · 9:30–14:00 y 16:00–18:00")
                BookingLocation(location) { location = it }
                Privacy(open, terms = true)
                Check("He leído la política de privacidad y las condiciones de la solicitud de cita.", privacy) { privacy = it }
                FormError(error)
                Action("Enviar solicitud de cita", enabled = !request.loading) {
                    error = when {
                        selected.isEmpty() -> "Selecciona entre uno y cuatro servicios."
                        "otro" in selected && description.isBlank() -> "Describe el problema de tu coche."
                        cars.orEmpty().none { it.optString("id") == vehicleId } -> "Selecciona tu coche."
                        time.isBlank() || time !in slots -> "Selecciona una fecha y un turno."
                        !privacy -> "Confirma que has leído las condiciones."
                        else -> ""
                    }
                    if (error.isEmpty()) {
                        warning = bookingGroups.first { it.first == "Reprogramaciones" }.second.any { it.key in selected }
                        if (!warning) submit(false)
                    }
                }
            }
        }
    }
    if (warning) AlertDialog(
        onDismissRequest = { warning = false },
        title = { Text("Aviso importante · Reprogramaciones") },
        text = { Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(bottom = 8.dp)) { Text(reprogrammingNotice) } },
        confirmButton = { TextButton(onClick = { warning = false; submit(true) }) { Text("Aceptar y enviar") } },
        dismissButton = { TextButton(onClick = { warning = false }) { Text("Cancelar") } }
    )
}

internal fun availableTimes(date: LocalDate, duration: Int, today: LocalDate, now: LocalTime): List<String> {
    if (duration <= 0 || date < today || date.dayOfWeek.value >= 6) return emptyList()
    return listOf(570 to 840, 960 to 1080).flatMap { (start, end) ->
        (start..(end - duration) step duration).map { LocalTime.of(it / 60, it % 60) }
            .filter { date != today || it > now }
            .map { it.toString() }
    }
}

internal fun carLabel(item: JSONObject): String =
    "${item.optString("marca")} ${item.optString("modelo")} · ${item.optString("matricula")}"

@Composable
internal fun Choice(label: String, value: String, options: List<Pair<String, String>>, choose: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, enabled = options.isNotEmpty()) { Text(value.ifBlank { label } + " ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 340.dp)) {
            options.forEach { (id, title) ->
                DropdownMenuItem(text = { Text(title) }, onClick = { open = false; choose(id) })
            }
        }
    }
}



