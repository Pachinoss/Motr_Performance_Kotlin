package com.example.taller.ui

import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taller.data.SITE
import com.example.taller.data.json
import com.example.taller.viewmodel.TallerViewModel
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun Field(label: String, value: String, change: (String) -> Unit,
                   type: KeyboardType = KeyboardType.Text, limit: Int = 100, lines: Int = 1) {
    OutlinedTextField(
        value, { if (it.length <= limit) change(it) }, Modifier.fillMaxWidth(),
        label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = type),
        singleLine = lines == 1, minLines = lines,
        visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None
    )
}

@Composable
internal fun Check(label: String, checked: Boolean, enabled: Boolean = true, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(label, Modifier.padding(start = 12.dp))
    }
}

@Composable
internal fun ContactDetails(open: (String, String) -> Unit) {
    Kicker("Contacto")
    Text("Avenida Fuenlabrada 34 · Nave 33\nMoraleja de Enmedio, Madrid")
    Text("Horario · lunes a viernes\n9:30–14:00 y 16:00–18:00")
    TextButton(onClick = { open("tel:$PHONE", Intent.ACTION_DIAL) }) { Text("Llamar al 919 515 580") }
    TextButton(onClick = { open("mailto:$EMAIL", Intent.ACTION_SENDTO) }) { Text(EMAIL) }
}

@Composable
internal fun Contact(open: (String, String) -> Unit) = Page {
    var treatment by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var surname by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var privacy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }

    Kicker("Contacto")
    Heading("Hablemos de\ntu coche.")
    Block {
        Kicker("01 · Datos de contacto")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Sr.", "Sra.").forEach { value ->
                FilterChip(selected = treatment == value, onClick = { treatment = value }, label = { Text(value) })
            }
        }
        Field("Nombre", name, { name = it })
        Field("Apellido", surname, { surname = it })
        Field("Teléfono de contacto", phone, { phone = it }, KeyboardType.Phone, 20)
        Field("Correo electrónico", email, { email = it }, KeyboardType.Email)
        Field("Asunto", subject, { subject = it }, limit = 150)
        Field("Mensaje", message, { message = it }, limit = 3000, lines = 4)
        Text("La consulta se abrirá en tu aplicación de correo para que puedas revisarla y enviarla.")
        Privacy(open)
        Check("He leído la política de privacidad.", privacy) { privacy = it }
        FormError(error)
        Action("Preparar correo") {
            error = when {
                listOf(treatment, name, surname, subject, message).any { it.isBlank() } -> "Completa todos los campos."
                !validPhone(phone) -> "Introduce un teléfono válido."
                !validEmail(email) -> "Introduce un correo electrónico válido."
                !privacy -> "Confirma que has leído la política de privacidad."
                else -> ""
            }
            if (error.isEmpty()) {
                val body = "$treatment $name $surname\n$phone · $email\n\n$message"
                open("mailto:$EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}", Intent.ACTION_SENDTO)
            }
        }
    }
    ContactDetails(open)
}

@Composable
internal fun Privacy(open: (String, String) -> Unit, terms: Boolean = false) {
    TextButton(onClick = { open(SITE + "privacidad", Intent.ACTION_VIEW) }) { Text("Política de privacidad") }
    if (terms) TextButton(onClick = { open(SITE + "terminos", Intent.ACTION_VIEW) }) { Text("Términos y condiciones") }
}

@Composable
internal fun Auth(mode: String, vm: TallerViewModel, go: (String) -> Unit, open: (String, String) -> Unit) = Page {
    val register = mode == "register"
    val recovery = mode == "recuperar"
    val admin = mode == "adminLogin"
    val loading by vm.request.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var privacy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }
    var success by rememberSaveable { mutableStateOf("") }
    val title = when (mode) {
        "register" -> "Crear cuenta"
        "recuperar" -> "Recuperar acceso"
        "adminLogin" -> "Acceso de administración"
        else -> "Iniciar sesión"
    }

    Kicker("Mi cuenta")
    Heading(title)
    Block {
        if (success.isNotEmpty()) {
            Text(success)
            Action("Iniciar sesión") { go("login") }
        } else {
            if (register) {
                Field("Nombre completo", name, { name = it })
                Field("Teléfono", phone, { phone = it }, KeyboardType.Phone, 20)
            }
            Field(
                if (admin) "Usuario de administración" else "Correo electrónico",
                email, { email = it }, if (admin) KeyboardType.Text else KeyboardType.Email
            )
            if (!recovery) Field("Contraseña", password, { password = it }, KeyboardType.Password, 72)
            if (register) {
                Field("Confirmar contraseña", confirmation, { confirmation = it }, KeyboardType.Password, 72)
                Privacy(open, terms = true)
                Check("He leído la política de privacidad y acepto los términos de uso.", privacy) { privacy = it }
            }
            FormError(error)
            Action(if (recovery) "Enviar enlace" else title, enabled = !loading.loading) {
                error = when {
                    admin && email.isBlank() -> "Introduce tu usuario de administración."
                    !admin && !validEmail(email) -> "Introduce un correo electrónico válido."
                    !recovery && password.isEmpty() -> "Introduce tu contraseña."
                    register && (name.isBlank() || !validPhone(phone)) -> "Revisa el nombre y el teléfono."
                    register && (password.length < 8 || password.toByteArray().size > 72) -> "Usa una contraseña de al menos 8 caracteres y hasta 72 bytes."
                    register && password != confirmation -> "Las contraseñas no coinciden."
                    register && !privacy -> "Confirma que has leído y aceptado las condiciones."
                    else -> ""
                }
                if (error.isEmpty()) vm.run {
                    when (mode) {
                        "register" -> {
                            vm.repository.change("register", json("nombre" to name.trim(), "telefono" to phone.trim(),
                                "email" to email.trim(), "password" to password, "pass_conf" to confirmation))
                            password = ""
                            confirmation = ""
                            success = "Registro exitoso. Ya puedes iniciar sesión y añadir tu vehículo."
                        }
                        "recuperar" -> {
                            val result = vm.repository.change("forgotPassword", json("email" to email.trim()))
                            success = result.optString("message", "Si el correo está registrado, recibirás un enlace de recuperación.")
                        }
                        "adminLogin" -> {
                            vm.repository.change("adminLogin", json("username" to email.trim(), "password" to password))
                            password = ""
                            vm.setRole("admin")
                            go("admin")
                        }
                        else -> {
                            vm.repository.change("login", json("email" to email.trim(), "password" to password))
                            password = ""
                            vm.setSignedIn(true)
                            go("vehicles")
                        }
                    }
                }
            }
        }
    }
    if (mode == "login") {
        TextButton(onClick = { go("recuperar") }) { Text("¿Has olvidado tu contraseña?") }
        TextButton(onClick = { go("register") }) { Text("Crear una cuenta") }
        TextButton(onClick = { go("adminLogin") }) { Text("Acceso de administración") }
    }
}

@Composable
internal fun Assistant(vm: TallerViewModel) = Page {
    var draft by rememberSaveable { mutableStateOf("") }
    var history by remember { mutableStateOf(emptyList<String>()) }
    val request by vm.request.collectAsStateWithLifecycle()
    Kicker("Motor Performance")
    Heading("Asistente")
    history.forEachIndexed { index, message ->
        Block {
            Kicker(if (index % 2 == 0) "Tú" else "Asistente")
            Text(message)
        }
    }
    Field("Escribe tu consulta", draft, { draft = it }, limit = 800, lines = 2)
    Action("Enviar", enabled = draft.isNotBlank() && !request.loading) {
        val message = draft.trim()
        vm.run {
            val recent = JSONArray()
            history.takeLast(6).forEachIndexed { index, item ->
                recent.put(json("role" to if (index % 2 == 0) "user" else "assistant", "content" to item))
            }
            val result = vm.repository.change("assistant", json("message" to message, "history" to recent))
            val answer = result.optString("text")
            check(answer.isNotBlank()) { "No se recibió una respuesta del asistente." }
            history = history + listOf(message, answer)
            draft = ""
        }
    }
}

@Composable
internal fun FormError(error: String) {
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
}

internal fun validEmail(value: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches()
internal fun validPhone(value: String): Boolean = value.count(Char::isDigit) in 7..15 && value.all { it.isDigit() || it in "+ ()-." }



