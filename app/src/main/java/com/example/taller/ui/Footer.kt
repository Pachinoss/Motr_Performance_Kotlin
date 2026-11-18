package com.example.taller.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.taller.R
import com.example.taller.data.SITE

@Composable
internal fun Footer(
    go: (String) -> Unit,
    open: (String, String) -> Unit,
    signedIn: Boolean,
    admin: Boolean
) {
    var legal by rememberSaveable { mutableStateOf(false) }
    val accountRoute = if (admin) "admin" else if (signedIn) "vehicles" else "login"
    Column(
        Modifier.fillMaxWidth().background(Color(0xF5101115)).padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = Color.White.copy(alpha = .12f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(R.drawable.logo, "JADRIAN Motor Performance", Modifier.width(120.dp).height(48.dp))
            Spacer(Modifier.weight(1f))
            socialLinks.forEachIndexed { index, (url, title) ->
                val icon = when (index) {
                    0 -> R.drawable.ic_social_tiktok
                    1 -> R.drawable.ic_social_facebook
                    else -> R.drawable.ic_social_instagram
                }
                IconButton(
                    onClick = { open(url, Intent.ACTION_VIEW) },
                    modifier = Modifier.size(48.dp)
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = .18f)), CircleShape)
                        .background(Color.White.copy(alpha = .04f), CircleShape)
                ) {
                    Icon(painterResource(icon), "Abrir $title de Motor Performance", Modifier.size(19.dp), tint = Color.White)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FooterText("VISÍTANOS", bold = true, size = 10)
                FooterText("Av. Fuenlabrada 34 · Nave 33", size = 12)
                FooterText("Moraleja de Enmedio, Madrid", size = 12)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FooterText("LUNES A VIERNES", bold = true, size = 10)
                FooterText("9:30–14:00", size = 12)
                FooterText("16:00–18:00", size = 12)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            FooterLink("Llamar", { open("tel:$PHONE", Intent.ACTION_DIAL) })
            FooterLink("Cómo llegar", {
                open("geo:0,0?q=Avenida+Fuenlabrada+34+Nave+33+Moraleja+de+Enmedio+Madrid", Intent.ACTION_VIEW)
            })
            FooterLink("Correo", { open("mailto:$EMAIL", Intent.ACTION_SENDTO) })
            IconButton(onClick = { open("https://wa.me/34613987304", Intent.ACTION_VIEW) }, modifier = Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_social_whatsapp), "WhatsApp del taller", Modifier.size(22.dp), tint = Color(0xFF51D78B))
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = .12f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            FooterLink("Ayuda", { go("faq") })
            FooterLink("Mi cuenta", { go(accountRoute) })
            FooterLink(if (legal) "Legal −" else "Legal +", { legal = !legal })
        }
        if (legal) {
            legalLinks.forEach { (path, title) ->
                TextButton(onClick = { open(SITE + path, Intent.ACTION_VIEW) },
                    contentPadding = PaddingValues(horizontal = 0.dp)) {
                    FooterText(title, size = 12)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FooterText("© 2026 MOTOR PERFORMANCE\nCIF B93828846", modifier = Modifier.weight(1f), size = 10)
            FooterLink("Administración", { go(if (admin) "admin" else "adminLogin") })
        }
    }
}

@Composable
private fun FooterLink(text: String, click: () -> Unit) {
    TextButton(onClick = click, contentPadding = PaddingValues(horizontal = 4.dp), modifier = Modifier.heightIn(min = 48.dp)) {
        FooterText(text, bold = true, size = 12)
    }
}

@Composable
private fun FooterText(text: String, modifier: Modifier = Modifier, bold: Boolean = false, size: Int = 12) {
    Text(text, modifier, color = Color.White, fontSize = size.sp, lineHeight = (size + 6).sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
}
