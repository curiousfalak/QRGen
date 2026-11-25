package com.example.qrgen.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.qrgen.R
import com.example.qrgen.model.QrRepository
import com.example.qrgen.model.SaveResult
import com.google.zxing.WriterException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException


data class QrUiState(
    val input: String = "",
    @StringRes val errorRes: Int? = null,
    val qrBitmap: Bitmap? = null,
    val isLoading: Boolean = false
)


sealed interface UiEvent {
    data class Message(@StringRes val resId: Int) : UiEvent
    data class Share(val uri: Uri) : UiEvent
    data object AskStoragePermission : UiEvent
}


class QrViewModel(
    app: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(app) {

    private val repository = QrRepository(app)

    private val _uiState = MutableStateFlow(QrUiState(input = savedState[KEY_INPUT] ?: ""))
    val uiState: StateFlow<QrUiState> = _uiState.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onInputChange(text: String) {
        savedState[KEY_INPUT] = text
        _uiState.update { it.copy(input = text, errorRes = null) }
    }

    fun onGenerate() {
        val text = _uiState.value.input.trim()
        when {
            text.isEmpty() -> showError(R.string.error_empty)
            text.length > MAX_LENGTH -> showError(R.string.error_too_long)
            else -> viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorRes = null) }
                try {
                    val bitmap = repository.generate(text)
                    _uiState.update { it.copy(qrBitmap = bitmap, isLoading = false) }
                } catch (e: WriterException) {
                    // Hindi/emoji need more room, so a QR can fill up before MAX_LENGTH
                    Log.w(TAG, "Text does not fit in a QR code", e)
                    showError(R.string.error_cannot_fit)
                }
            }
        }
    }

    fun onSave() {
        val bitmap = _uiState.value.qrBitmap ?: return
        viewModelScope.launch {
            when (repository.save(bitmap)) {
                SaveResult.SAVED -> _events.send(UiEvent.Message(R.string.msg_saved))
                SaveResult.NEEDS_PERMISSION -> _events.send(UiEvent.AskStoragePermission)
                SaveResult.FAILED -> _events.send(UiEvent.Message(R.string.error_save))
            }
        }
    }

    fun onShare() {
        val bitmap = _uiState.value.qrBitmap ?: return
        viewModelScope.launch {
            try {
                _events.send(UiEvent.Share(repository.shareUri(bitmap)))
            } catch (e: IOException) {
                Log.e(TAG, "Share failed (file)", e)
                _events.send(UiEvent.Message(R.string.error_share))
            } catch (e: IllegalArgumentException) {
                // FileProvider throws this when file_paths.xml or the manifest provider is wrong
                Log.e(TAG, "Share failed (FileProvider config)", e)
                _events.send(UiEvent.Message(R.string.error_share))
            }
        }
    }

    fun onPermissionDenied() {
        viewModelScope.launch { _events.send(UiEvent.Message(R.string.error_permission)) }
    }

    private fun showError(@StringRes res: Int) {
        _uiState.update { it.copy(errorRes = res, qrBitmap = null, isLoading = false) }
    }

    private companion object {
        const val TAG = "QrViewModel"
        const val KEY_INPUT = "input"
        const val MAX_LENGTH = 1000
    }
}
