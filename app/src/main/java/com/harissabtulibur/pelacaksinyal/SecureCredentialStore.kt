package com.harissabtulibur.pelacaksinyal

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredRouterProfile(
    val routerIp: String,
    val username: String,
    val brand: RouterBrand,
    val modelName: String,
    val useHttps: Boolean,
    val port: Int,
    val hasEncryptedPassword: Boolean
)

/**
 * Menyimpan kredensial administrator router secara aman.
 * Password dienkripsi menggunakan Android Keystore (AES-256-GCM / NoPadding)
 * dan tidak pernah ditulis ke penyimpanan dalam bentuk plaintext.
 */
class SecureCredentialStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveRouterProfile(config: RouterConfig, savePassword: Boolean) {
        val editor = prefs.edit()
            .putString(KEY_ROUTER_IP, config.routerIp.trim())
            .putString(KEY_USERNAME, config.username.trim())
            .putString(KEY_BRAND, config.brand.name)
            .putString(KEY_MODEL, config.modelName.trim())
            .putBoolean(KEY_USE_HTTPS, config.useHttps)
            .putInt(KEY_PORT, config.port.coerceIn(1, 65535))

        if (savePassword && config.password.isNotEmpty()) {
            try {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
                val iv = cipher.iv
                val cipherText = cipher.doFinal(config.password.toByteArray(StandardCharsets.UTF_8))

                editor.putString(KEY_ENC_PASSWORD, Base64.encodeToString(cipherText, Base64.NO_WRAP))
                editor.putString(KEY_ENC_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            } catch (_: Exception) {
                // Jika keystore mengalami kendala perangkat, pastikan tidak pernah menyimpan plaintext
                editor.remove(KEY_ENC_PASSWORD)
                editor.remove(KEY_ENC_IV)
            }
        } else if (!savePassword) {
            editor.remove(KEY_ENC_PASSWORD)
            editor.remove(KEY_ENC_IV)
        }
        editor.apply()
    }

    fun loadRouterProfile(): StoredRouterProfile {
        val brandName = prefs.getString(KEY_BRAND, RouterBrand.ZTE.name) ?: RouterBrand.ZTE.name
        val brand = RouterBrand.entries.firstOrNull { it.name == brandName } ?: RouterBrand.ZTE
        val useHttps = prefs.getBoolean(KEY_USE_HTTPS, false)
        val defaultPort = if (useHttps) 443 else 80
        val hasEncrypted = !prefs.getString(KEY_ENC_PASSWORD, null).isNullOrBlank() &&
            !prefs.getString(KEY_ENC_IV, null).isNullOrBlank()

        return StoredRouterProfile(
            routerIp = prefs.getString(KEY_ROUTER_IP, "") ?: "",
            username = prefs.getString(KEY_USERNAME, "") ?: "",
            brand = brand,
            modelName = prefs.getString(KEY_MODEL, brand.suggestedModels.first()) ?: brand.suggestedModels.first(),
            useHttps = useHttps,
            port = prefs.getInt(KEY_PORT, defaultPort).coerceIn(1, 65535),
            hasEncryptedPassword = hasEncrypted
        )
    }

    fun decryptSavedPassword(): String? {
        val encBase64 = prefs.getString(KEY_ENC_PASSWORD, null) ?: return null
        val ivBase64 = prefs.getString(KEY_ENC_IV, null) ?: return null
        return try {
            val cipherText = Base64.decode(encBase64, Base64.NO_WRAP)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
            val plainBytes = cipher.doFinal(cipherText)
            String(plainBytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun clearSavedPassword() {
        prefs.edit()
            .remove(KEY_ENC_PASSWORD)
            .remove(KEY_ENC_IV)
            .apply()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "pelacak_sinyal_router_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "pelacak_router_secure_prefs"

        private const val KEY_ROUTER_IP = "router_ip"
        private const val KEY_USERNAME = "username"
        private const val KEY_BRAND = "brand"
        private const val KEY_MODEL = "model_name"
        private const val KEY_USE_HTTPS = "use_https"
        private const val KEY_PORT = "port"
        private const val KEY_ENC_PASSWORD = "enc_password"
        private const val KEY_ENC_IV = "enc_iv"
    }
}
