package com.ulsa.deportes.ui.teamsSection.teamsAdmin.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.MyPermissions
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient

/**
 * Le pregunto al servidor qué puedo manejar cada vez que abro la pantalla.
 * Mientras llega, o si falla, no enseño los botones; el que de verdad da el permiso es el servidor.
 */
@Composable
fun rememberMyPermissions(): MyPermissions {
    val context = LocalContext.current
    val permissions by produceState(MyPermissions()) {
        value = try {
            TeamsApiClient.create(context).getMyPermissions()
        } catch (_: Exception) {
            MyPermissions()
        }
    }
    return permissions
}
