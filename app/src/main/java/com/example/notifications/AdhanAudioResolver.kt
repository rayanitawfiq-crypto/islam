package com.example.notifications

import android.content.ContentResolver
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import com.example.domain.notifications.AdhanSoundId

data class ResolvedAdhanAudio(
    val uri: Uri,
    val isBundledFilePresent: Boolean,
    val expectedRawFileName: String
)

object AdhanAudioResolver {
    fun resolve(context: Context, soundId: AdhanSoundId): ResolvedAdhanAudio {
        val rawId = context.resources.getIdentifier(
            soundId.rawResName,
            "raw",
            context.packageName
        )
        return if (rawId != 0) {
            val uri = Uri.Builder()
                .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
                .authority(context.packageName)
                .appendPath(rawId.toString())
                .build()
            ResolvedAdhanAudio(
                uri = uri,
                isBundledFilePresent = true,
                expectedRawFileName = "res/raw/${soundId.rawResName}.mp3"
            )
        } else {
            val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: Uri.EMPTY
            ResolvedAdhanAudio(
                uri = fallback,
                isBundledFilePresent = false,
                expectedRawFileName = "res/raw/${soundId.rawResName}.mp3"
            )
        }
    }

    fun missingSoundIds(context: Context): List<AdhanSoundId> =
        AdhanSoundId.entries.filter {
            context.resources.getIdentifier(it.rawResName, "raw", context.packageName) == 0
        }
}
