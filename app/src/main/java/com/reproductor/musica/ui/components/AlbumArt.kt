package com.reproductor.musica.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.reproductor.musica.R

/**
 * Portada de un disco.
 * Si el disco no tiene imagen (o no se puede leer), muestra la imagen
 * predeterminada de un disco compacto (res/drawable/ic_cd_default.xml).
 *
 * Coil carga la imagen en segundo plano y la guarda en caché.
 *
 * @param artUri dirección de la portada (content://media/external/audio/albumart/ID).
 */
@Composable
fun AlbumArt(
    artUri: String?,
    modifier: Modifier = Modifier,
    size: Dp? = 56.dp,
    cornerRadius: Dp = 8.dp,
) {
    val cd = painterResource(R.drawable.ic_cd_default)
    AsyncImage(
        model = artUri,
        contentDescription = "Portada del disco",
        placeholder = cd,
        error = cd,     // sin portada → imagen del CD
        fallback = cd,  // artUri nulo → imagen del CD
        contentScale = ContentScale.Crop,
        modifier = (if (size != null) modifier.size(size) else modifier)
            .clip(RoundedCornerShape(cornerRadius)),
    )
}
