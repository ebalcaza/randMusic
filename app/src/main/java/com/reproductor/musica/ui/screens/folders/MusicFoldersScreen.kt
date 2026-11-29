package com.reproductor.musica.ui.screens.folders

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reproductor.musica.ui.components.AppTopBar
import com.reproductor.musica.ui.components.GlassPanel
import com.reproductor.musica.ui.components.GradientScreen
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * MusicFoldersScreen — carpetas donde buscar música DSD
 * =====================================================================
 * Android no reconoce los archivos DSD (.dsf / .dff), así que no aparecen
 * solos en la biblioteca. Acá el usuario elige con el selector de Android
 * las carpetas donde los guarda; la app pide permiso PERMANENTE de lectura
 * (takePersistableUriPermission) y las recorre en cada escaneo.
 *
 * Los demás formatos (mp3, flac, wav, ogg, m4a...) se encuentran solos:
 * no hace falta agregar carpetas para ellos.
 *
 * @param folders   URIs guardadas.
 * @param dsdCount  canciones DSD encontradas (para mostrar el resultado).
 */
@Composable
fun MusicFoldersScreen(
    folders: List<String>,
    dsdCount: Int,
    isLoading: Boolean,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPalette.current
    val context = LocalContext.current

    // Selector de carpetas del sistema. Devuelve null si el usuario cancela.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            // Permiso que sobrevive a reinicios del teléfono.
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onAdd(uri.toString())
        }
    }

    GradientScreen(mosaicSeed = 11) {
        AppTopBar(title = "Carpetas de música", subtitle = "Para archivos DSD (.dsf / .dff)", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassPanel(Modifier.fillMaxWidth(), title = "¿Para qué sirve?") {
                Text(
                    "Android no reconoce los archivos DSD (calidad SACD), así que no aparecen solos. " +
                        "Elegí las carpetas donde los guardás y RandMusic los va a buscar ahí " +
                        "(también en las subcarpetas).\n\n" +
                        "MP3, FLAC, WAV, OGG, M4A y demás se encuentran solos: no hace falta agregarlos.",
                    color = palette.text, fontSize = 14.sp,
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    "El DSD se convierte a PCM de alta resolución (88,2 kHz) para reproducirlo. " +
                        "Funcionan el ecualizador, el amplificador y el visualizador. " +
                        "No se admite DSD comprimido (DST).",
                    color = palette.textSecondary, fontSize = 12.sp,
                )
            }

            GlassPanel(Modifier.fillMaxWidth(), title = "Carpetas elegidas") {
                if (folders.isEmpty()) {
                    Text("Todavía no elegiste ninguna carpeta.", color = palette.textSecondary, fontSize = 14.sp)
                }
                folders.forEach { uri ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Folder, null, tint = palette.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            readableName(uri), color = palette.text, fontSize = 15.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = {
                            runCatching {
                                context.contentResolver.releasePersistableUriPermission(
                                    Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                )
                            }
                            onRemove(uri)
                        }) {
                            Icon(Icons.Default.Delete, "Quitar carpeta", tint = palette.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.size(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLoading) {
                        CircularProgressIndicator(color = palette.primary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Buscando música…", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        Text(
                            "Canciones DSD encontradas: $dsdCount",
                            color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Button(
                onClick = { picker.launch(null) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            ) {
                Icon(Icons.Default.CreateNewFolder, null)
                Spacer(Modifier.width(8.dp))
                Text("Agregar carpeta")
            }
        }
    }
}

/** "content://…/tree/primary%3AMusic%2FDSD" → "Memoria interna / Music/DSD". */
private fun readableName(uri: String): String = runCatching {
    val id = DocumentsContract.getTreeDocumentId(Uri.parse(uri)) // "primary:Music/DSD"
    val volume = id.substringBefore(':')
    val path = id.substringAfter(':', "").ifEmpty { "(raíz)" }
    val where = if (volume == "primary") "Memoria interna" else "Tarjeta $volume"
    "$where / $path"
}.getOrDefault(uri)
