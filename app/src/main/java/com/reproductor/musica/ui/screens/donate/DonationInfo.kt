package com.reproductor.musica.ui.screens.donate

/**
 * =====================================================================
 * DonationInfo — DATOS PARA RECIBIR COLABORACIONES  ✏️ EDITAR AQUÍ
 * =====================================================================
 * Estos son los datos que ve el usuario en la pantalla "Colaborar".
 * Para cambiarlos, reemplazá los textos entre comillas y volvé a
 * compilar el APK. No hace falta tocar ningún otro archivo.
 *
 * - CBU: 22 números (con o sin espacios). La pantalla lo valida: si está
 *   mal tipeado, muestra un aviso en rojo.
 * - Mientras el CBU sea todo ceros, la pantalla avisa que los datos
 *   son de ejemplo (para no olvidarse de cargarlos).
 * - ALIAS, BANK y CUIT pueden quedar vacíos ("") y no se muestran.
 *
 * ⚠️ Revisá dos veces el CBU: un error hace que la plata vaya a otra cuenta
 *    o que el banco rechace la transferencia.
 */
object DonationInfo {

    /** Nombre del titular de la cuenta, tal como lo muestra el banco. */
    const val HOLDER = "Ruben Emilio Balcaza"

    /** CBU o CVU de 22 números. */
    const val CBU = "0000003100077581751731"
                    
    /** Alias de la cuenta (más fácil de recordar que el CBU). Vacío = no se muestra. */
    const val ALIAS = "emilioSK8"

    /** Banco o billetera virtual. Vacío = no se muestra. */
    const val BANK = "Mercado Pago"

    /** CUIT/CUIL del titular (opcional). Vacío = no se muestra. */
    const val CUIT = ""

    /** true cuando todavía están los datos de ejemplo (CBU todo en cero). */
    val isPlaceholder: Boolean get() = CBU.filter { it.isDigit() }.all { it == '0' }
}
