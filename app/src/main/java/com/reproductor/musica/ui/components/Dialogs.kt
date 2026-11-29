package com.reproductor.musica.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reproductor.musica.domain.model.PlaylistWithSongs
import com.reproductor.musica.ui.theme.LocalPalette

/**
 * =====================================================================
 * Diálogos (ventanitas emergentes) reutilizables
 * =====================================================================
 * - [TextInputDialog]    escribir un nombre (crear/renombrar lista).
 * - [ConfirmDialog]      "¿Seguro?" con Aceptar / Cancelar.
 * - [AddToPlaylistDialog] elegir a qué lista agregar una canción.
 *
 * Todos son "sin estado" hacia afuera: avisan con callbacks (onConfirm,
 * onDismiss…) y quien los muestra decide qué hacer y cuándo cerrarlos.
 */

/**
 * Diálogo para escribir un nombre (crear o renombrar una lista).
 *
 * @param initial     texto que aparece escrito al abrir (ej. el nombre actual).
 * @param confirmText texto del botón de confirmar ("Guardar", "Crear"…).
 * @param onConfirm   recibe el nombre escrito. El botón se desactiva si está vacío.
 */
@Composable
fun TextInputDialog(
    title: String,
    initial: String = "",
    confirmText: String = "Guardar",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    // Lo que el usuario va escribiendo (vive solo mientras el diálogo está abierto).
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                singleLine = true, label = { Text("Nombre") },
            )
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onConfirm(text) }) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Diálogo de confirmación genérico (ej. borrar una lista). */
@Composable
fun ConfirmDialog(title: String, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Aceptar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/**
 * "Agregar a lista": elige una lista existente o crea una nueva.
 * @param onPick     lista existente elegida (id).
 * @param onCreateNew nombre de la lista nueva a crear con la canción.
 */
@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
    onCreateNew: (String) -> Unit,
) {
    val palette = LocalPalette.current
    // true = el usuario tocó "Nueva lista…": se reemplaza este diálogo por el de escribir nombre.
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        TextInputDialog(
            title = "Nueva lista", confirmText = "Crear",
            onDismiss = { creating = false },
            onConfirm = { onCreateNew(it) },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar a lista") },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                // Primera fila: crear una lista nueva con esta canción.
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { creating = true }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Add, null, tint = palette.primary)
                        Text("Nueva lista…", color = palette.primary, modifier = Modifier.padding(start = 12.dp))
                    }
                }
                // Después: una fila por cada lista existente (fondo alternado).
                itemsIndexed(playlists, key = { _, p -> p.id }) { i, p ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(alternatingRowColor(i))
                            .clickable { onPick(p.id) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null, tint = palette.complementary)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(p.name, color = palette.text)
                            Text("${p.songs.size} canciones", color = palette.textSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}
