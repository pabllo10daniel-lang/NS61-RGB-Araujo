package br.com.araujo.ns61rgb

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.Looper
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Animated on-screen effect laboratory.
 * Preview only: the NS61's physical LED indices and custom-light mode are not verified.
 * This view never writes USB data.
 */
class EffectPreviewView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyRect = RectF()
    private val handler = Handler(Looper.getMainLooper())
    private var effect = "Arco-íris"
    private var audioLevel = 0f
    private val audioBands = FloatArray(8)
    private var visualizer: Visualizer? = null
    private var audioStatus = "Áudio desligado"

    private val rows = listOf(
        listOf("ESC","1","2","3","4","5","6","7","8","9","0","-","=","⌫"),
        listOf("TAB","Q","W","E","R","T","Y","U","I","O","P","[","]","\\"),
        listOf("CAPS","A","S","D","F","G","H","J","K","L",";","'","↵"),
        listOf("SHIFT","Z","X","C","V","B","N","M",",",".","/","SHIFT"),
        listOf("CTRL","FN","WIN","ALT","SPACE","ALT","☰","CTRL")
    )

    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            handler.postDelayed(this, 33L)
        }
    }

    fun setEffect(name: String) {
        effect = name
        invalidate()
    }

    fun getEffect(): String = effect
    fun getAudioStatus(): String = audioStatus

    fun startAudioCapture(): Boolean {
        return try {
            stopAudioCapture()
            val capture = Visualizer(0)
            capture.captureSize = Visualizer.getCaptureSizeRange()[1]
            capture.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v: Visualizer, waveform: ByteArray, samplingRate: Int) {
                    var sum = 0.0
                    for (sample in waveform) {
                        val centered = (sample.toInt() and 0xFF) - 128
                        sum += centered * centered
                    }
                    val rms = kotlin.math.sqrt(sum / max(1, waveform.size))
                    audioLevel = (rms / 72.0).toFloat().coerceIn(0f, 1f)
                }
                override fun onFftDataCapture(v: Visualizer, fft: ByteArray, samplingRate: Int) {
                    val complexBins = fft.size / 2
                    for (band in 0 until 8) {
                        val start = (1 shl (band + 1)).coerceAtMost(complexBins - 1)
                        val end = (1 shl (band + 2)).coerceAtMost(complexBins)
                        var peak = 0.0
                        for (bin in start until max(start + 1, end)) {
                            if (bin >= complexBins) break
                            val real = fft[bin * 2].toInt()
                            val imaginary = fft[bin * 2 + 1].toInt()
                            val magnitude = kotlin.math.sqrt((real * real + imaginary * imaginary).toDouble())
                            if (magnitude > peak) peak = magnitude
                        }
                        audioBands[band] = (peak / 180.0).toFloat().coerceIn(0f, 1f)
                    }
                }
            }, Visualizer.getMaxCaptureRate() / 2, true, true)
            capture.enabled = true
            visualizer = capture
            audioStatus = "Captura de áudio ativa"
            true
        } catch (e: Exception) {
            audioStatus = "Captura indisponível: " + (e.message ?: "erro do Android")
            false
        }
    }

    fun stopAudioCapture() {
        try {
            visualizer?.enabled = false
            visualizer?.release()
        } catch (_: Exception) {}
        visualizer = null
        audioLevel = 0f
        audioBands.fill(0f)
        audioStatus = "Áudio desligado"
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        stopAudioCapture()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.currentTimeMillis()
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        paint.color = Color.rgb(12, 18, 29)
        canvas.drawRoundRect(0f, 0f, w, h, 22f, 22f, paint)

        val top = 16f
        val bottom = h - 16f
        val rowGap = 7f
        val rowHeight = (bottom - top - rowGap * (rows.size - 1)) / rows.size
        val outer = 12f
        val keyGap = 3f

        rows.forEachIndexed { rowIndex, keys ->
            val y = top + rowIndex * (rowHeight + rowGap)
            val available = w - outer * 2 - keyGap * (keys.size - 1)
            val totalWeight = keys.sumOf { if (it == "SPACE") 4.2 else if (it.length > 3) 1.35 else 1.0 }
            val unit = available / totalWeight.toFloat()
            var x = outer
            keys.forEachIndexed { keyIndex, label ->
                val weight = if (label == "SPACE") 4.2f else if (label.length > 3) 1.35f else 1f
                val keyWidth = unit * weight
                val normalizedX = (x + keyWidth / 2f) / w
                val normalizedY = (rowIndex + 0.5f) / rows.size
                val color = colorFor(effect, normalizedX, normalizedY, rowIndex, keyIndex, now)
                keyRect.set(x, y, x + keyWidth, y + rowHeight)
                paint.color = Color.rgb(31, 43, 60)
                canvas.drawRoundRect(keyRect, 6f, 6f, paint)
                keyRect.inset(1.2f, 1.2f)
                paint.color = color
                canvas.drawRoundRect(keyRect, 5f, 5f, paint)
                paint.color = Color.WHITE
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = min(10f, rowHeight * 0.34f)
                paint.alpha = 235
                canvas.drawText(label, x + keyWidth / 2f, y + rowHeight * 0.64f, paint)
                paint.alpha = 255
                x += keyWidth + keyGap
            }
        }

        paint.color = Color.rgb(151, 170, 194)
        paint.textSize = 10f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("PRÉVIA ANIMADA • ${effect.uppercase()}", w / 2f, h - 3f, paint)
    }

    private fun colorFor(name: String, x: Float, y: Float, row: Int, col: Int, now: Long): Int {
        val time = now / 1000.0
        val phase = time * 2.4
        val hue: Float
        val sat = 0.92f
        val value: Float
        when (name) {
            "Arco-íris" -> {
                // Reduz a fase antes de somar a posição horizontal para preservar
                // a variação de matiz entre teclas mesmo com o relógio absoluto.
                val shift = ((time * 48.0) % 360.0).toFloat()
                hue = (x * 360f + shift) % 360f
                value = (0.72 + 0.28 * (0.5 + 0.5 * sin(time * 2.0 + x * 8.0))).toFloat()
            }
            "Ondas" -> {
                hue = ((x * 360f + (sin(phase - y * 4.0) * 55.0)) % 360.0).toFloat()
                value = (0.35 + 0.65 * (0.5 + 0.5 * sin(phase * 1.4 - x * 8.0))).toFloat()
            }
            "Coração" -> {
                val pulse = (0.5 + 0.5 * sin(time * 5.2) * (0.72 + 0.28 * sin(time * 2.6))).toFloat()
                val hx = (x - 0.5f) * 3.1f
                val hy = (0.46f - y) * 3.1f
                val q = hx * hx + hy * hy - 1f
                val inside = q * q * q - hx * hx * hy * hy * hy <= 0.18f
                hue = if (inside) 342f else 218f
                value = if (inside) 0.38f + pulse * 0.62f else 0.08f
            }
            "Raios" -> {
                val beat = ((now / 110L) % 37L).toInt()
                val seed = (row * 73 + col * 29 + beat * 17) % 101
                val flash = (seed < 7 && (now / 110L) % 9L < 2L) || (abs(x - 0.5f) < 0.035f && seed < 35)
                hue = if (flash) 190f else 225f
                value = if (flash) 1f else 0.07f + 0.12f * (1f - y)
            }
            "Fogo" -> {
                val flicker = (0.5 + 0.5 * sin(time * 8.0 + col * 1.7 + row * 2.2)).toFloat()
                hue = (5f + (1f - y) * 42f + flicker * 12f).coerceIn(0f, 58f)
                value = (0.16f + (1f - y) * 0.72f + flicker * 0.12f).coerceIn(0f, 1f)
            }
            "Espectro" -> {
                hue = (x * 300f + row * 13f + (time * 35.0).toFloat()) % 360f
                value = (0.38f + 0.62f * (0.5 + 0.5 * sin(time * 4 + x * 9))).toFloat()
            }
            "Pulso" -> {
                val pulse = (0.5 + 0.5 * sin(time * 6.0)).toFloat()
                hue = 160f + 90f * x
                value = 0.12f + pulse * 0.88f
            }
            "Aurora" -> {
                hue = (135.0 + 95.0 * sin(time * 0.7 + x.toDouble() * 5.0 + y.toDouble() * 2.0)).toFloat().coerceIn(0f, 280f)
                value = (0.28 + 0.72 * (0.5 + 0.5 * sin(time * 1.8 + x * 7 - y * 4))).toFloat()
            }
            "Música" -> {
                // Sem captura permitida pelo Android, mostra uma demonstracao animada,
                // sem fingir que ela esta reagindo ao som real.
                val hasAudio = audioLevel > 0.025f || audioBands.any { it > 0.025f }
                val bandIndex = (x * audioBands.size).toInt().coerceIn(0, audioBands.lastIndex)
                val demo = (0.5 + 0.5 * sin(time * 5.0 + x * 11.0 + y * 3.0)).toFloat()
                val band = if (hasAudio) audioBands[bandIndex] else demo
                val level = if (hasAudio) audioLevel else demo * 0.65f
                hue = (185f + x * 155f + level * 70f) % 360f
                val bar = (band * 0.95f + level * 0.25f).coerceIn(0f, 1f)
                value = if ((1f - y) < bar) (0.25f + bar * 0.75f).coerceIn(0f, 1f) else 0.08f
            }
            "Ondulação" -> {
                val dx = x - (0.5f + 0.22f * sin(time * 0.8).toFloat())
                val dy = y - 0.5f
                val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                val ring = 0.5 + 0.5 * sin(distance * 35.0 - time * 7.0)
                hue = (190.0 + distance * 170.0).toFloat() % 360f
                value = (0.12 + 0.88 * ring).toFloat()
            }
            else -> {
                hue = (x * 360f + (time * 48.0).toFloat()) % 360f
                value = 0.92f
            }
        }
        return Color.HSVToColor(floatArrayOf(hue, sat, value.coerceIn(0f, 1f)))
    }
}
