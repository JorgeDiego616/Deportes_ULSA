package com.ulsa.deportes.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.ulsa.deportes.R

/**
 * La uso en lugar de AsyncImage en todas las pantallas. Es igual, pero si la imagen viene
 * vacía, todavía está cargando o falla, enseña mi imagen de respaldo en vez de un hueco.
 * Así la imagen de respaldo se cambia en un solo lugar, como los textos en strings.xml.
 */
@Composable
fun AppImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val placeholder = painterResource(R.drawable.img_placeholder)
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        placeholder = placeholder, // mientras carga
        error = placeholder, // si no se pudo cargar
        fallback = placeholder // si la dirección viene vacía o nula
    )
}
