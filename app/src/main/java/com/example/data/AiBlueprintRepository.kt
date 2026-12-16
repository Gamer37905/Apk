package com.example.data

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout

enum class BlueprintImageSize(val label: String, val resolutionHint: String, val sdkValue: ImageSize) {
    SIZE_1K("1K", "1024 px", ImageSize.SIZE_1K),
    SIZE_2K("2K", "2048 px", ImageSize.SIZE_2K),
    SIZE_4K("4K", "4096 px", ImageSize.SIZE_4K)
}

enum class BlueprintAspectRatio(val label: String, val sdkValue: AspectRatio) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    WIDE("16:9", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("3:4", AspectRatio.PORTRAIT_3x4)
}

class AiBlueprintRepository {
    suspend fun generateBlueprint(
        prompt: String,
        imageSize: BlueprintImageSize,
        aspectRatio: BlueprintAspectRatio
    ): Bitmap? {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio.sdkValue)
                .setImageSize(imageSize.sdkValue)
                .build()
        }

        val model = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-3",
            generationConfig = config
        )

        return withTimeout(60_000L) {
            val response = model.generateContent(prompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
        }
    }
}
