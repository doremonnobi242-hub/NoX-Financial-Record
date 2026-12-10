package com.nox.financialrecord.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.local.CustomTagEntity
import com.nox.financialrecord.data.repository.BackupExportResult
import com.nox.financialrecord.data.repository.BackupInspectResult
import com.nox.financialrecord.data.repository.BackupPreview
import com.nox.financialrecord.data.repository.BackupRepository
import com.nox.financialrecord.data.repository.BackupRestoreResult
import com.nox.financialrecord.data.repository.CsvExportResult
import com.nox.financialrecord.data.repository.FinancialLimits
import com.nox.financialrecord.data.repository.SettingsActionResult
import com.nox.financialrecord.data.repository.SettingsRepository
import com.nox.financialrecord.data.security.PinActionResult
import com.nox.financialrecord.data.security.PinSecurityRepository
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
    val limits: FinancialLimits = FinancialLimits(),
    val customIncomeSources: List<CustomTagEntity> = emptyList(),
    val customSpendCategories: List<CustomTagEntity> = emptyList(),
    val isPinConfigured: Boolean = false,
    val isBusy: Boolean = false,
    val pendingRestorePreview: BackupPreview? = null,
    val lastStatusMessage: String? = null,
    val isLastStatusError: Boolean = false
)

private data class InternalSettingsState(
    val isPinConfigured: Boolean = false,
    val isBusy: Boolean = false,
    val pendingRestoreJson: String? = null,
    val pendingRestorePreview: BackupPreview? = null,
    val lastStatusMessage: String? = null,
    val isLastStatusError: Boolean = false
)

class SettingsViewModel(
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val pinSecurityRepository: PinSecurityRepository
) : ViewModel() {

    private val internalState = MutableStateFlow(
        InternalSettingsState(isPinConfigured = pinSecurityRepository.isPinConfigured())
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        backupRepository.observeRecordCounts(),
        settingsRepository.observeFinancialLimits(),
        settingsRepository.observeCustomIncomeSources(),
        settingsRepository.observeCustomSpendCategories(),
        internalState
    ) { counts, limits, incomeTags, spendTags, internal ->
        SettingsUiState(
            walletCount = counts.walletCount,
            transactionCount = counts.transactionCount,
            limits = limits,
            customIncomeSources = incomeTags,
            customSpendCategories = spendTags,
            isPinConfigured = internal.isPinConfigured,
            isBusy = internal.isBusy,
            pendingRestorePreview = internal.pendingRestorePreview,
            lastStatusMessage = internal.lastStatusMessage,
            isLastStatusError = internal.isLastStatusError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(isPinConfigured = pinSecurityRepository.isPinConfigured())
    )

    fun refreshPinStatus() {
        internalState.update { it.copy(isPinConfigured = pinSecurityRepository.isPinConfigured()) }
    }

    fun buildDefaultBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.ENGLISH).format(Date())
        return "NoX-Backup-$stamp.json"
    }

    fun buildDefaultCsvFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.ENGLISH).format(Date())
        return "NoX-Ledger-$stamp.csv"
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
                        writeUtf8ToUri(
                            contentResolver = contentResolver,
                            uri = uri,
                            content = exported.jsonContent,
                            successMessage = "Backup saved! (${exported.walletCount} wallets, ${exported.transactionCount} entries)",
                            errorPrefix = "Backup file save nahi ho payi"
                        )
                    }
                }
            }
            finishWithStatus(message, isError, onComplete)
        }
    }

    fun exportCsvToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        onComplete: (String) -> Unit
    ) {
        if (internalState.value.isBusy) return
        viewModelScope.launch {
            internalState.update { it.copy(isBusy = true) }
            val (message, isError) = withContext(Dispatchers.IO) {
                when (val exported = settingsRepository.createCsvLedger()) {
                    is CsvExportResult.Error -> exported.message to true
                    is CsvExportResult.Success -> {
                        writeUtf8ToUri(
                            contentResolver = contentResolver,
                            uri = uri,
                            content = exported.csvContent,
                            successMessage = "CSV exported! (${exported.rowCount} transactions)",
                            errorPrefix = "CSV file save nahi ho payi"
                        )
                    }
                }
            }
            finishWithStatus(message, isError, onComplete)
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
                    finishWithStatus(err.message ?: "Backup file read nahi ho payi", true, onError)
                }
            )
        }
    }

    fun cancelPendingRestore() {
        internalState.update { it.copy(pendingRestoreJson = null, pendingRestorePreview = null) }
    }

    fun confirmPendingRestore(onComplete: (String) -> Unit) {
        val current = internalState.value
        val rawJson = current.pendingRestoreJson ?: return
        if (current.isBusy) return

        viewModelScope.launch {
            internalState.update {
                it.copy(isBusy = true, pendingRestoreJson = null, pendingRestorePreview = null)
            }
            val (message, isError) = withContext(Dispatchers.IO) {
                when (val restored = backupRepository.restoreBackup(rawJson)) {
                    is BackupRestoreResult.Success ->
                        "Restore complete! (${restored.walletCount} wallets, ${restored.transactionCount} entries)" to false
                    is BackupRestoreResult.Error -> restored.message to true
                }
            }
            finishWithStatus(message, isError, onComplete)
        }
    }

    fun saveFinancialLimits(
        monthlyBudgetInput: String,
        savingsGoalInput: String,
        lowBalanceInput: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val budgetPaise = parseOptionalRupeesToPaise(monthlyBudgetInput)
            ?: return onError("Monthly Budget mein valid amount enter karo (e.g. 5000)")
        val goalPaise = parseOptionalRupeesToPaise(savingsGoalInput)
            ?: return onError("Savings Goal mein valid amount enter karo (e.g. 20000)")
        val lowBalancePaise = parseOptionalRupeesToPaise(lowBalanceInput)
            ?: return onError("Low-Balance Alert mein valid amount enter karo (e.g. 500)")

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                settingsRepository.saveFinancialLimits(budgetPaise, goalPaise, lowBalancePaise)
            }
            when (result) {
                is SettingsActionResult.Success -> finishWithStatus(result.message, false, onSuccess)
                is SettingsActionResult.Error -> onError(result.message)
            }
        }
    }

    fun addCustomTag(
        tagType: String,
        rawName: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                settingsRepository.addCustomTag(tagType, rawName)
            }
            when (result) {
                is SettingsActionResult.Success -> finishWithStatus(result.message, false, onSuccess)
                is SettingsActionResult.Error -> onError(result.message)
            }
        }
    }

    fun deleteCustomTag(id: Long, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                settingsRepository.deleteCustomTag(id)
            }
            when (result) {
                is SettingsActionResult.Success -> finishWithStatus(result.message, false, onComplete)
                is SettingsActionResult.Error -> finishWithStatus(result.message, true, onComplete)
            }
        }
    }

    fun changeVaultPin(
        currentPin: String,
        newPin: String,
        confirmPin: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                pinSecurityRepository.changePrimaryPin(
                    currentPin = currentPin,
                    newPrimaryPin = newPin,
                    confirmNewPin = confirmPin
                )
            }
            refreshPinStatus()
            when (result) {
                is PinActionResult.Success -> finishWithStatus("Vault PIN change ho gaya!", false, onSuccess)
                is PinActionResult.Error -> onError(result.message)
                is PinActionResult.LockedOut ->
                    onError("Bohot galat attempts! ${result.remainingSeconds}s baad try karo")
            }
        }
    }

    private fun finishWithStatus(message: String, isError: Boolean, callback: (String) -> Unit) {
        internalState.update {
            it.copy(isBusy = false, lastStatusMessage = message, isLastStatusError = isError)
        }
        callback(message)
    }

    private fun writeUtf8ToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        content: String,
        successMessage: String,
        errorPrefix: String
    ): Pair<String, Boolean> = try {
        val outStream = try {
            contentResolver.openOutputStream(uri, "wt")
        } catch (_: Exception) {
            contentResolver.openOutputStream(uri)
        } ?: throw IllegalStateException("File save location open nahi ho payi")

        outStream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
        successMessage to false
    } catch (e: Exception) {
        "$errorPrefix: ${e.message ?: "Write error"}" to true
    }

    private fun parseOptionalRupeesToPaise(input: String): Long? {
        val clean = input.trim().replace(",", "")
        if (clean.isEmpty()) return 0L
        if (!clean.matches(Regex("^\\d+(\\.\\d{1,2})?$"))) return null
        val parts = clean.split('.')
        val rupees = parts[0].toLongOrNull() ?: return null
        if (rupees > 100_000_000L) return null
        val paise = if (parts.size == 2) {
            parts[1].padEnd(2, '0').toLongOrNull() ?: return null
        } else {
            0L
        }
        return rupees * 100L + paise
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
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val pinSecurityRepository: PinSecurityRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(backupRepository, settingsRepository, pinSecurityRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
