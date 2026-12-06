package com.vocab.app

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

object Tts {
    private var engine: TextToSpeech? = null

    var ready = false
        private set

    fun init(ctx: Context) {
        if (engine != null) return
        engine = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = engine?.setLanguage(Locale("ru", "RU"))
                ready = r != null && r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                if (ready) applyVoice()
            }
        }
    }

    /** Установленные русские голоса без дублей, лучшие по качеству — первыми */
    fun voices(): List<Voice> {
        return try {
            val all = engine?.voices ?: return emptyList()
            all.filter {
                it.locale.language == "ru" &&
                    !(it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) ?: false)
            }
                .sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.name })
                .distinctBy { it.name.replace("-network", "").replace("-local", "") }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun voiceLabel(v: Voice): String {
        val id = v.name.substringAfter("-x-", v.name).substringBefore("-")
        val net = if (v.isNetworkConnectionRequired) "онлайн" else "на устройстве"
        return "Голос «$id», $net"
    }

    fun applyVoice() {
        val e = engine ?: return
        try {
            val list = voices()
            val slot = Store.ttsSlot
            val chosen = when (slot) {
                0 -> list.firstOrNull()
                1 -> list.getOrNull(1) ?: list.firstOrNull()
                else -> list.firstOrNull { it.name == Store.ttsVoice } ?: list.firstOrNull()
            }
            if (chosen != null) e.voice = chosen
            e.setSpeechRate(Store.ttsRate / 100f)
            val pitch = when (slot) {
                0 -> 1.1f
                1 -> if (list.size > 1) 0.8f else 0.72f
                else -> Store.ttsPitch / 100f
            }
            e.setPitch(pitch)
        } catch (ex: Exception) {
        }
    }

    fun available(): Boolean = ready && Store.tts

    fun speak(text: String) {
        if (!available()) return
        applyVoice()
        val clean = text.replace("́", "").trim()
        engine?.speak("$clean.", TextToSpeech.QUEUE_FLUSH, null, "word")
    }

    /** проверка голоса из настроек, даже если озвучка выключена */
    fun test() {
        if (!ready) return
        applyVoice()
        engine?.speak("Словарный запас. Ударение падает на второй слог.", TextToSpeech.QUEUE_FLUSH, null, "test")
    }

    fun openPhoneSettings(ctx: Context) {
        try {
            ctx.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            try {
                ctx.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e2: Exception) {
            }
        }
    }
}
