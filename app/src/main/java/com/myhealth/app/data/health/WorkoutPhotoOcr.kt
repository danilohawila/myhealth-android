package com.myhealth.app.data.health

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object WorkoutPhotoOcr {
    suspend fun extractText(context: Context, imageUri: Uri): Result<String> {
        return runCatching {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val extracted = suspendCancellableCoroutine<String> { cont ->
                    recognizer.process(image)
                        .addOnSuccessListener { visionText ->
                            if (cont.isActive) cont.resume(visionText.text.trim())
                        }
                        .addOnFailureListener { err ->
                            if (cont.isActive) cont.resumeWith(Result.failure(err))
                        }
                }
                if (extracted.isBlank()) {
                    throw IllegalStateException("Nenhum texto encontrado na foto.")
                }
                extracted
            } finally {
                recognizer.close()
            }
        }
    }
}
