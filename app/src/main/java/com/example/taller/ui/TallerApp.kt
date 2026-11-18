package com.example.taller.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import coil.compose.AsyncImage
import com.example.taller.R
import com.example.taller.data.SITE
import com.example.taller.data.json
import com.example.taller.viewmodel.TallerViewModel
import kotlin.math.abs

internal val Red = Color(0xFFEB282F)
private val Background = Color(0xFF0A0A0C)
private val Panel = Color(0xFF17171B)
internal const val PHONE = "+34919515580"
internal const val EMAIL = "motorperformancemp@icloud.com"

@Composable
fun TallerApp(
    onRouteChanged: (String) -> Unit,
    onHomeScrolled: (Float) -> Unit,
    onHomeDragged: (Float) -> Unit,
    hoodOpen: Boolean,
    hoodAvailable: Boolean,
    onToggleHood: () -> Unit,
    vm: TallerViewModel = viewModel()
) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route ?: "inicio"
    LaunchedEffect(route) { onRouteChanged(route) }
    val signedIn by vm.signedIn.collectAsStateWithLifecycle()
    val admin by vm.admin.collectAsStateWithLifecycle()
    val request by vm.request.collectAsStateWithLifecycle()
    val open = externalAction()
    val snackbar = remember { SnackbarHostState() }
    var menu by rememberSaveable { mutableStateOf(false) }
    val accountRoute = when { admin -> "admin"; signedIn -> "vehicles"; else -> "login" }
    val go: (String) -> Unit = { destination ->
        vm.clearError()
        nav.navigate(destination) { launchSingleTop = true }
    }
    LaunchedEffect(request.error) {
        request.error?.let { message ->
            snackbar.showSnackbar(message, actionLabel = "Cerrar", withDismissAction = true)
            vm.clearError()
        }
    }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Red, onPrimary = Color.White, background = Background,
        surface = Panel, onSurface = Color(0xFFF5F5F5), onSurfaceVariant = Color(0xFFC4C4C8)
    )) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = { TallerTopBar(onHome = { go("inicio") }, onMenu = { menu = true }) },
            bottomBar = {
                if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                    TallerBottomBar(route, accountRoute) { destination ->
                        vm.clearError()
                        nav.navigate(destination) {
                            popUpTo("inicio") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                if (route == "inicio") {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SmallFloatingActionButton(
                            onClick = { open("https://wa.me/34613987304", Intent.ACTION_VIEW) },
                            containerColor = Color(0xFF087C45)
                        ) {
                            Icon(painterResource(R.drawable.ic_social_whatsapp), "Abrir WhatsApp del taller",
                                tint = Color.White, modifier = Modifier.size(23.dp))
                        }
                        SmallFloatingActionButton(onClick = { go("asistente") }, containerColor = Panel) {
                            Icon(painterResource(R.drawable.ic_chrome_help), "Abrir asistente",
                                tint = Color.White, modifier = Modifier.size(23.dp))
                        }
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                if (request.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                NavHost(nav, "inicio", Modifier.weight(1f)) {
                    composable("inicio") { Home(go, open, signedIn, admin, onHomeScrolled, onHomeDragged) }
                    composable("servicios") { Services(go) }
                    composable("contacto") { Contact(open) }
                    composable("faq") { Faq() }
                    composable("cita") { Booking(vm, go, hoodOpen, hoodAvailable, onToggleHood) }
                    composable("vehicles") { Account(vm, go) }
                    composable("login") { Auth("login", vm, go, open) }
                    composable("adminLogin") { Auth("adminLogin", vm, go, open) }
                    composable("admin") { Admin(vm, go) }
                    composable("register") { Auth("register", vm, go, open) }
                    composable("recuperar") { Auth("recuperar", vm, go, open) }
                    composable("asistente") { Assistant(vm) }
                }
            }
        }
        TallerMenu(menu, { menu = false }, route, signedIn, admin, go)
    }
}

@Composable
internal fun externalAction(): (String, String) -> Unit {
    val context = LocalContext.current
    return { address, action ->
        try {
            context.startActivity(Intent(action, Uri.parse(address)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una aplicación disponible para abrir este enlace.", Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 980.dp).fillMaxWidth().imePadding().padding(horizontal = 24.dp, vertical = 30.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp), content = content
        )
    }
}

@Composable
internal fun Kicker(text: String) {
    Text(text.uppercase(), color = Red, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
}

@Composable
internal fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
}

@Composable
internal fun Block(content: @Composable ColumnScope.() -> Unit) {
    Card(border = BorderStroke(1.dp, Color(0xFF323236)), colors = CardDefaults.cardColors(containerColor = Panel.copy(alpha = .94f))) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
internal fun Action(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, shape = MaterialTheme.shapes.extraSmall, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(text.uppercase(), fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
    }
}

@Composable
private fun Services(go: (String) -> Unit) = Page {
    Kicker("JADRIAN Motor Performance · Moraleja de Enmedio")
    Heading("Servicios de taller para tu coche")
    Text(SERVICES_INTRO)
    detailedServices.forEach { service ->
        Block {
            Kicker(service[0])
            Text(service[1], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(service[2])
            TextButton(onClick = { go("cita") }) { Text(service[3]) }
        }
    }
    Block {
        Text("¿No sabes qué servicio elegir?", style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = { go("faq") }) { Text("Preguntas frecuentes") }
        Action("Solicitar cita") { go("cita") }
    }
}

@Composable
private fun Faq() = Page {
    Kicker("JADRIAN Motor Performance")
    Heading("Preguntas frecuentes")
    faqGroups.forEach { (title, entries) ->
        Kicker(title)
        entries.forEach { (question, answer) ->
            var expanded by rememberSaveable { mutableStateOf(false) }
            Block {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(question + if (expanded) "  −" else "  +")
                }
                if (expanded) Text(answer)
            }
        }
    }
}




