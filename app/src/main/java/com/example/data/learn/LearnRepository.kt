package com.example.data.learn

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import com.example.data.local.db.LearnDao
import com.example.data.local.db.LearnProgressEntity
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class LearnRepository(
    private val context: Context,
    private val learnDao: LearnDao
) {
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var mediaPlayer: MediaPlayer? = null

    fun observeProgress(): Flow<List<LearnProgressEntity>> = learnDao.observeProgress()

    suspend fun setLessonCompleted(lessonId: String, completed: Boolean) {
        learnDao.upsertProgress(
            LearnProgressEntity(
                lessonId = lessonId,
                completed = completed,
                bestQuizPercent = 0
            )
        )
    }

    suspend fun saveQuizScore(percent: Int, currentBest: Int) {
        if (percent > currentBest) {
            learnDao.upsertProgress(
                LearnProgressEntity(
                    lessonId = QUIZ_HIGH_SCORE_KEY,
                    completed = percent >= 70,
                    bestQuizPercent = percent
                )
            )
        }
    }

    fun playPronunciation(rawResName: String, arabicFallbackText: String) {
        val rawId = context.resources.getIdentifier(rawResName, "raw", context.packageName)
        if (rawId != 0) {
            runCatching {
                tts?.stop()
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer.create(context, rawId)?.apply {
                    setOnCompletionListener { mp ->
                        runCatching { mp.release() }
                        if (mediaPlayer === mp) mediaPlayer = null
                    }
                    setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        if (mediaPlayer === mp) mediaPlayer = null
                        true
                    }
                    start()
                }
            }
            return
        }

        // Fallback to on-device Android Arabic TextToSpeech when bundled audio isn't present
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale("ar"))
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                        res != TextToSpeech.LANG_NOT_SUPPORTED
                    if (ttsReady) {
                        tts?.speak(arabicFallbackText, TextToSpeech.QUEUE_FLUSH, null, rawResName)
                    }
                }
            }
        } else if (ttsReady) {
            tts?.speak(arabicFallbackText, TextToSpeech.QUEUE_FLUSH, null, rawResName)
        }
    }

    fun releaseAudio() {
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
        ttsReady = false
    }

    companion object {
        const val QUIZ_HIGH_SCORE_KEY = "__quiz_best__"
    }
}
