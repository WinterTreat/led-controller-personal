package com.controlled.app

import android.content.Context
import android.hardware.ConsumerIrManager
import java.util.concurrent.Executors

/**
 * Envio IR compartido por la app y el widget.
 * NEC extendido, 38 kHz. Direccion: 0x00 0xEF | Comandos: 0x00 .. 0x17
 */
object IrSender {

    const val FREQ = 38000
    const val ADDR_LOW = 0x00
    const val ADDR_HIGH = 0xEF

    const val CMD_OFF = 0x02
    const val CMD_ON = 0x03

    /** Pausa entre ENCENDIDO y el color (ms). Subela si la lampara no hace caso al color. */
    private const val PAUSE_AFTER_ON_MS = 180L

    // Un solo hilo: las senales salen siempre en orden y sin bloquear la interfaz.
    private val executor = Executors.newSingleThreadExecutor()

    /** Envia un comando sin bloquear al que llama. */
    fun sendAsync(
        context: Context,
        cmd: Int,
        turnOnFirst: Boolean = false,
        addrLow: Int = ADDR_LOW,
        addrHigh: Int = ADDR_HIGH
    ) {
        val app = context.applicationContext
        executor.execute {
            if (turnOnFirst) {
                transmit(app, CMD_ON)
                try {
                    Thread.sleep(PAUSE_AFTER_ON_MS)
                } catch (_: InterruptedException) {
                }
            }
            transmit(app, cmd, addrLow, addrHigh)
        }
    }

    private fun transmit(
        context: Context,
        cmd: Int,
        addrLow: Int = ADDR_LOW,
        addrHigh: Int = ADDR_HIGH
    ) {
        val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            ?: return
        if (!manager.hasIrEmitter()) return
        try {
            manager.transmit(FREQ, buildNec(cmd, addrLow, addrHigh))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** NEC extendido: [addrLow, addrHigh, cmd, ~cmd], cada byte LSB primero. */
    private fun buildNec(cmd: Int, addrLow: Int, addrHigh: Int): IntArray {
        val bytes = intArrayOf(addrLow and 0xFF, addrHigh and 0xFF, cmd and 0xFF, cmd.inv() and 0xFF)
        val p = ArrayList<Int>()
        p.add(9000)
        p.add(4500)
        for (b in bytes) {
            for (i in 0..7) {
                p.add(560)
                p.add(if (((b shr i) and 1) == 1) 1690 else 560)
            }
        }
        p.add(560)
        p.add(40000)
        return p.toIntArray()
    }
}
