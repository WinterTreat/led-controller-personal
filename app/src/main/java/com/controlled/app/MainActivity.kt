package com.controlled.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Control remoto IR para tiras/lamparas LED de 24 teclas (protocolo NEC extendido).
 * Direccion: 0x00, 0xEF  |  Comandos: 0x00 .. 0x17
 *
 * Si tu lampara no responde, lo unico que hay que cambiar son
 * ADDR_LOW / ADDR_HIGH y/o el campo "cmd" de cada tecla.
 */
class MainActivity : Activity() {

    companion object {
        const val FREQ = 38000
        const val ADDR_LOW = 0x00
        const val ADDR_HIGH = 0xEF
    }

    private data class Key(
        val cmd: Int,
        val label: String,
        val color: Int,
        val textColor: Int = Color.WHITE,
        val repeat: Boolean = false,
        val textSp: Float = 16f
    )

    // Orden = el del control original, de izquierda a derecha y de arriba a abajo.
    private val keys = listOf(
        Key(0x00, "☀+", Color.parseColor("#F5F5F5"), Color.BLACK, true, 20f),
        Key(0x01, "☀−", Color.parseColor("#F5F5F5"), Color.BLACK, true, 20f),
        Key(0x02, "OFF", Color.parseColor("#2B2B2B")),
        Key(0x03, "ON", Color.parseColor("#E53935")),

        Key(0x04, "R", Color.parseColor("#E53935")),
        Key(0x05, "G", Color.parseColor("#2E9E4F")),
        Key(0x06, "B", Color.parseColor("#3949AB")),
        Key(0x07, "W", Color.parseColor("#F5F5F5"), Color.BLACK),

        Key(0x08, "", Color.parseColor("#F4511E")),
        Key(0x09, "", Color.parseColor("#43A047")),
        Key(0x0A, "", Color.parseColor("#1E88E5")),
        Key(0x0B, "FLASH", Color.parseColor("#9E9E9E"), Color.BLACK, false, 11f),

        Key(0x0C, "", Color.parseColor("#FB8C00")),
        Key(0x0D, "", Color.parseColor("#26C6DA")),
        Key(0x0E, "", Color.parseColor("#5E35B1")),
        Key(0x0F, "STROBE", Color.parseColor("#9E9E9E"), Color.BLACK, false, 11f),

        Key(0x10, "", Color.parseColor("#FFA726")),
        Key(0x11, "", Color.parseColor("#00ACC1")),
        Key(0x12, "", Color.parseColor("#8E24AA")),
        Key(0x13, "FADE", Color.parseColor("#9E9E9E"), Color.BLACK, false, 11f),

        Key(0x14, "", Color.parseColor("#FDD835")),
        Key(0x15, "", Color.parseColor("#00838F")),
        Key(0x16, "", Color.parseColor("#E91E63")),
        Key(0x17, "SMOOTH", Color.parseColor("#9E9E9E"), Color.BLACK, false, 11f)
    )

    private var ir: ConsumerIrManager? = null
    private val handler = Handler(Looper.getMainLooper())
    private var repeater: Runnable? = null

    /** Boton circular: siempre cuadrado segun su ancho. */
    private class RoundButton(ctx: Context) : TextView(ctx) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, widthMeasureSpec)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        ir = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        if (ir?.hasIrEmitter() != true) {
            column.addView(TextView(this).apply {
                text = "Este telefono no tiene emisor infrarrojo."
                setTextColor(Color.parseColor("#FFB300"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(16))
            })
        }

        for (r in 5 downTo 0) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 4f
            }
            for (c in 0 until 4) {
                row.addView(makeButton(keys[r * 4 + c]))
            }
            column.addView(
                row,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            isFillViewport = true
            addView(column)
        }
        setContentView(scroll)
    }

    private fun makeButton(key: Key): View {
        val b = RoundButton(this)
        b.text = key.label
        b.setTextColor(key.textColor)
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, key.textSp)
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        b.gravity = Gravity.CENTER
        b.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(key.color)
        }
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.setMargins(dp(8), dp(8), dp(8), dp(8))
        b.layoutParams = lp

        b.setOnTouchListener { v, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.alpha = 0.55f
                    v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    send(key.cmd)
                    if (key.repeat) startRepeat(key.cmd)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.alpha = 1f
                    stopRepeat()
                }
            }
            true
        }
        return b
    }

    // ---- Envio IR ----------------------------------------------------------

    private fun send(cmd: Int) {
        val manager = ir ?: return
        if (!manager.hasIrEmitter()) return
        try {
            manager.transmit(FREQ, buildNec(cmd))
        } catch (e: Exception) {
            e.printStackTrace()
        }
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

    private fun startRepeat(cmd: Int) {
        stopRepeat()
        val r = object : Runnable {
            override fun run() {
                send(cmd)
                handler.postDelayed(this, 120)
            }
        }
        repeater = r
        handler.postDelayed(r, 400)
    }

    private fun stopRepeat() {
        repeater?.let { handler.removeCallbacks(it) }
        repeater = null
    }

    override fun onPause() {
        super.onPause()
        stopRepeat()
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
        ).toInt()
}
