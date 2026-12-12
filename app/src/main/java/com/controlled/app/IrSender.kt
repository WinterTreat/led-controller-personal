package com.controlled.app

import android.content.Context
import android.hardware.ConsumerIrManager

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

    fun send(context: Context, cmd: Int) {
        val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            ?: return
        if (!manager.hasIrEmitter()) return
        try {
            manager.transmit(FREQ, buildNec(cmd))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** Envia ENCENDIDO y, tras una pausa corta, el comando de color. */
    fun sendOnThenColor(context: Context, cmd: Int) {
        send(context, CMD_ON)
        try {
            Thread.sleep(180)
        } catch (_: InterruptedException) {
        }
        send(context, cmd)
    }

    /** NEC extendido: [addrLow, addrHigh, cmd, ~cmd], cada byte LSB primero. */
    private fun buildNec(cmd: Int): IntArray {
        val bytes = intArrayOf(ADDR_LOW, ADDR_HIGH, cmd and 0xFF, cmd.inv() and 0xFF)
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
