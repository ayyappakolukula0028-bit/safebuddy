package com.example.ui.checker

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseScamAnalyzerRepository
import com.example.data.InputValidationResult
import com.example.data.SampleScamMessage
import com.example.data.ScamAnalysisResult
import com.example.data.ScamAnalysisValidator
import com.example.data.ScamAnalyzerRepository
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ScamCheckerVM"

sealed interface CheckerUiState {
    data object Idle : CheckerUiState
    data object Loading : CheckerUiState
    data class Success(val result: ScamAnalysisResult) : CheckerUiState
    data class Error(val message: String) : CheckerUiState
}

data class ScamCheckerScreenState(
    val messageInput: String = "",
    val validationError: String? = null,
    val selectedSampleId: String? = null,
    val instantClues: List<String> = emptyList(),
    val analysisState: CheckerUiState = CheckerUiState.Idle,
)

class ScamCheckerViewModel(
    private val repository: ScamAnalyzerRepository = FirebaseScamAnalyzerRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(ScamCheckerScreenState())
    val state: StateFlow<ScamCheckerScreenState> = _state.asStateFlow()

    private var activeJob: Job? = null

    fun onMessageChanged(newText: String) {
        val clues = ScamAnalysisValidator.detectInstantClues(newText)
        _state.update { current ->
            current.copy(
                messageInput = newText,
                validationError = if (newText.length > ScamAnalysisValidator.MAX_MESSAGE_LENGTH) {
                    "This message is too long (${newText.length} / ${ScamAnalysisValidator.MAX_MESSAGE_LENGTH}). Please shorten it to the most suspicious part."
                } else {
                    null
                },
                selectedSampleId = if (newText != current.messageInput) null else current.selectedSampleId,
                instantClues = clues,
            )
        }
    }

    fun selectSample(sample: SampleScamMessage, autoCheck: Boolean = false) {
        activeJob?.cancel()
        _state.update {
            ScamCheckerScreenState(
                messageInput = sample.message,
                validationError = null,
                selectedSampleId = sample.id,
                instantClues = ScamAnalysisValidator.detectInstantClues(sample.message),
                analysisState = CheckerUiState.Idle,
            )
        }
        if (autoCheck) {
            checkMessage()
        }
    }

    fun pasteAndCheck(clipboardText: String?) {
        val text = clipboardText?.trim().orEmpty()
        if (text.isEmpty()) {
            _state.update {
                it.copy(
                    validationError = "Your clipboard is empty. Copy a suspicious message first, then tap Paste & Check.",
                    analysisState = CheckerUiState.Idle,
                )
            }
            return
        }
        activeJob?.cancel()
        _state.update {
            ScamCheckerScreenState(
                messageInput = text,
                validationError = null,
                selectedSampleId = null,
                instantClues = ScamAnalysisValidator.detectInstantClues(text),
                analysisState = CheckerUiState.Idle,
            )
        }
        checkMessage()
    }

    fun clearAll() {
        activeJob?.cancel()
        _state.value = ScamCheckerScreenState()
    }

    fun checkMessage() {
        val currentInput = _state.value.messageInput
        when (val validation = ScamAnalysisValidator.validateInput(currentInput)) {
            is InputValidationResult.Empty -> {
                _state.update {
                    it.copy(
                        validationError = "Please paste or type a message first before checking.",
                        analysisState = CheckerUiState.Idle,
                    )
                }
                return
            }

            is InputValidationResult.TooLong -> {
                _state.update {
                    it.copy(
                        validationError = "This message is too long (${validation.length} / ${validation.maxLength} characters). Please shorten it to the most suspicious part.",
                        analysisState = CheckerUiState.Idle,
                    )
                }
                return
            }

            is InputValidationResult.Valid -> {
                activeJob?.cancel()
                _state.update {
                    it.copy(
                        validationError = null,
                        analysisState = CheckerUiState.Loading,
                    )
                }

                activeJob = viewModelScope.launch {
                    try {
                        val result = repository.analyzeMessage(validation.cleanedMessage)
                        _state.update { it.copy(analysisState = CheckerUiState.Success(result)) }
                    } catch (e: TimeoutCancellationException) {
                        Log.e(TAG, "Scam check timed out", e)
                        _state.update {
                            it.copy(
                                analysisState = CheckerUiState.Error(
                                    "The check took too long and timed out. Please check your internet connection and tap Check Message to try again."
                                )
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Scam check failed", e)
                        _state.update {
                            it.copy(
                                analysisState = CheckerUiState.Error(friendlyErrorMessage(e))
                            )
                        }
                    }
                }
            }
        }
    }

    private fun friendlyErrorMessage(e: Exception): String {
        val lower = e.message.orEmpty().lowercase()
        return when {
            e is UnknownHostException || e is IOException || "network" in lower || "unable to resolve host" in lower ->
                "Unable to reach the AI service right now. Please check your internet connection and try again."
            "app check" in lower || "403" in lower ->
                "Secure app verification (App Check) rejected the request. Make sure Firebase AI Logic and App Check are configured for this build."
            "quota" in lower || "429" in lower || "rate limit" in lower ->
                "The AI service is busy right now. Please wait a few seconds and try again."
            else ->
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Something went wrong while analyzing the message. Please try again."
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ScamCheckerViewModel(FirebaseScamAnalyzerRepository()) as T
            }
        }
    }
}
