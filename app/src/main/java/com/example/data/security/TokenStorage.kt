package com.example.data.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.veloDataStore: DataStore<Preferences> by preferencesDataStore(name = "velofinance_secure_prefs")

/**
 * Separates ordinary encrypted session tokens from biometric-protected encrypted tokens.
 * Never persists plaintext JWTs or passwords.
 */
class TokenStorage(
    private val context: Context,
    private val cryptoManager: BiometricCryptoManager
) {

    companion object {
        private val KEY_SESSION_TOKEN_ENC = stringPreferencesKey("enc_session_token")
        private val KEY_BIOMETRIC_TOKEN_ENC = stringPreferencesKey("enc_biometric_token")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    }

    suspend fun isBiometricEnabled(): Boolean {
        val prefs = context.veloDataStore.data.first()
        return prefs[KEY_BIOMETRIC_ENABLED] == true && !prefs[KEY_BIOMETRIC_TOKEN_ENC].isNullOrBlank()
    }

    suspend fun getEncryptedBiometricBlob(): String? {
        val prefs = context.veloDataStore.data.first()
        return prefs[KEY_BIOMETRIC_TOKEN_ENC]
    }

    suspend fun saveStandardSessionToken(jwt: String) {
        val encrypted = cryptoManager.encryptSessionToken(jwt)
        context.veloDataStore.edit { prefs ->
            prefs[KEY_SESSION_TOKEN_ENC] = encrypted
            prefs.remove(KEY_BIOMETRIC_TOKEN_ENC)
            prefs[KEY_BIOMETRIC_ENABLED] = false
        }
        cryptoManager.deleteBiometricKey()
    }

    suspend fun loadStandardSessionToken(): String? {
        val prefs = context.veloDataStore.data.first()
        val blob = prefs[KEY_SESSION_TOKEN_ENC] ?: return null
        return cryptoManager.decryptSessionToken(blob)
    }

    /**
     * Stores the biometric-sealed JWT blob and clears any ordinary auto-login token
     * so nothing can bypass the biometric lock screen on app launch.
     */
    suspend fun saveBiometricSealedToken(encryptedBlob: String) {
        context.veloDataStore.edit { prefs ->
            prefs[KEY_BIOMETRIC_TOKEN_ENC] = encryptedBlob
            prefs[KEY_BIOMETRIC_ENABLED] = true
            prefs.remove(KEY_SESSION_TOKEN_ENC)
        }
    }

    /**
     * Disables biometric login while keeping the current authenticated session active.
     */
    suspend fun disableBiometricKeepSession(activeJwt: String) {
        val encrypted = cryptoManager.encryptSessionToken(activeJwt)
        context.veloDataStore.edit { prefs ->
            prefs[KEY_SESSION_TOKEN_ENC] = encrypted
            prefs.remove(KEY_BIOMETRIC_TOKEN_ENC)
            prefs[KEY_BIOMETRIC_ENABLED] = false
        }
        cryptoManager.deleteBiometricKey()
    }

    /**
     * Clears only biometric storage (e.g. on key invalidation or 401 expiry).
     */
    suspend fun clearBiometricOnly() {
        context.veloDataStore.edit { prefs ->
            prefs.remove(KEY_BIOMETRIC_TOKEN_ENC)
            prefs[KEY_BIOMETRIC_ENABLED] = false
        }
        cryptoManager.deleteBiometricKey()
    }

    /**
     * Full logout cleanup: deletes ordinary token, biometric token, biometric key, and preference.
     */
    suspend fun clearAll() {
        context.veloDataStore.edit { prefs ->
            prefs.remove(KEY_SESSION_TOKEN_ENC)
            prefs.remove(KEY_BIOMETRIC_TOKEN_ENC)
            prefs[KEY_BIOMETRIC_ENABLED] = false
        }
        cryptoManager.deleteBiometricKey()
    }
}
