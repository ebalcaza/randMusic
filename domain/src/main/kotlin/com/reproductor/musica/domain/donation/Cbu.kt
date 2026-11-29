package com.reproductor.musica.domain.donation

/**
 * =====================================================================
 * Cbu — reglas del CBU / CVU argentino (Clave Bancaria Uniforme)
 * =====================================================================
 * El CBU identifica una cuenta bancaria en Argentina. Tiene 22 números
 * divididos en 2 bloques, y cada bloque termina en un dígito
 * "verificador" que se calcula con los anteriores (sirve para detectar
 * errores de tipeo):
 *
 *   Bloque 1 (8 números):  BBB SSSS V
 *                          │   │    └ verificador del bloque 1
 *                          │   └───── sucursal (4)
 *                          └───────── banco (3)
 *   Bloque 2 (14 números): CCCCCCCCCCCCC V
 *                          │             └ verificador del bloque 2
 *                          └────────────── número de cuenta (13)
 *
 * Si empieza con "000" es un **CVU**: cuenta de una billetera virtual
 * (Mercado Pago, Ualá, etc.). Se transfiere igual que a un CBU.
 *
 * Lo usa la pantalla "Colaborar" para mostrar el CBU separado en partes
 * y avisar si quedó mal cargado.
 */
object Cbu {

    /** Cantidad de números de un CBU/CVU. */
    const val LENGTH = 22

    /** Pesos oficiales para calcular cada dígito verificador. */
    private val WEIGHTS_BLOCK_1 = intArrayOf(7, 1, 3, 9, 7, 1, 3)
    private val WEIGHTS_BLOCK_2 = intArrayOf(3, 9, 7, 1, 3, 9, 7, 1, 3, 9, 7, 1, 3)

    /** Las partes de un CBU, ya separadas (ver el dibujo de arriba). */
    data class Parts(
        val bank: String,
        val branch: String,
        val check1: String,
        val account: String,
        val check2: String,
    )

    /** Deja solo los números (quita espacios, guiones, puntos). */
    fun clean(raw: String): String = raw.filter { it.isDigit() }

    /** true si tiene 22 números y los dos dígitos verificadores son correctos. */
    fun isValid(raw: String): Boolean {
        val d = clean(raw)
        if (d.length != LENGTH) return false
        return checkDigit(d.substring(0, 7), WEIGHTS_BLOCK_1) == d[7].digitToInt() &&
            checkDigit(d.substring(8, 21), WEIGHTS_BLOCK_2) == d[21].digitToInt()
    }

    /** true si es un CVU (billetera virtual): empieza con "000". */
    fun isVirtual(raw: String): Boolean = clean(raw).startsWith("000")

    /** Separa el CBU en partes; null si no tiene 22 números. */
    fun parts(raw: String): Parts? {
        val d = clean(raw)
        if (d.length != LENGTH) return null
        return Parts(
            bank = d.substring(0, 3),
            branch = d.substring(3, 7),
            check1 = d.substring(7, 8),
            account = d.substring(8, 21),
            check2 = d.substring(21, 22),
        )
    }

    /** Formato fácil de leer y dictar: grupos de 4 ("0110 5995 2000 ..."). */
    fun format(raw: String): String = clean(raw).chunked(4).joinToString(" ")

    /**
     * Dígito verificador: se multiplica cada número por su peso, se suman,
     * y el verificador es lo que le falta a la suma para llegar a la
     * siguiente decena (si la suma ya termina en 0, el verificador es 0).
     */
    private fun checkDigit(digits: String, weights: IntArray): Int {
        val sum = digits.mapIndexed { i, c -> c.digitToInt() * weights[i] }.sum()
        return (10 - sum % 10) % 10
    }
}
