package com.nox.financialrecord.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.repository.BackupExportResult
import com.nox.financialrecord.data.repository.BackupInspectResult
import com.nox.financialrecord.data.repository.BackupPreview
import com.nox.financialrecord.data.repository.BackupRepository
import com.nox.financialrecord.data.repository.BackupRestoreResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SettingsUiState(
    val walletCount: Int = 0,
    val transactionCount: Int = 0,
    val isBusy: Boolean = false,
    val pendingRestorePreview: BackupPreview? = null,
    val lastStatusMessage: String? = null,
    val isLastStatusError: Boolean = false
)

private data class InternalSettingsState(
    val isBusy: Boolean = false,
    val pendingRestoreJson: String? = null,
    val pendingRestorePreview: BackupPreview? = null,
    val lastStatusMessage: String? = null,
    val isLastStatusError: Boolean = false
)

class SettingsViewModel(
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val internalState = MutableStateFlow(InternalSettingsState())

    val uiState: StateFlow<SettingsUiState> = combine(
        backupRepository.observeRecordCounts(),
        internalState
    ) { counts, internal ->
        SettingsUiState(
            walletCount = counts.walletCount,
            transactionCount = counts.transactionCount,
            isBusy = internal.isBusy,
            pendingRestorePreview = internal.pendingRestorePreview,
            lastStatusMessage = internal.lastStatusMessage,
            isLastStatusError = internal.isLastStatusError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun buildDefaultBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.ENGLISH).format(Date())
        return "NoX-Backup-$stamp.json"
    }

    fun exportBackupToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        onComplete: (String) -> Unit
    ) {
        if (internalState.value.isBusy) return
        viewModelScope.launch {
            internalState.update { it.copy(isBusy = true) }
            val (message, isError) = withContext(Dispatchers.IO) {
                when (val exported = backupRepository.createBackupJson()) {
                    is BackupExportResult.Error -> exported.message to true
                    is BackupExportResult.Success -> {
                        try {
                            val outStream = try {
                                contentResolver.openOutputStream(uri, "wt")
                            } catch (_: Exception) {
                                contentResolver.openOutputStream(uri)
                            } ?: throw IllegalStateException("File save location open nahi ho payi")

                            outStream.use {
                                it.write(exported.jsonContent.toByteArray(Charsets.UTF_8))
                            }
                            "Backup saved! (${exported.walletCount} wallets, ${exported.transactionCount} entries)" to false
                        } catch (e: Exception) {
                            "Backup file save nahi ho payi: ${e.message ?: "Write error"}" to true
                        }
                    }
                }
            }
            internalState.update {
                it.copy(
                    isBusy = false,
                    lastStatusMessage = message,
                    isLastStatusError = isError
                )
            }
            onComplete(message)
        }
    }

    fun inspectRestoreUri(
        contentResolver: ContentResolver,
        uri: Uri,
        onError: (String) -> Unit
    ) {
        if (internalState.value.isBusy) return
        viewModelScope.launch {
            internalState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.IO) {
                try {
                    val rawJson = readTextSafely(contentResolver, uri)
                    when (val check = backupRepository.inspectBackup(rawJson)) {
                        is BackupInspectResult.Valid -> Result.success(rawJson to check.preview)
                        is BackupInspectResult.Invalid -> Result.failure(IllegalArgumentException(check.message))
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            result.fold(
                onSuccess = { (rawJson, preview) ->
                    internalState.update {
                        it.copy(
                            isBusy = false,
                            pendingRestoreJson = rawJson,
                            pendingRestorePreview = preview
                        )
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Backup file read nahi ho payi"
                    internalState.update {
                        it.copy(
                            isBusy = false,
                            lastStatusMessage = msg,
                            isLastStatusError = true
                        )
                    }
                    onError(msg)
                }
            )
        }
    }

    fun cancelPendingRestore() {
        internalState.update {
            it.copy(pendingRestoreJson = null, pendingRestorePreview = null)
        }
    }

    fun confirmPendingRestore(onComplete: (String) -> Unit) {
        val current = internalState.value
        val rawJson = current.pendingRestoreJson ?: return
        if (current.isBusy) return

        viewModelScope.launch {
            internalState.update {
                it.copy(
                    isBusy = true,
                    pendingRestoreJson = null,
                    pendingRestorePreview = null
                )
            }
            val (message, isError) = withContext(Dispatchers.IO) {
                when (val restored = backupRepository.restoreBackup(rawJson)) {
                    is BackupRestoreResult.Success ->
                        "Restore complete! (${restored.walletCount} wallets, ${restored.transactionCount} entries)" to false
                    is BackupRestoreResult.Error ->
                        restored.message to true
                }
            }
            internalState.update {
                it.copy(
                    isBusy = false,
                    lastStatusMessage = message,
                    isLastStatusError = isError
                )
            }
            onComplete(message)
        }
    }

    private fun readTextSafely(contentResolver: ContentResolver, uri: Uri): String {
        val stream = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Selected file open nahi ho payi")
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_BACKUP_BYTES) {
                    throw IllegalArgumentException("File bohot badi hai (max 10 MB allowed)")
                }
                out.write(buffer, 0, read)
            }
            return out.toByteArray().toString(Charsets.UTF_8)
        }
    }

    companion object {
        private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    }
}

class SettingsViewModelFactory(
    private val backupRepository: BackupRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(backupRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
