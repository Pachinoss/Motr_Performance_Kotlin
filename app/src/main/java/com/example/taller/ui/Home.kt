package com.example.taller.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private val HomeTextShadow = Shadow(Color.Black.copy(alpha = .92f), Offset(0f, 2f), 8f)

@Composable
internal fun Home(
    go: (String) -> Unit,
    open: (String, String) -> Unit,
    signedIn: Boolean,
    admin: Boolean,
    onHomeScrolled: (Float) -> Unit,
    onHomeDragged: (Float) -> Unit
) {
    val scroll = rememberScrollState()
    LaunchedEffect(scroll) {
        snapshotFlow {
            val distance = scroll.maxValue
            if (distance in 1 until Int.MAX_VALUE) scroll.value.toFloat() / distance else 0f
        }.collect { onHomeScrolled(it) }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sectionHeight = maxHeight.coerceAtLeast(620.dp)
        val wide = maxWidth >= 640.dp
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Column(
                Modifier.fillMaxWidth().height(sectionHeight).padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                HomeEyebrow("Taller de automoción")
                Spacer(Modifier.height(12.dp))
                val headline = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (wide) 60.sp else 36.sp,
                    lineHeight = if (wide) 64.sp else 40.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (-.8).sp,
                    shadow = HomeTextShadow
                )
                Text("MOTOR", color = Color.White, style = headline)
                Text("PERFORMANCE", color = Color.White, style = headline.copy(drawStyle = Stroke(width = 1.5f)))

                // Esta zona queda libre para ver y girar el coche, sin tarjetas encima.
                Box(Modifier.fillMaxWidth().weight(1f).pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var previous = down.position
                        var horizontal = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                            val distance = pointer.position - down.position
                            if (abs(distance.x) > viewConfiguration.touchSlop && abs(distance.x) > abs(distance.y)) {
                                horizontal = true
                            }
                            if (horizontal) onHomeDragged((pointer.position.x - previous.x) * 180f / size.width.coerceAtLeast(1))
                            previous = pointer.position
                        } while (event.changes.any { it.pressed })
                    }
                })

                HomeText(HOME_INTRO, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp))
                Spacer(Modifier.height(20.dp))
                HomeActions("Ver servicios", { go("servicios") }, "Pedir cita", { go("cita") })
                Spacer(Modifier.height(14.dp))
                HomeText("Desliza para explorar el taller ↓", style = MaterialTheme.typography.labelSmall)
            }

            // El fondo continúa siendo la escena 3D; no hay un manto oscuro sobre el coche.
            Column(Modifier.fillMaxWidth().height(sectionHeight).padding(vertical = 28.dp)) {
                Column(Modifier.padding(horizontal = 24.dp)) {
                    HomeEyebrow("Transformamos rendimiento")
                    Spacer(Modifier.height(12.dp))
                    HomeText("Servicios para tu coche\nen Moraleja de Enmedio.",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 34.sp))
                }
                Spacer(Modifier.weight(1f))
                LazyRow(
                    Modifier.fillMaxWidth().height(160.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(homeServices) { index, service ->
                        HomeServiceCard(index, service.first, service.second) { go("servicios") }
                    }
                }
                TextButton(onClick = { go("servicios") }, modifier = Modifier.padding(start = 12.dp)) {
                    HomeText("Todos los servicios  →", style = MaterialTheme.typography.labelLarge)
                }
            }

            Column(Modifier.fillMaxWidth().height(sectionHeight).padding(horizontal = 24.dp, vertical = 36.dp)) {
                HomeEyebrow("Tu taller de referencia")
                Spacer(Modifier.height(12.dp))
                HomeText("Tu coche,\nen buenas manos.",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, lineHeight = 38.sp))
                Spacer(Modifier.weight(1f))
                HomeText("Cuéntanos qué le pasa a tu vehículo y solicita información sobre el presupuesto. Estamos aquí para ayudarte.",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp))
                Spacer(Modifier.height(20.dp))
                HomeActions("Contactar", { go("contacto") }, "Pedir cita", { go("cita") })
            }

            Footer(go, open, signedIn, admin)
        }
    }
}

@Composable
private fun HomeEyebrow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(Modifier.width(20.dp), color = Red, thickness = 2.dp)
        HomeText(text.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun HomeText(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyMedium) {
    Text(text, modifier, color = Color.White, style = style.copy(shadow = HomeTextShadow))
}

@Composable
private fun HomeActions(first: String, onFirst: () -> Unit, second: String, onSecond: () -> Unit) {
    Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = onFirst, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Red, contentColor = Color.White)) {
            Text(first, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        OutlinedButton(onClick = onSecond, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color.White.copy(alpha = .48f)),
            contentPadding = PaddingValues(horizontal = 12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
            HomeText(second, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun HomeServiceCard(index: Int, title: String, detail: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.width(276.dp).fillMaxHeight(), shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = .18f)),
        colors = CardDefaults.cardColors(containerColor = Color(0xEB15171C))) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0${index + 1}", color = Red, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("↗", color = Color.White, fontSize = 18.sp)
            }
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(detail, color = Color.White.copy(alpha = .88f), style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}
