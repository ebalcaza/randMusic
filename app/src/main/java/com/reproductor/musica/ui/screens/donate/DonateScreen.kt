package com.reproductor.musica.ui.screens.donate

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.domain.donation.Cbu
import com.reproductor.musica.ui.components.AppTopBar
import com.reproductor.musica.ui.components.GlassPanel
import com.reproductor.musica.ui.components.GradientScreen
import com.reproductor.musica.ui.theme.LocalPalette
import com.reproductor.musica.ui.theme.accentBrush

/**
 * =====================================================================
 * DonateScreen — "Colaborar" con el equipo de desarrollo
 * =====================================================================
 * RandMusic es libre y gratuito. Esta pantalla explica cómo colaborar
 * con una transferencia bancaria del monto que cada uno quiera.
 *
 * De arriba hacia abajo (un recuadro por sección):
 *  1. Agradecimiento: por qué colaborar (y que es voluntario).
 *  2. Datos para transferir: titular, CBU, alias, banco (con botones Copiar
 *     y Compartir).
 *  3. Cómo leer el CBU: el número separado en partes con explicación.
 *  4. Cómo hacer la transferencia: pasos.
 *  5. Monto libre.
 *  6. Seguridad: qué revisar antes de confirmar.
 *
 * Los DATOS se editan en [DonationInfo] (no acá).
 * La app NO hace transferencias ni maneja dinero: solo informa y copia
 * los datos para pegarlos en la app del banco.
 */
@Composable
fun DonateScreen(onBack: () -> Unit) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cbuValid = Cbu.isValid(DonationInfo.CBU)

    /** Copia un texto al portapapeles y avisa con un mensajito. */
    fun copy(label: String, text: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, "$label copiado", Toast.LENGTH_SHORT).show()
    }

    /** Texto con todos los datos, para copiar o compartir de una vez. */
    val allData = buildString {
        appendLine("Colaboración RandMusic")
        appendLine("Titular: ${DonationInfo.HOLDER}")
        appendLine("CBU/CVU: ${Cbu.clean(DonationInfo.CBU)}")
        if (DonationInfo.ALIAS.isNotBlank()) appendLine("Alias: ${DonationInfo.ALIAS}")
        if (DonationInfo.BANK.isNotBlank()) appendLine("Banco: ${DonationInfo.BANK}")
        if (DonationInfo.CUIT.isNotBlank()) appendLine("CUIT/CUIL: ${DonationInfo.CUIT}")
    }.trim()

    GradientScreen(mosaicSeed = 21) {
        AppTopBar(title = "Colaborar", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- 1. Agradecimiento ----------
            GlassPanel(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(palette.accentBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Favorite, null, tint = palette.onPrimary, modifier = Modifier.size(30.dp))
                }
                Text(
                    "RandMusic es libre y gratuito",
                    color = palette.text, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    "No tiene anuncios ni cobra nada. Si te gusta y querés ayudar a que siga " +
                        "creciendo, podés colaborar con el equipo de desarrollo con una transferencia " +
                        "bancaria del monto que quieras. Todo aporte, grande o chico, es bienvenido. ¡Gracias!",
                    color = palette.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            // Aviso para el desarrollador si todavía no cargó los datos reales.
            if (DonationInfo.isPlaceholder) {
                Notice("Datos de ejemplo: todavía no se cargó el CBU real del equipo.", isError = false)
            } else if (!cbuValid) {
                Notice("El CBU cargado parece tener un error. No transfieras hasta que se corrija.", isError = true)
            }

            // ---------- 2. Datos para transferir ----------
            GlassPanel(Modifier.fillMaxWidth(), title = "Datos para transferir") {
                DataRow("Titular", DonationInfo.HOLDER)
                DataRow(
                    label = if (Cbu.isVirtual(DonationInfo.CBU)) "CVU" else "CBU",
                    value = Cbu.format(DonationInfo.CBU),
                    monospace = true,
                    onCopy = { copy("CBU", Cbu.clean(DonationInfo.CBU)) },
                )
                if (DonationInfo.ALIAS.isNotBlank()) {
                    DataRow("Alias", DonationInfo.ALIAS, onCopy = { copy("Alias", DonationInfo.ALIAS) })
                }
                if (DonationInfo.BANK.isNotBlank()) DataRow("Banco", DonationInfo.BANK)
                if (DonationInfo.CUIT.isNotBlank()) DataRow("CUIT/CUIL", DonationInfo.CUIT)

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { copy("Datos", allData) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    ) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(18.dp))
                        Text("Copiar todo", Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            // Abre el menú "Compartir" de Android (WhatsApp, mail, notas…).
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, allData)
                            }
                            context.startActivity(Intent.createChooser(send, "Compartir datos"))
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.complementary),
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                        Text("Compartir", Modifier.padding(start = 6.dp))
                    }
                }
            }

            // ---------- 3. Cómo leer el CBU ----------
            GlassPanel(Modifier.fillMaxWidth(), title = "¿Qué es el CBU?") {
                Paragraph(
                    "El CBU (Clave Bancaria Uniforme) es el número de 22 cifras que identifica una " +
                        "cuenta en Argentina. Si empieza con 000 se llama CVU y es de una billetera " +
                        "virtual (como Mercado Pago o Ualá): se transfiere exactamente igual."
                )
                Cbu.parts(DonationInfo.CBU)?.let { p ->
                    Spacer(Modifier.height(10.dp))
                    CbuPart(p.bank, "Banco", "Código de 3 números de la entidad.", palette.primary)
                    CbuPart(p.branch, "Sucursal", "Sucursal donde se abrió la cuenta.", palette.complementary)
                    CbuPart(p.check1, "Verificador", "Control automático del primer bloque.", palette.textSecondary)
                    CbuPart(p.account, "Cuenta", "Número de la cuenta (13 cifras).", palette.primary)
                    CbuPart(p.check2, "Verificador", "Control automático del segundo bloque.", palette.textSecondary)
                }
                Spacer(Modifier.height(8.dp))
                Paragraph(
                    "Los dígitos verificadores sirven para detectar errores de tipeo: si te " +
                        "equivocás en un número, el banco te avisa. Por eso conviene COPIAR y PEGAR " +
                        "el CBU en lugar de escribirlo. El alias es una forma más fácil de recordar " +
                        "la misma cuenta: podés usar uno u otro."
                )
            }

            // ---------- 4. Cómo transferir ----------
            GlassPanel(Modifier.fillMaxWidth(), title = "Cómo hacer la transferencia") {
                listOf(
                    "Tocá \"Copiar\" al lado del CBU o del alias.",
                    "Abrí la app de tu banco o billetera virtual (o el homebanking).",
                    "Entrá a \"Transferir\" y elegí \"Nuevo destinatario\" o \"A otra cuenta\".",
                    "Pegá el CBU o el alias y tocá \"Continuar\".",
                    "Revisá que el titular que muestra tu banco sea ${DonationInfo.HOLDER}.",
                    "Escribí el monto que quieras aportar y confirmá.",
                ).forEachIndexed { i, step -> Step(i + 1, step) }
            }

            // ---------- 5. Monto libre ----------
            GlassPanel(Modifier.fillMaxWidth(), title = "¿Cuánto aportar?") {
                Paragraph(
                    "Lo que quieras. No hay monto mínimo ni obligación: la app es y seguirá siendo " +
                        "gratuita para todos. Las colaboraciones ayudan a dedicar más tiempo a nuevas " +
                        "funciones y mejoras."
                )
            }

            // ---------- 6. Seguridad ----------
            GlassPanel(Modifier.fillMaxWidth(), title = "Para tu seguridad") {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Shield, null, tint = palette.primary, modifier = Modifier.size(20.dp))
                    Paragraph(
                        "Antes de confirmar, verificá el nombre del titular. El equipo de RandMusic " +
                            "nunca te va a pedir claves, códigos de seguridad ni datos de tu tarjeta. " +
                            "La app no hace transferencias: solo te muestra los datos.",
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Una fila de dato: etiqueta arriba, valor abajo y botón Copiar opcional. */
@Composable
private fun DataRow(label: String, value: String, monospace: Boolean = false, onCopy: (() -> Unit)? = null) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = palette.textSecondary, fontSize = 12.sp)
            Text(
                value, color = palette.text, fontSize = if (monospace) 15.sp else 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            )
        }
        if (onCopy != null) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, "Copiar $label", tint = palette.primary)
            }
        }
    }
}

/** Una parte del CBU con su color, nombre y explicación. */
@Composable
private fun CbuPart(digits: String, name: String, help: String, color: Color) {
    val palette = LocalPalette.current
    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            digits, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(color.copy(alpha = 0.15f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        Column(Modifier.padding(start = 10.dp)) {
            Text(name, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(help, color = palette.textSecondary, fontSize = 12.sp)
        }
    }
}

/** Paso numerado de una lista de instrucciones. */
@Composable
private fun Step(n: Int, text: String) {
    val palette = LocalPalette.current
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text("$n", color = palette.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, color = palette.text, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Párrafo de texto explicativo. */
@Composable
private fun Paragraph(text: String, modifier: Modifier = Modifier) {
    Text(text, color = LocalPalette.current.textSecondary, fontSize = 14.sp, modifier = modifier)
}

/** Aviso destacado (amarillo informativo o rojo de error). */
@Composable
private fun Notice(text: String, isError: Boolean) {
    val color = if (isError) Color(0xFFFF5252) else Color(0xFFFFC107)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Warning, null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, color = LocalPalette.current.text, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}
