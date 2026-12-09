package com.ulsa.deportes

import com.ulsa.deportes.BuildConfig

/**
 * Configuración centralizada de URLs de la API para desarrollo local y producción en la nube.
 * Utiliza BuildConfig con manejo seguro para inyectar dinámicamente las direcciones según el entorno.
 */
object ApiConfig {
    // Antes usaba 10.0.2.2, que es mi PC vista desde el emulador. Ahora mi backend está en la VM
    // de Azure. Si Azure le da otra IP a la VM, solo tengo que cambiar esta dirección.
    private const val AZURE_GATEWAY_URL = "https://52-237-175-192.sslip.io/"

    // Las dos apuntan a Azure. Para probar con mi PC pongo "http://10.0.2.2:4000/" en la de DEV.
    private const val DEV_GATEWAY_URL = AZURE_GATEWAY_URL
    private const val PROD_GATEWAY_URL = AZURE_GATEWAY_URL

    private const val DEV_HOME_URL = "https://androidbasics-auth-api.onrender.com/"
    private const val PROD_HOME_URL = "https://your-production-home-api-url.com/" // TODO: Configurar URL definitiva de producción

    /**
     * Indicador opcional para forzar modo producción.
     */
    var isProduction: Boolean = false

    val gatewayUrl: String
        get() {
            if (isProduction) return PROD_GATEWAY_URL
            return try {
                if (BuildConfig.DEBUG) DEV_GATEWAY_URL else PROD_GATEWAY_URL
            } catch (_: Exception) {
                DEV_GATEWAY_URL
            }
        }

    val homeUrl: String
        get() {
            if (isProduction) return PROD_HOME_URL
            return try {
                if (BuildConfig.DEBUG) DEV_HOME_URL else PROD_HOME_URL
            } catch (_: Exception) {
                DEV_HOME_URL
            }
        }
}
