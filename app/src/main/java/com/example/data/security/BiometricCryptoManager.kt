package com.example.data.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

sealed interface BiometricAvailability {
    data object Available : BiometricAvailability
    data class Unavailable(val reason: String) : BiometricAvailability
}

sealed interface BiometricCryptoResult {
    data class Success(val payload: String) : BiometricCryptoResult
    data object Cancelled : BiometricCryptoResult
    data object Lockout : BiometricCryptoResult
    data object KeyInvalidated : BiometricCryptoResult
    data class Error(val message: String) : BiometricCryptoResult
}

/**
 * Hardware-backed Android Keystore AES-256-GCM cryptography for:
 * 1) Standard session JWT encryption at rest (no biometric prompt).
 * 2) Biometric-bound JWT encryption requiring Strong BiometricPrompt CryptoObject authentication.
 *
 * Uses a single BiometricPrompt CryptoObject operation so users never face duplicate prompts.
 */
class BiometricCryptoManager {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val SESSION_KEY_ALIAS = "velofinance_session_aes_key_v1"
        private const val BIOMETRIC_KEY_ALIAS = "velofinance_biometric_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val DELIMITER = ":"
    }

    fun checkBiometricAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        val status = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        return when (status) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.Available
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                BiometricAvailability.Unavailable("This device does not have biometric hardware.")
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                BiometricAvailability.Unavailable("Biometric hardware is currently unavailable. Try again later.")
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                BiometricAvailability.Unavailable("No fingerprint is enrolled on this device. Add one in Android Settings first.")
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                BiometricAvailability.Unavailable("A system security update is required before using biometric login.")
            else ->
                BiometricAvailability.Unavailable("Biometric authentication is not supported on this device.")
        }
    }

    // --- Standard encrypted session token (biometric disabled) ---

    fun encryptSessionToken(plainToken: String): String {
        val key = getOrCreateSessionKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val encrypted = cipher.doFinal(plainToken.toByteArray(StandardCharsets.UTF_8))
        val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return "$ivB64$DELIMITER$ctB64"
    }

    fun decryptSessionToken(blob: String): String? {
        return try {
            val parts = blob.split(DELIMITER)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ct = Base64.decode(parts[1], Base64.NO_WRAP)
            val key = getOrCreateSessionKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    // --- Biometric-protected token (biometric enabled) ---

    fun deleteBiometricKey() {
        try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                ks.deleteEntry(BIOMETRIC_KEY_ALIAS)
            }
        } catch (_: Exception) {
            // Safe cleanup ignore
        }
    }

    /**
     * Prompts the user with a single BiometricPrompt to authenticate and encrypt [plainToken]
     * with a freshly generated hardware-backed biometric key.
     */
    fun encryptWithBiometric(
        activity: FragmentActivity,
        plainToken: String,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onResult: (BiometricCryptoResult) -> Unit
    ) {
        val cipher = try {
            // Recreate fresh key when enabling so enrollment state is clean
            deleteBiometricKey()
            val key = createBiometricKey()
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, key)
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            deleteBiometricKey()
            onResult(BiometricCryptoResult.KeyInvalidated)
            return
        } catch (e: Exception) {
            onResult(
                BiometricCryptoResult.Error(
                    "Unable to prepare biometric security on this device."
                )
            )
            return
        }

        launchBiometricPrompt(
            activity = activity,
            cipher = cipher,
            title = title,
            subtitle = subtitle,
            negativeButtonText = negativeButtonText,
            onAuthenticated = { authedCipher ->
                try {
                    val encrypted = authedCipher.doFinal(plainToken.toByteArray(StandardCharsets.UTF_8))
                    val ivB64 = Base64.encodeToString(authedCipher.iv, Base64.NO_WRAP)
                    val ctB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
                    onResult(BiometricCryptoResult.Success("$ivB64$DELIMITER$ctB64"))
                } catch (_: Exception) {
                    onResult(BiometricCryptoResult.Error("Failed to seal session with biometrics."))
                }
            },
            onResult = onResult
        )
    }

    /**
     * Prompts the user with a single BiometricPrompt to authenticate and decrypt [encryptedBlob].
     */
    fun decryptWithBiometric(
        activity: FragmentActivity,
        encryptedBlob: String,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onResult: (BiometricCryptoResult) -> Unit
    ) {
        val parts = encryptedBlob.split(DELIMITER)
        if (parts.size != 2) {
            onResult(BiometricCryptoResult.KeyInvalidated)
            return
        }

        val cipher = try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val key = getExistingBiometricKey() ?: run {
                onResult(BiometricCryptoResult.KeyInvalidated)
                return
            }
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            deleteBiometricKey()
            onResult(BiometricCryptoResult.KeyInvalidated)
            return
        } catch (_: Exception) {
            onResult(BiometricCryptoResult.KeyInvalidated)
            return
        }

        val ciphertext = try {
            Base64.decode(parts[1], Base64.NO_WRAP)
        } catch (_: Exception) {
            onResult(BiometricCryptoResult.KeyInvalidated)
            return
        }

        launchBiometricPrompt(
            activity = activity,
            cipher = cipher,
            title = title,
            subtitle = subtitle,
            negativeButtonText = negativeButtonText,
            onAuthenticated = { authedCipher ->
                try {
                    val plain = String(authedCipher.doFinal(ciphertext), StandardCharsets.UTF_8)
                    onResult(BiometricCryptoResult.Success(plain))
                } catch (_: Exception) {
                    onResult(BiometricCryptoResult.KeyInvalidated)
                }
            },
            onResult = onResult
        )
    }

    private fun launchBiometricPrompt(
        activity: FragmentActivity,
        cipher: Cipher,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onAuthenticated: (Cipher) -> Unit,
        onResult: (BiometricCryptoResult) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val authedCipher = result.cryptoObject?.cipher
                if (authedCipher != null) {
                    onAuthenticated(authedCipher)
                } else {
                    onResult(BiometricCryptoResult.Error("Biometric verification could not unlock key."))
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED -> onResult(BiometricCryptoResult.Cancelled)

                    BiometricPrompt.ERROR_LOCKOUT,
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> onResult(BiometricCryptoResult.Lockout)

                    BiometricPrompt.ERROR_NO_BIOMETRICS,
                    BiometricPrompt.ERROR_HW_NOT_PRESENT,
                    BiometricPrompt.ERROR_HW_UNAVAILABLE -> onResult(
                        BiometricCryptoResult.Error(errString.toString())
                    )

                    else -> onResult(BiometricCryptoResult.Error(errString.toString()))
                }
            }

            override fun onAuthenticationFailed() {
                // System prompt remains open and displays "Not recognized" automatically.
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setConfirmationRequired(false)
            .build()

        val biometricPrompt = BiometricPrompt(activity, executor, callback)
        biometricPrompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
    }

    private fun getOrCreateSessionKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(SESSION_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            SESSION_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun getExistingBiometricKey(): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return ks.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey
    }

    private fun createBiometricKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            BIOMETRIC_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }

        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }
}
