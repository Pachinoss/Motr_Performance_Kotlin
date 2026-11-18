package com.example.taller.ui

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taller.data.items
import com.example.taller.data.json
import com.example.taller.viewmodel.TallerViewModel
import org.json.JSONObject

@Composable
internal fun Account(vm: TallerViewModel, go: (String) -> Unit) = Page {
    val signedIn by vm.signedIn.collectAsStateWithLifecycle()
    val request by vm.request.collectAsStateWithLifecycle()
    Kicker("Área de cliente")
    Heading("Mi cuenta")
    if (!signedIn) {
        Text("Inicia sesión para consultar tus vehículos y tus citas.")
        Action("Iniciar sesión") { go("login") }
        return@Page
    }
    var cars by remember { mutableStateOf<List<JSONObject>?>(null) }
    var appointments by remember { mutableStateOf<List<JSONObject>?>(null) }
    var editor by remember { mutableStateOf<JSONObject?>(null) }
    var confirm by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var profile by remember { mutableStateOf<JSONObject?>(null) }
    val reload: suspend () -> Unit = {
        cars = vm.repository.get("vehicles").items()
        appointments = vm.repository.get("appointments").items()
    }
    LaunchedEffect(Unit) { vm.run { reload() } }

    if (cars == null || appointments == null) {
        TextButton(onClick = { vm.run { reload() } }, enabled = !request.loading) { Text("Cargar mis vehículos y citas") }
    }
    Action("Solicitar cita") { go("cita") }
    Block {
        Kicker("Mis vehículos")
        if (cars?.isEmpty() == true) Text("Aún no has añadido ningún coche.")
        cars.orEmpty().forEach { car ->
            Text(carLabel(car))
            Text("${car.optString("km_actual")} km")
            Row {
                TextButton(onClick = { editor = car }, enabled = !request.loading) { Text("Editar") }
                TextButton(onClick = { confirm = Triple("vehicles", car.optString("id"), "Eliminar vehículo") },
                    enabled = !request.loading) { Text("Eliminar") }
            }
            HorizontalDivider()
        }
        Action("Añadir vehículo", enabled = !request.loading) { editor = JSONObject() }
    }
    Block {
        Kicker("Mis citas")
        if (appointments?.isEmpty() == true) Text("Aún no has solicitado ninguna cita.")
        appointments.orEmpty().forEach { appointment ->
            val status = appointment.optString("estado")
            Text("${appointment.optString("fecha_cita")} · $status")
            Text(appointment.optString("servicio_nombre").ifBlank { appointment.optString("servicio") })
            when (status) {
                "pendiente", "confirmada" -> TextButton(
                    onClick = { confirm = Triple("appointments", appointment.optString("id"), "Cancelar cita") },
                    enabled = !request.loading
                ) { Text("Cancelar cita") }
                "cancelada" -> TextButton(
                    onClick = { confirm = Triple("appointments", appointment.optString("id"), "Eliminar cita") },
                    enabled = !request.loading
                ) { Text("Eliminar cita") }
            }
            HorizontalDivider()
        }
    }
    Block {
        Kicker("Perfil")
        TextButton(onClick = { vm.run { profile = vm.repository.get("profile") as JSONObject } },
            enabled = !request.loading) { Text("Editar perfil") }
    }
    Dtc(vm)
    TextButton(onClick = {
        vm.run {
            vm.repository.change("logout", JSONObject())
            vm.setSignedIn(false)
            go("inicio")
        }
    }, enabled = !request.loading) { Text("Cerrar sesión") }

    editor?.let { car ->
        VehicleEditor(vm, car, close = { editor = null }) { payload, method ->
            vm.run {
                vm.repository.change("vehicles", payload, method)
                editor = null
                reload()
            }
        }
    }
    profile?.let { data ->
        ProfileEditor(data, request.loading, close = { profile = null }) { payload ->
            vm.run {
                vm.repository.change("profile", payload, "PUT")
                profile = null
            }
        }
    }
    confirm?.let { (route, id, title) ->
        AlertDialog(onDismissRequest = { confirm = null }, title = { Text(title) },
            text = { Text("¿Quieres continuar con esta acción?") },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Volver") } },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    vm.run {
                        val method = if (title == "Cancelar cita") "PUT" else "DELETE"
                        vm.repository.change(route, json("id" to id.toInt()), method)
                        reload()
                    }
                }) { Text(title) }
            }
        )
    }
}

@Composable
private fun VehicleEditor(vm: TallerViewModel, car: JSONObject, close: () -> Unit, save: (JSONObject, String) -> Unit) {
    val request by vm.request.collectAsStateWithLifecycle()
    val id = car.optString("id")
    val originalMake = car.optString("marca")
    val originalModel = car.optString("modelo")
    var make by remember { mutableStateOf(originalMake) }
    var model by remember { mutableStateOf(originalModel) }
    var plate by rememberSaveable { mutableStateOf(car.optString("matricula")) }
    var km by rememberSaveable { mutableStateOf(car.optString("km_actual")) }
    var error by remember { mutableStateOf("") }
    var makes by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var models by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    val loadModels: suspend (String) -> Unit = { makeId ->
        models = (vm.repository.get("vehicleCatalog?make=" + Uri.encode(makeId)) as JSONObject).getJSONArray("items").items()
    }
    val load = {
        vm.run {
            makes = (vm.repository.get("vehicleCatalog") as JSONObject).getJSONArray("items").items()
            makes.firstOrNull { it.optString("name") == make }?.let { loadModels(it.optString("id")) }
        }
    }
    LaunchedEffect(Unit) { load() }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (id.isEmpty()) "Añadir vehículo" else "Editar vehículo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Selecciona marca", make, makes.map { it.optString("id") to it.optString("name") }) { key ->
                    if (!request.loading) {
                        make = makes.first { it.optString("id") == key }.optString("name")
                        model = if (make == originalMake) originalModel else ""
                        models = emptyList()
                        vm.run { loadModels(key) }
                    }
                }
                Choice("Selecciona modelo", model, models.map { it.optString("name").let { name -> name to name } }) { model = it }
                if (models.isEmpty()) TextButton(onClick = load, enabled = !request.loading) { Text("Cargar catálogo") }
                Field("Matrícula", plate, { plate = it }, limit = 16)
                Field("Kilometraje actual", km, { km = it }, KeyboardType.Number, 9)
                FormError(error.ifBlank { request.error.orEmpty() })
            }
        },
        dismissButton = { TextButton(onClick = close) { Text("Cerrar") } },
        confirmButton = { TextButton(enabled = !request.loading, onClick = {
            if (make.isBlank() || model.isBlank() || plate.isBlank() || km.toIntOrNull()?.let { it >= 0 } != true) {
                error = "Completa la marca, el modelo, la matrícula y el kilometraje."
            } else {
                save(json("id" to id, "marca" to make, "modelo" to model, "matricula" to plate.trim(), "km_actual" to km),
                    if (id.isEmpty()) "POST" else "PUT")
            }
        }) { Text("Guardar") } }
    )
}

@Composable
private fun ProfileEditor(data: JSONObject, loading: Boolean, close: () -> Unit, save: (JSONObject) -> Unit) {
    var name by rememberSaveable { mutableStateOf(data.optString("nombre")) }
    var phone by rememberSaveable { mutableStateOf(data.optString("telefono")) }
    var email by rememberSaveable { mutableStateOf(data.optString("email")) }
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, title = { Text("Editar perfil") }, text = {
        Column {
            Field("Nombre", name, { name = it })
            Field("Teléfono", phone, { phone = it }, KeyboardType.Phone, 20)
            Field("Correo electrónico", email, { email = it }, KeyboardType.Email)
            FormError(error)
        }
    }, dismissButton = { TextButton(onClick = close) { Text("Cerrar") } }, confirmButton = {
        TextButton(enabled = !loading, onClick = {
            if (name.isBlank() || !validPhone(phone) || !validEmail(email)) error = "Revisa los datos de contacto."
            else save(json("nombre" to name.trim(), "telefono" to phone.trim(), "email" to email.trim()))
        }) { Text("Guardar") }
    })
}

@Composable
private fun Dtc(vm: TallerViewModel) = Block {
    var code by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<JSONObject?>(null) }
    val request by vm.request.collectAsStateWithLifecycle()
    Kicker("Consulta de códigos DTC")
    Field("Código DTC", code, { code = it.uppercase() }, limit = 5)
    Action("Consultar", enabled = code.length == 5 && !request.loading) {
        vm.run { result = vm.repository.get("dtc?code=" + Uri.encode(code)) as JSONObject }
    }
    result?.let { answer ->
        listOf("code", "origin", "meaning", "system", "category", "causes", "symptoms", "severity", "recommendation")
            .map { answer.optString(it) }.filter { it.isNotBlank() }.forEach { Text(it) }
    }
}


