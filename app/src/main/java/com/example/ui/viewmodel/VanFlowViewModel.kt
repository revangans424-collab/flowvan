package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.TranslationResult
import com.example.ai.VanFlowAiRepository
import com.example.data.local.AutoClickerProfileEntity
import com.example.data.local.ColorSwatchEntity
import com.example.data.local.FloatingNoteEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.preferences.OverlaySettings
import com.example.data.repository.VanFlowRepository
import com.example.scanner.DocumentPdfHelper
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.system.PermissionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "VanFlowViewModel"

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialText: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

sealed interface TranslateUiState {
    data object Idle : TranslateUiState
    data object Loading : TranslateUiState
    data class Success(val result: TranslationResult) : TranslateUiState
    data class Error(val message: String) : TranslateUiState
}

class VanFlowViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VanFlowRepository(application)
    private val aiRepository = VanFlowAiRepository()

    val settings: StateFlow<OverlaySettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverlaySettings())

    val notes: StateFlow<List<FloatingNoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val swatches: StateFlow<List<ColorSwatchEntity>> = repository.swatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scans: StateFlow<List<ScanRecordEntity>> = repository.scans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clickerProfiles: StateFlow<List<AutoClickerProfileEntity>> = repository.clickerProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isOverlayRunning: StateFlow<Boolean> = OverlayBridge.isOverlayRunning

    private val _permissions = MutableStateFlow(PermissionHelper.getStatus(application))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _aiChatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val aiChatState: StateFlow<AiChatUiState> = _aiChatState.asStateFlow()

    private val _attachedChatBitmap = MutableStateFlow<Bitmap?>(null)
    val attachedChatBitmap: StateFlow<Bitmap?> = _attachedChatBitmap.asStateFlow()

    private val _translateState = MutableStateFlow<TranslateUiState>(TranslateUiState.Idle)
    val translateState: StateFlow<TranslateUiState> = _translateState.asStateFlow()

    private val _summarizingScanId = MutableStateFlow<Long?>(null)
    val summarizingScanId: StateFlow<Long?> = _summarizingScanId.asStateFlow()

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.getStatus(getApplication())
    }

    fun attachBitmapFromUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
            _attachedChatBitmap.value = bitmap
        }
    }

    fun clearAttachedBitmap() {
        _attachedChatBitmap.value = null
    }

    fun sendAiPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _aiChatState.value is AiChatUiState.Loading || _aiChatState.value is AiChatUiState.Streaming) {
            return
        }
        val historySnapshot = _chatMessages.value
        val bitmap = _attachedChatBitmap.value
        _chatMessages.value = historySnapshot + AiChatMessage(
            isUser = true,
            text = clean,
            hasImage = bitmap != null
        )
        _attachedChatBitmap.value = null
        _aiChatState.value = AiChatUiState.Loading

        viewModelScope.launch {
            var latest = ""
            try {
                aiRepository.streamAskAi(historySnapshot, clean, bitmap).collect { partial ->
                    latest = partial
                    _aiChatState.value = AiChatUiState.Streaming(partial)
                }
                _chatMessages.value = _chatMessages.value + AiChatMessage(
                    isUser = false,
                    text = latest
                )
                _aiChatState.value = AiChatUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _aiChatState.value = AiChatUiState.Error("Request timed out after 60s. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _aiChatState.value = AiChatUiState.Error(
                    e.localizedMessage ?: "Gemini request failed."
                )
            }
        }
    }

    fun clearChatHistory() {
        _chatMessages.value = emptyList()
        _aiChatState.value = AiChatUiState.Idle
    }

    fun translateText(text: String, targetLanguage: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _translateState.value = TranslateUiState.Loading
            try {
                val res = aiRepository.translateText(clean, targetLanguage)
                _translateState.value = TranslateUiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translation timed out", e)
                _translateState.value = TranslateUiState.Error("Translation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                _translateState.value = TranslateUiState.Error(
                    e.localizedMessage ?: "Translation failed."
                )
            }
        }
    }

    fun translateImageUri(uri: Uri, targetLanguage: String, subtitleMode: Boolean = false) {
        viewModelScope.launch {
            _translateState.value = TranslateUiState.Loading
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } ?: throw IllegalStateException("Could not decode selected image.")
                val res = aiRepository.translateScreenImage(bitmap, targetLanguage, subtitleMode)
                _translateState.value = TranslateUiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image translation timed out", e)
                _translateState.value = TranslateUiState.Error("Image translation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image translation failed", e)
                _translateState.value = TranslateUiState.Error(
                    e.localizedMessage ?: "Image translation failed."
                )
            }
        }
    }

    // Room & Settings mutations
    fun saveNote(title: String, content: String, existing: FloatingNoteEntity? = null) {
        viewModelScope.launch {
            val entity = existing?.copy(
                title = title,
                content = content,
                updatedAt = System.currentTimeMillis()
            ) ?: FloatingNoteEntity(title = title, content = content)
            repository.saveNote(entity)
        }
    }

    fun togglePinNote(note: FloatingNoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note.copy(isPinned = !note.isPinned))
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun saveSwatch(hex: String, rgb: String, label: String) {
        viewModelScope.launch { repository.saveSwatch(hex, rgb, label) }
    }

    fun deleteSwatch(id: Long) {
        viewModelScope.launch { repository.deleteSwatch(id) }
    }

    fun saveQrScan(content: String) {
        viewModelScope.launch {
            repository.saveScan(
                ScanRecordEntity(
                    type = "QR",
                    title = if (content.startsWith("http")) "QR Web Link" else "QR / Barcode",
                    contentOrPath = content
                )
            )
        }
    }

    fun saveScannedDocument(bitmap: Bitmap, asPdf: Boolean) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val (file, enhanced) = withContext(Dispatchers.IO) {
                val enh = DocumentPdfHelper.enhanceDocumentBitmap(bitmap)
                val out = if (asPdf) {
                    DocumentPdfHelper.saveAsPdf(context, enh)
                } else {
                    DocumentPdfHelper.saveAsJpg(context, enh)
                }
                out to enh
            }
            val recordId = repository.saveScan(
                ScanRecordEntity(
                    type = if (asPdf) "DOC_PDF" else "DOC_JPG",
                    title = file.name,
                    contentOrPath = file.absolutePath
                )
            )
            // Automatically summarize scanned document with Gemini AI
            summarizeScanBitmap(recordId, enhanced)
        }
    }

    fun saveDocumentFromUri(uri: Uri, asPdf: Boolean) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } ?: return@launch
            saveScannedDocument(bitmap, asPdf)
        }
    }

    fun summarizeScanBitmap(recordId: Long, bitmap: Bitmap) {
        viewModelScope.launch {
            _summarizingScanId.value = recordId
            try {
                val summary = aiRepository.summarizeDocumentImage(bitmap)
                repository.updateScanSummary(recordId, summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scan summary failed", e)
                repository.updateScanSummary(
                    recordId,
                    "AI summary unavailable: ${e.localizedMessage ?: "Error"}"
                )
            } finally {
                _summarizingScanId.value = null
            }
        }
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch { repository.deleteScan(id) }
    }

    fun saveClickerProfile(name: String, mode: String, intervalMs: Long) {
        viewModelScope.launch {
            repository.saveClickerProfile(
                AutoClickerProfileEntity(
                    name = name,
                    mode = mode,
                    intervalMs = intervalMs
                )
            )
        }
    }

    fun deleteClickerProfile(id: Long) {
        viewModelScope.launch { repository.deleteClickerProfile(id) }
    }

    fun setBubbleSize(sizeDp: Float) {
        viewModelScope.launch { repository.setBubbleSize(sizeDp) }
    }

    fun setBubbleOpacity(opacity: Float) {
        viewModelScope.launch { repository.setBubbleOpacity(opacity) }
    }

    fun setSnapToEdge(enabled: Boolean) {
        viewModelScope.launch { repository.setSnapToEdge(enabled) }
    }

    fun setAccentHex(hex: String) {
        viewModelScope.launch { repository.setAccentHex(hex) }
    }

    fun setTargetLanguage(lang: String) {
        viewModelScope.launch { repository.setTargetLanguage(lang) }
    }

    fun togglePinnedPackage(pkg: String) {
        viewModelScope.launch { repository.togglePinnedPackage(pkg) }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(dark) }
    }

    fun setBubbleStyle(style: String) {
        viewModelScope.launch { repository.setBubbleStyle(style) }
    }

    fun setEdgeWidth(widthDp: Float) {
        viewModelScope.launch { repository.setEdgeWidth(widthDp) }
    }

    fun setEdgeHeight(heightDp: Float) {
        viewModelScope.launch { repository.setEdgeHeight(heightDp) }
    }

    fun setBubbleDoubleTapAction(action: String) {
        viewModelScope.launch { repository.setBubbleDoubleTapAction(action) }
    }

    fun setBubbleLongPressAction(action: String) {
        viewModelScope.launch { repository.setBubbleLongPressAction(action) }
    }
}
