package com.pro.neurotune.service

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log

class AudioEffectsManager(audioSessionId: Int) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    init {
        if (audioSessionId != android.media.audiofx.AudioEffect.ERROR_BAD_VALUE) {
            try {
                equalizer = Equalizer(0, audioSessionId).apply {
                    enabled = true
                }
                bassBoost = BassBoost(0, audioSessionId).apply {
                    enabled = true
                }
                virtualizer = Virtualizer(0, audioSessionId).apply {
                    enabled = true
                }
            } catch (e: Exception) {
                release()
                Log.e("AudioEffectsManager", "Error initializing audio effects: ${e.message}")
            }
        }
    }

    fun setBassBoostStrength(strength: Short) {
        try {
            bassBoost?.let {
                if (it.strengthSupported) {
                    it.setStrength(strength)
                }
            }
        } catch (e: Exception) {
            Log.e("AudioEffectsManager", "Error setting bass boost: ${e.message}")
        }
    }

    fun setVirtualizerStrength(strength: Short) {
        try {
            virtualizer?.let {
                if (it.strengthSupported) {
                    it.setStrength(strength)
                }
            }
        } catch (e: Exception) {
            Log.e("AudioEffectsManager", "Error setting virtualizer: ${e.message}")
        }
    }

    fun getBassBoostStrength(): Short = try {
        bassBoost?.roundedStrength ?: 0
    } catch (_: Exception) {
        0
    }

    fun getVirtualizerStrength(): Short = try {
        virtualizer?.roundedStrength ?: 0
    } catch (_: Exception) {
        0
    }

    fun setEqualizerBandLevel(band: Short, level: Short) {
        try {
            equalizer?.setBandLevel(band, level)
        } catch (e: Exception) {
            Log.e("AudioEffectsManager", "Error setting eq band: ${e.message}")
        }
    }

    fun getNumberOfBands(): Short {
        return try {
            equalizer?.numberOfBands ?: 0
        } catch (e: Exception) {
            0
        }
    }

    fun getBandName(band: Short): String {
        return try {
            val freqRange = equalizer?.getBandFreqRange(band)
            if (freqRange != null && freqRange.size == 2) {
                val centerFreq = (freqRange[0] + freqRange[1]) / 2 / 1000
                "${centerFreq}Hz"
            } else {
                "Band $band"
            }
        } catch (e: Exception) {
            "Band $band"
        }
    }

    fun getBandLevelRange(): ShortArray {
        return try {
            equalizer?.bandLevelRange ?: shortArrayOf(-1500, 1500)
        } catch (e: Exception) {
            shortArrayOf(-1500, 1500)
        }
    }

    fun getBandLevel(band: Short): Short {
        return try {
            equalizer?.getBandLevel(band) ?: 0
        } catch (e: Exception) {
            0
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }
}
