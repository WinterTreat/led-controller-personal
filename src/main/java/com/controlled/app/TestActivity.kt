package com.controlled.app

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Pantalla TEMPORAL para descubrir si la lampara entiende mas codigos.
 * Se borra despues (este archivo + su entrada en AndroidManifest.xml).
 */
class TestActivity : Activity() {

    // (byte bajo, byte alto) de la direccion NEC
    private val addresses = listOf(0x00 to 0xEF, 0x00 to 0xFF)
    private var addrIndex = 0
    private var cmd = 0x18
    private var sweeping = false

    private val handler = Handler(Looper.getMainLooper())
    private val found = ArrayList<String>()

    private lateinit var cmdText: TextView
    private lateinit var addrBtn: Button
    private lateinit var sweepBtn: Button
    private lateinit var foundText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        column.addView(label(
            "Prueba de codigos IR. Enciende la lampara primero. " +
                "Los botones - y + cambian el codigo Y lo envian al momento."
        ))

        addrBtn = button("") {
            stopSweep()
            addrIndex = (addrIndex + 1) % addresses.size
            refresh()
        }
        column.addView(addrBtn, matchWidth())

        cmdText = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 48f)
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(16))
        }
        column.addView(cmdText, matchWidth())

        column.addView(row(
            button("-10") { step(-10) },
            button("-1") { step(-1) },
            button("+1") { step(+1) },
            button("+10") { step(+10) }
        ))

        column.addView(button("ENVIAR ESTE CODIGO") {
            stopSweep()
            sendCurrent()
        }, matchWidth())

        sweepBtn = button("") {
            if (sweeping) stopSweep() else startSweep()
        }
        column.addView(sweepBtn, matchWidth())

        column.addView(button("LA LAMPARA RESPONDIO (anotar)") {
            val (lo, hi) = addresses[addrIndex]
            found.add(String.format("dir %02X %02X  cmd 0x%02X (%d)", lo, hi, cmd, cmd))
            foundText.text = found.joinToString("\n")
        }, matchWidth())

        column.addView(row(
            button("ENCENDER") {
                stopSweep()
                IrSender.sendAsync(this@TestActivity, IrSender.CMD_ON)
            },
            button("APAGAR") {
                stopSweep()
                IrSender.sendAsync(this@TestActivity, IrSender.CMD_OFF)
            }
        ))

        foundText = label("")
        foundText.setTextColor(Color.parseColor("#FFB300"))
        column.addView(foundText)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(column)
        })
        refresh()
    }

    // ---- logica ------------------------------------------------------------

    private fun step(delta: Int) {
        stopSweep()
        cmd = (cmd + delta).coerceIn(0, 0xFF)
        refresh()
        sendCurrent()
    }

    private fun sendCurrent() {
        val (lo, hi) = addresses[addrIndex]
        IrSender.sendAsync(this, cmd, false, lo, hi)
    }

    private fun startSweep() {
        sweeping = true
        refresh()
        sweepStep()
    }

    /** Envia el codigo actual y, un segundo despues, pasa al siguiente. */
    private fun sweepStep() {
        if (!sweeping) return
        sendCurrent()
        refresh()
        if (cmd >= 0xFF) {
            stopSweep()
            return
        }
        handler.postDelayed({
            if (sweeping) {
                cmd++
                sweepStep()
            }
        }, 1000)
    }

    private fun stopSweep() {
        sweeping = false
        handler.removeCallbacksAndMessages(null)
        refresh()
    }

    private fun refresh() {
        val (lo, hi) = addresses[addrIndex]
        addrBtn.text = String.format("Direccion: %02X %02X  (toca para cambiar)", lo, hi)
        cmdText.text = String.format("0x%02X  (%d)", cmd, cmd)
        sweepBtn.text = if (sweeping) "PARAR BARRIDO" else "BARRIDO AUTOMATICO (1 codigo/seg)"
    }

    override fun onPause() {
        super.onPause()
        stopSweep()
    }

    // ---- ayudas de interfaz ---------------------------------------------------

    private fun label(t: String) = TextView(this).apply {
        text = t
        setTextColor(Color.parseColor("#BDBDBD"))
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun button(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t
        setOnClickListener { onClick() }
    }

    private fun row(vararg views: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        for (v in views) {
            addView(v, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
        ).toInt()
}
