package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiBlueprintRepository
import com.example.data.BlueprintAspectRatio
import com.example.data.BlueprintImageSize
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(
        val bitmap: Bitmap,
        val sizeLabel: String,
        val promptUsed: String
    ) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

data class GeneratedRender(
    val bitmap: Bitmap,
    val title: String,
    val sizeLabel: String
)

class AiBlueprintViewModel(
    private val repository: AiBlueprintRepository = AiBlueprintRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val uiState: StateFlow<ImageGenUiState> = _uiState.asStateFlow()

    private val _selectedSize = MutableStateFlow(BlueprintImageSize.SIZE_1K)
    val selectedSize: StateFlow<BlueprintImageSize> = _selectedSize.asStateFlow()

    private val _selectedAspect = MutableStateFlow(BlueprintAspectRatio.SQUARE)
    val selectedAspect: StateFlow<BlueprintAspectRatio> = _selectedAspect.asStateFlow()

    private val _gallery = MutableStateFlow<List<GeneratedRender>>(emptyList())
    val gallery: StateFlow<List<GeneratedRender>> = _gallery.asStateFlow()

    fun setImageSize(size: BlueprintImageSize) {
        _selectedSize.value = size
    }

    fun setAspectRatio(aspect: BlueprintAspectRatio) {
        _selectedAspect.value = aspect
    }

    fun generateBlueprint(prompt: String, title: String = "Custom Hardware") {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            _uiState.value = ImageGenUiState.Error("Please enter a hardware design prompt.")
            return
        }

        val chosenSize = _selectedSize.value
        val chosenAspect = _selectedAspect.value

        viewModelScope.launch {
            _uiState.value = ImageGenUiState.Loading
            try {
                val bitmap = repository.generateBlueprint(
                    prompt = cleanPrompt,
                    imageSize = chosenSize,
                    aspectRatio = chosenAspect
                )
                if (bitmap != null) {
                    _uiState.value = ImageGenUiState.Success(
                        bitmap = bitmap,
                        sizeLabel = chosenSize.label,
                        promptUsed = cleanPrompt
                    )
                    _gallery.value = listOf(
                        GeneratedRender(bitmap, title, chosenSize.label)
                    ) + _gallery.value.take(5)
                } else {
                    _uiState.value = ImageGenUiState.Error("No image was returned by gemini-nano-banana-3.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI blueprint generation timed out", e)
                _uiState.value = ImageGenUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "AI blueprint quota exceeded", e)
                _uiState.value = ImageGenUiState.Error("Rate limit exceeded. Please try again later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI blueprint generation failed", e)
                _uiState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Failed to generate hardware blueprint."
                )
            }
        }
    }

    companion object {
        private const val TAG = "AiBlueprintVM"

        fun provideFactory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { AiBlueprintViewModel(AiBlueprintRepository()) }
        }
    }
}
