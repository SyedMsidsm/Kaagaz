package io.github.syedmsidsm.kaagaz

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import kotlin.concurrent.thread
import android.speech.tts.Voice as EngineVoice

/** [code] is the language tag; [hindiName] and [englishName] are how the screen names it. */
enum class Language(val code: String, val hindiName: String, val englishName: String) {
    HINDI("hi", "हिन्दी", "Hindi"),
    ENGLISH("en", "English", "English"),
}

/** A hint as it should be read out: engines skip or mangle the maths signs. */
fun spoken(text: String, language: Language): String {
    val words = if (language == Language.HINDI) listOf("घटा", "जमा", "बराबर") else listOf("minus", "plus", "equals")
    return text.replace("−", words[0]).replace("+", words[1]).replace("=", words[2])
}

/**
 * The phone's own speech engine. Only voices already on the phone are used: an online voice would
 * send the text off the device, and this app promises that nothing leaves it.
 */
class Voice(context: Context) {
    /** False until the engine has said which voices it has. */
    var ready by mutableStateOf(false)
        private set
    var speaking by mutableStateOf(false)
        private set
    private var voices by mutableStateOf(emptyMap<Language, EngineVoice>())

    private var utterance = 0
    private var engine: TextToSpeech? = null

    init {
        engine = TextToSpeech(context) { status ->
            // A missing engine can answer before the constructor returns; there is nothing to ask then.
            if (status == TextToSpeech.SUCCESS) refresh() else ready = true
        }.apply {
            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) = Unit
                override fun onDone(id: String) = finished(id)

                @Deprecated("Deprecated in Java")
                override fun onError(id: String) = finished(id)
                override fun onStop(id: String, interrupted: Boolean) = finished(id)
            })
        }
    }

    /** A flushed utterance reports late, so only the newest one may end the speaking state. */
    private fun finished(id: String) {
        if (id == utterance.toString()) speaking = false
    }

    /** Asked again when the app comes back, in case a voice was added in Settings meanwhile. */
    fun refresh() {
        // Listing voices can take seconds, so not on the main thread.
        thread {
            voices = Language.entries.mapNotNull { language -> offline(language)?.let { language to it } }.toMap()
            ready = true
        }
    }

    fun has(language: Language) = language in voices

    private fun offline(language: Language): EngineVoice? =
        // Some engines throw here instead of returning an empty list.
        runCatching { engine?.voices }.getOrNull().orEmpty()
            .filter {
                it.locale.language == Locale.forLanguageTag(language.code).language &&
                    !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
            }
            .maxWithOrNull(compareBy({ it.locale.country == "IN" }, { it.quality }, { it.name }))

    fun speak(text: String, language: Language) {
        val tts = engine ?: return
        val voice = voices[language] ?: return
        tts.voice = voice
        utterance++
        speaking = tts.speak(spoken(text, language), TextToSpeech.QUEUE_FLUSH, null, utterance.toString()) == TextToSpeech.SUCCESS
    }

    fun stop() {
        engine?.stop()
        speaking = false
    }

    fun shutdown() {
        engine?.shutdown()
        engine = null
    }
}
