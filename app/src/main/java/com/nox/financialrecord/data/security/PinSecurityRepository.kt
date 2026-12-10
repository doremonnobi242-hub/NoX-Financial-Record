package com.nox.financialrecord.data.security

sealed class PinActionResult {
    object Success : PinActionResult()
    data class Error(val message: String) : PinActionResult()
    data class LockedOut(val remainingSeconds: Long) : PinActionResult()
}

class PinSecurityRepository(
    private val store: VaultCryptoStore
) {

    fun isPinConfigured(): Boolean =
        store.hasKey(KEY_PRIMARY_PIN) && store.hasKey(KEY_RECOVERY_PIN)

    fun remainingLockoutSeconds(nowMillis: Long = System.currentTimeMillis()): Long {
        val lockUntil = store.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val remainingMs = lockUntil - nowMillis
        if (remainingMs <= 0L) return 0L
        return (remainingMs + 999L) / 1000L
    }

    fun setupPins(
        primaryPin: String,
        confirmPin: String,
        recoveryPin: String,
        confirmRecoveryPin: String
    ): PinActionResult {
        validatePinFormat(primaryPin, "PIN")?.let { return PinActionResult.Error(it) }
        if (primaryPin != confirmPin) {
            return PinActionResult.Error("Confirm PIN match nahi kar raha")
        }
        validatePinFormat(recoveryPin, "Recovery PIN")?.let { return PinActionResult.Error(it) }
        if (recoveryPin != confirmRecoveryPin) {
            return PinActionResult.Error("Confirm Recovery PIN match nahi kar raha")
        }
        if (primaryPin == recoveryPin) {
            return PinActionResult.Error("Recovery PIN alag hona chahiye (Primary PIN jaisa nahi)")
        }

        store.saveHashedSecret(KEY_PRIMARY_PIN, primaryPin)
        store.saveHashedSecret(KEY_RECOVERY_PIN, recoveryPin)
        clearFailureState()
        return PinActionResult.Success
    }

    fun verifyPrimaryPin(
        candidatePin: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PinActionResult {
        val lockout = remainingLockoutSeconds(nowMillis)
        if (lockout > 0L) return PinActionResult.LockedOut(lockout)
        if (!isPinConfigured()) return PinActionResult.Error("PIN set nahi hai")
        if (candidatePin.isBlank()) return PinActionResult.Error("PIN enter karo")

        return if (store.verifyHashedSecret(KEY_PRIMARY_PIN, candidatePin)) {
            clearFailureState()
            PinActionResult.Success
        } else {
            registerFailedAttempt("Galat PIN", nowMillis)
        }
    }

    fun changePrimaryPin(
        currentPin: String,
        newPrimaryPin: String,
        confirmNewPin: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PinActionResult {
        val lockout = remainingLockoutSeconds(nowMillis)
        if (lockout > 0L) return PinActionResult.LockedOut(lockout)
        if (!isPinConfigured()) return PinActionResult.Error("Pehle Dashboard se Vault PIN set karo")
        if (currentPin.isBlank()) return PinActionResult.Error("Current PIN enter karo")

        if (!store.verifyHashedSecret(KEY_PRIMARY_PIN, currentPin)) {
            return registerFailedAttempt("Galat Current PIN", nowMillis)
        }

        validatePinFormat(newPrimaryPin, "Naya PIN")?.let { return PinActionResult.Error(it) }
        if (newPrimaryPin != confirmNewPin) {
            return PinActionResult.Error("Confirm PIN match nahi kar raha")
        }
        if (newPrimaryPin == currentPin) {
            return PinActionResult.Error("Naya PIN purane PIN se alag hona chahiye")
        }
        if (store.verifyHashedSecret(KEY_RECOVERY_PIN, newPrimaryPin)) {
            return PinActionResult.Error("Naya PIN aur Recovery PIN same nahi ho sakte")
        }

        store.saveHashedSecret(KEY_PRIMARY_PIN, newPrimaryPin)
        clearFailureState()
        return PinActionResult.Success
    }

    fun resetPinWithRecovery(
        recoveryPin: String,
        newPrimaryPin: String,
        confirmNewPin: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PinActionResult {
        val lockout = remainingLockoutSeconds(nowMillis)
        if (lockout > 0L) return PinActionResult.LockedOut(lockout)
        if (!isPinConfigured()) return PinActionResult.Error("Recovery PIN configured nahi hai")
        if (recoveryPin.isBlank()) return PinActionResult.Error("Recovery PIN enter karo")

        if (!store.verifyHashedSecret(KEY_RECOVERY_PIN, recoveryPin)) {
            return registerFailedAttempt("Galat Recovery PIN", nowMillis)
        }

        validatePinFormat(newPrimaryPin, "Naya PIN")?.let { return PinActionResult.Error(it) }
        if (newPrimaryPin != confirmNewPin) {
            return PinActionResult.Error("Confirm PIN match nahi kar raha")
        }
        if (newPrimaryPin == recoveryPin) {
            return PinActionResult.Error("Naya PIN aur Recovery PIN same nahi ho sakte")
        }

        store.saveHashedSecret(KEY_PRIMARY_PIN, newPrimaryPin)
        clearFailureState()
        return PinActionResult.Success
    }

    private fun validatePinFormat(pin: String, label: String): String? {
        if (pin.length !in MIN_PIN_LENGTH..MAX_PIN_LENGTH) {
            return "$label $MIN_PIN_LENGTH se $MAX_PIN_LENGTH digits ka hona chahiye"
        }
        if (!pin.all { it.isDigit() }) {
            return "$label mein sirf numbers (0-9) allowed hain"
        }
        return null
    }

    private fun registerFailedAttempt(prefix: String, nowMillis: Long): PinActionResult {
        val nextFailures = store.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        return if (nextFailures >= MAX_FAILED_ATTEMPTS) {
            store.putInt(KEY_FAILED_ATTEMPTS, 0)
            store.putLong(KEY_LOCKOUT_UNTIL, nowMillis + LOCKOUT_DURATION_MS)
            PinActionResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
        } else {
            store.putInt(KEY_FAILED_ATTEMPTS, nextFailures)
            val left = MAX_FAILED_ATTEMPTS - nextFailures
            PinActionResult.Error("$prefix ($left attempts bache hain)")
        }
    }

    private fun clearFailureState() {
        store.putInt(KEY_FAILED_ATTEMPTS, 0)
        store.putLong(KEY_LOCKOUT_UNTIL, 0L)
    }

    companion object {
        private const val KEY_PRIMARY_PIN = "primary_pin_hash_v1"
        private const val KEY_RECOVERY_PIN = "recovery_pin_hash_v1"
        private const val KEY_FAILED_ATTEMPTS = "failed_pin_attempts"
        private const val KEY_LOCKOUT_UNTIL = "pin_lockout_until_ms"
        private const val MIN_PIN_LENGTH = 4
        private const val MAX_PIN_LENGTH = 6
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
    }
}
