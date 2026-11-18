package com.example.taller.ui

import android.content.Intent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taller.data.items
import com.example.taller.data.json
import com.example.taller.viewmodel.TallerViewModel
import org.json.JSONObject

@Composable
internal fun Admin(vm: TallerViewModel, go: (String) -> Unit) = Page {
    val admin by vm.admin.collectAsStateWithLifecycle()
    val request by vm.request.collectAsStateWithLifecycle()
    val open = externalAction()
    var dashboard by remember { mutableStateOf<JSONObject?>(null) }
    var action by remember { mutableStateOf<AdminAction?>(null) }
    val reload: suspend () -> Unit = {
        dashboard = vm.repository.get("adminDashboard") as JSONObject
    }

    Kicker("Administración del taller")
    Heading("Panel del taller")
    if (!admin) {
        Action("Acceder como administrador") { go("adminLogin") }
        return@Page
    }
    LaunchedEffect(Unit) { vm.run { reload() } }
    Action("Actualizar", enabled = !request.loading) { vm.run { reload() } }

    dashboard?.let { data ->
        val appointments = data.getJSONArray("appointments").items()
        val queries = data.getJSONArray("dtc_queries").items()
        Block {
            Text("${appointments.size} citas registradas")
            Text("${appointments.count { it.optString("estado") == "pendiente" }} pendientes")
            Text("${queries.size} consultas DTC")
        }
        if (appointments.isEmpty()) Text("No hay citas registradas.")
        appointments.forEach { item ->
            Block {
                Kicker("Cita #${item.optString("id")} · ${item.optString("estado")}")
                Text(item.optString("servicio_nombre"), style = MaterialTheme.typography.titleLarge)
                Text(item.optString("fecha_cita"))
                Text(item.optString("nombre"))
                Text(carLabel(item))
                Text("${item.optString("km_actual")} km")
                Text(item.optString("descripcion").ifBlank { "Sin observaciones adicionales." })
                TextButton(onClick = { open("tel:" + item.optString("telefono"), Intent.ACTION_DIAL) }) {
                    Text(item.optString("telefono"))
                }
                TextButton(onClick = { open("mailto:" + item.optString("email"), Intent.ACTION_SENDTO) }) {
                    Text(item.optString("email"))
                }
                if (item.optString("estado") == "pendiente") {
                    Action("Confirmar cita", !request.loading) {
                        action = AdminAction("adminAppointments", item.getInt("id"), "PUT", "Confirmar cita", "confirm")
                    }
                }
                if (item.optString("estado") in listOf("pendiente", "confirmada")) {
                    TextButton(enabled = !request.loading, onClick = {
                        action = AdminAction("adminAppointments", item.getInt("id"), "PUT", "Cancelar cita")
                    }) { Text("Cancelar cita") }
                }
                if (item.optString("estado") == "cancelada" && item.optString("cancelada_por") == "admin") {
                    TextButton(enabled = !request.loading, onClick = {
                        action = AdminAction("adminAppointments", item.getInt("id"), "DELETE", "Eliminar cita")
                    }) { Text("Eliminar cita") }
                }
            }
        }
        Kicker("Consultas DTC de clientes")
        if (queries.isEmpty()) Text("Todavía no se ha consultado ningún código DTC.")
        queries.forEach { query ->
            Block {
                Text(query.optString("codigo"), style = MaterialTheme.typography.titleLarge)
                Text(query.optString("nombre") + " · " + query.optString("consultado_en"))
                Text(query.optString("vehiculos").takeUnless { it == "null" }.orEmpty())
                TextButton(enabled = !request.loading, onClick = {
                    action = AdminAction("adminDtc", query.getInt("id"), "DELETE", "Eliminar consulta DTC")
                }) { Text("Eliminar consulta DTC") }
            }
        }
    }
    TextButton(enabled = !request.loading, onClick = {
        vm.run {
            vm.repository.change("logout", JSONObject())
            vm.setRole("guest")
            go("inicio")
        }
    }) { Text("Cerrar sesión") }

    action?.let { pending ->
        AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(pending.title) },
            text = { Text(if (pending.method == "DELETE") "Se eliminará este registro de forma permanente." else "La solicitud se actualizará en el panel del cliente.") },
            dismissButton = { TextButton(onClick = { action = null }) { Text("Volver") } },
            confirmButton = {
                TextButton(onClick = {
                    action = null
                    vm.run {
                        val body = json("id" to pending.id)
                        if (pending.action.isNotEmpty()) body.put("action", pending.action)
                        vm.repository.change(pending.route, body, pending.method)
                        reload()
                    }
                }) { Text(pending.title) }
            }
        )
    }
}

private data class AdminAction(
    val route: String,
    val id: Int,
    val method: String,
    val title: String,
    val action: String = ""
)

