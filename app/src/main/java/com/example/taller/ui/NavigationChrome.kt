package com.example.taller.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.example.taller.R

private val ChromeBackground = Color(0xFF0B0B0E)
private val ChromeMuted = Color(0xFFA5A5AE)

@Composable
internal fun TallerTopBar(onHome: () -> Unit, onMenu: () -> Unit) {
    Surface(color = ChromeBackground, shadowElevation = 3.dp) {
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 86.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f).heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClickLabel = "Ir al inicio", onClick = onHome)
                        .semantics(mergeDescendants = true) { contentDescription = "Motor Performance. Ir al inicio" },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = R.drawable.logo,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.width(96.dp).height(48.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "MOTOR", color = Color.White, fontSize = 20.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 1.2.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "PERFORMANCE", color = Red, fontSize = 15.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = .25.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1C1C22),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = .09f))
                ) {
                    IconButton(onClick = onMenu, modifier = Modifier.size(48.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_chrome_menu),
                            contentDescription = "Abrir menú", tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = .07f))
        }
    }
}

private data class NavigationItem(val route: String, val title: String, val icon: Int)

@Composable
internal fun TallerBottomBar(route: String, accountRoute: String, onNavigate: (String) -> Unit) {
    val items = listOf(
        NavigationItem("inicio", "Inicio", R.drawable.ic_nav_home),
        NavigationItem("servicios", "Servicios", R.drawable.ic_nav_services),
        NavigationItem("cita", "Citas", R.drawable.ic_nav_calendar),
        NavigationItem("contacto", "Contacto", R.drawable.ic_nav_contact),
        NavigationItem(accountRoute, "Cuenta", R.drawable.ic_nav_account)
    )
    // La barra incluye su propio espacio para la navegación del sistema Android.
    Box(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, ChromeBackground.copy(alpha = .95f))))
            .navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFA17171C),
            border = BorderStroke(1.dp, Color.White.copy(alpha = .10f)),
            shadowElevation = 14.dp
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = if (item.route == accountRoute) {
                        route in listOf("login", "register", "recuperar", "vehicles", "admin", "adminLogin")
                    } else route == item.route
                    val background by animateColorAsState(
                        if (selected) Red.copy(alpha = .12f) else Color.Transparent,
                        animationSpec = tween(180), label = "Fondo de ${item.title}"
                    )
                    val iconBackground by animateColorAsState(
                        if (selected) Red else Color.Transparent,
                        animationSpec = tween(180), label = "Icono de ${item.title}"
                    )
                    val iconScale by animateFloatAsState(
                        if (selected) 1.06f else 1f,
                        animationSpec = tween(180), label = "Selección de ${item.title}"
                    )
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(19.dp)).background(background)
                            .selectable(selected, role = Role.Tab, onClick = { onNavigate(item.route) })
                            .heightIn(min = 64.dp).padding(horizontal = 2.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            Modifier.width(42.dp).height(30.dp).clip(RoundedCornerShape(11.dp))
                                .background(iconBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(item.icon), contentDescription = null,
                                tint = if (selected) Color.White else ChromeMuted,
                                modifier = Modifier.size(21.dp).graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            )
                        }
                        Text(
                            item.title, fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else ChromeMuted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private data class MenuItem(val route: String, val title: String, val detail: String, val icon: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TallerMenu(
    visible: Boolean,
    onDismiss: () -> Unit,
    route: String,
    signedIn: Boolean,
    admin: Boolean,
    onNavigate: (String) -> Unit
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val explore = listOf(
        MenuItem("inicio", "Inicio", "Descubre Motor Performance", R.drawable.ic_nav_home),
        MenuItem("servicios", "Servicios", "Mantenimiento, diagnosis y rendimiento", R.drawable.ic_nav_services),
        MenuItem("cita", "Reservar cita", "El siguiente paso para tu coche", R.drawable.ic_nav_calendar),
        MenuItem("contacto", "Contacto", "Encuéntranos o habla con el taller", R.drawable.ic_nav_contact),
        MenuItem("faq", "Preguntas frecuentes", "Resolvemos tus dudas", R.drawable.ic_chrome_help),
        MenuItem("asistente", "Asistente del taller", "Orientación para tu próxima visita", R.drawable.ic_chrome_help)
    )
    val account = when {
        admin -> listOf(MenuItem("admin", "Panel del taller", "Gestiona citas y consultas", R.drawable.ic_chrome_shield))
        signedIn -> listOf(MenuItem("vehicles", "Mi cuenta", "Tus vehículos, citas y perfil", R.drawable.ic_nav_account))
        else -> listOf(
            MenuItem("login", "Iniciar sesión", "Entra en tu área de cliente", R.drawable.ic_nav_account),
            MenuItem("register", "Crear cuenta", "Tu coche, siempre a mano", R.drawable.ic_chrome_add_account),
            MenuItem("adminLogin", "Administración", "Acceso del equipo del taller", R.drawable.ic_chrome_shield)
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = Color(0xFF111115), contentColor = Color.White,
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 8.dp).width(36.dp).height(4.dp)
                .clip(CircleShape).background(Color.White.copy(alpha = .22f)))
        }
    ) {
        val menuView = LocalView.current
        SideEffect {
            // El menú es oscuro aunque el teléfono use el modo claro.
            val window = (menuView.parent as? DialogWindowProvider)?.window
            if (window != null) menuView.post {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("A TU MEDIDA", color = Red, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("Tu próximo destino", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_chrome_close), "Cerrar menú", tint = ChromeMuted)
                }
            }
            Spacer(Modifier.height(8.dp))
            MenuSection("EXPLORA EL TALLER", explore, route, onDismiss, onNavigate)
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color.White.copy(alpha = .08f))
            Spacer(Modifier.height(10.dp))
            MenuSection(if (admin) "EQUIPO MOTOR PERFORMANCE" else "TU ESPACIO", account, route, onDismiss, onNavigate)
            Spacer(Modifier.height(18.dp))
            Text("MORALEJA DE ENMEDIO · MADRID", color = ChromeMuted, fontSize = 10.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun MenuSection(
    title: String,
    items: List<MenuItem>,
    currentRoute: String,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit
) {
    Text(title, color = ChromeMuted, fontSize = 10.sp, letterSpacing = 1.3.sp,
        fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp, bottom = 5.dp))
    items.forEach { item ->
        val selected = currentRoute == item.route || item.route == "login" && currentRoute == "recuperar"
        val background by animateColorAsState(
            if (selected) Red.copy(alpha = .12f) else Color.Transparent,
            animationSpec = tween(180), label = "Destino ${item.title}"
        )
        Surface(
            onClick = { onDismiss(); onNavigate(item.route) },
            shape = RoundedCornerShape(18.dp), color = background,
            border = if (selected) BorderStroke(1.dp, Red.copy(alpha = .30f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.heightIn(min = 66.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(item.icon), null, tint = if (selected) Red else Color(0xFFD0D0D8),
                    modifier = Modifier.size(23.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(item.detail, fontSize = 11.sp, color = ChromeMuted, maxLines = 2)
                }
                Spacer(Modifier.width(8.dp))
                Icon(painterResource(R.drawable.ic_chrome_chevron), null,
                    tint = if (selected) Red else ChromeMuted, modifier = Modifier.size(17.dp))
            }
        }
    }
}
