package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.log10

data class VisualizerFrame(
    val bands: FloatArray = FloatArray(32),
    val waveform: FloatArray = FloatArray(64),
    val bassEnergy: Float = 0f,
    val peakLevel: Float = 0f,
    val isLiveAudio: Boolean = false
)

class AudioVisualizerEngine(private val context: Context) {

    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = 0
    private var sensitivity: Float = 1.0f
    private var highEfficiency: Boolean = false
    private var lastUpdateMs: Long = 0L

    private val smoothedBands = FloatArray(32)
    private val _frame = MutableStateFlow(VisualizerFrame())
    val frame: StateFlow<VisualizerFrame> = _frame.asStateFlow()

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun configure(sensitivity: Float, highEfficiencyMode: Boolean) {
        this.sensitivity = sensitivity.coerceIn(0.4f, 2.5f)
        this.highEfficiency = highEfficiencyMode
    }

    fun start(audioSessionId: Int) {
        if (!hasAudioPermission() || audioSessionId <= 0) {
            stop()
            return
        }
        if (visualizer != null && attachedSessionId == audioSessionId) {
            runCatching { visualizer?.enabled = true }
            return
        }
        stop()
        runCatching {
            val captureRange = Visualizer.getCaptureSizeRange()
            val desiredSize = (1024).coerceIn(captureRange[0], captureRange[1])
            val maxRate = Visualizer.getMaxCaptureRate()
            val targetRate = if (highEfficiency) (maxRate / 3).coerceAtLeast(8000) else (maxRate / 2).coerceAtLeast(12000)

            visualizer = Visualizer(audioSessionId).apply {
                captureSize = desiredSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            v: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null) return
                            processWaveform(waveform)
                        }

                        override fun onFftDataCapture(
                            v: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null) return
                            processFft(fft)
                        }
                    },
                    targetRate,
                    true,
                    true
                )
                enabled = true
            }
            attachedSessionId = audioSessionId
        }.onFailure {
            stop()
        }
    }

    private fun processWaveform(raw: ByteArray) {
        val now = System.currentTimeMillis()
        val minInterval = if (highEfficiency) 45L else 22L
        if (now - lastUpdateMs < minInterval) return

        val points = FloatArray(64)
        val step = (raw.size / 64).coerceAtLeast(1)
        for (i in 0 until 64) {
            val idx = (i * step).coerceAtMost(raw.size - 1)
            val unsigned = raw[idx].toInt() and 0xFF
            val normalized = ((unsigned - 128) / 128f) * sensitivity
            points[i] = normalized.coerceIn(-1f, 1f)
        }

        val current = _frame.value
        _frame.value = current.copy(
            waveform = points,
            isLiveAudio = true
        )
        lastUpdateMs = now
    }

    private fun processFft(fft: ByteArray) {
        if (fft.size < 4) return
        val binCount = fft.size / 2
        val bandCount = 32
        val outBands = FloatArray(bandCount)

        for (band in 0 until bandCount) {
            // Logarithmic frequency mapping for musical spectrum
            val startBin = ((band.toFloat() / bandCount).let { it * it } * (binCount - 1)).toInt().coerceIn(1, binCount - 1)
            val endBin = (((band + 1).toFloat() / bandCount).let { it * it } * (binCount - 1)).toInt().coerceIn(startBin, binCount - 1)
            var sumMag = 0f
            var count = 0
            for (k in startBin..endBin) {
                val r = fft[2 * k].toFloat()
                val im = fft[2 * k + 1].toFloat()
                val mag = hypot(r, im)
                sumMag += mag
                count++
            }
            val avgMag = if (count > 0) sumMag / count else 0f
            val db = if (avgMag > 0.5f) (20f * log10(avgMag)) / 48f else 0f
            val target = (db * sensitivity).coerceIn(0f, 1f)
            smoothedBands[band] = smoothedBands[band] * 0.48f + target * 0.52f
            outBands[band] = smoothedBands[band]
        }

        val bass = (outBands[0] + outBands[1] + outBands[2] + outBands[3]) / 4f
        val peak = outBands.maxOrNull() ?: 0f

        _frame.value = _frame.value.copy(
            bands = outBands,
            bassEnergy = bass,
            peakLevel = peak,
            isLiveAudio = true
        )
    }

    fun stop() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        attachedSessionId = 0
        _frame.value = VisualizerFrame(isLiveAudio = false)
    }
}
