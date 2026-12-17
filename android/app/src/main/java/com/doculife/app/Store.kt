package com.doculife.app

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object Store {
    private const val PREFS = "doculife"
    private const val KEY_ALIAS = "doculife_secret"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return kg.generateKey()
    }

    fun saveSecret(context: Context, server: String, user: String, appPassword: String) {
        val c = Cipher.getInstance(TRANSFORMATION)
        c.init(Cipher.ENCRYPT_MODE, secretKey())
        val raw = c.iv + c.doFinal(appPassword.toByteArray(Charsets.UTF_8))
        prefs(context).edit()
            .putString("server", server)
            .putString("user", user)
            .putString("secret", Base64.encodeToString(raw, Base64.NO_WRAP))
            .apply()
    }

    fun server(context: Context): String? = prefs(context).getString("server", null)
    fun user(context: Context): String? = prefs(context).getString("user", null)

    fun appPassword(context: Context): String? {
        val encoded = prefs(context).getString("secret", null) ?: return null
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        val c = Cipher.getInstance(TRANSFORMATION)
        c.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, raw.copyOfRange(0, 12)))
        return String(c.doFinal(raw.copyOfRange(12, raw.size)), Charsets.UTF_8)
    }

    fun saveRoot(context: Context, uri: Uri) {
        prefs(context).edit().putString("root", uri.toString()).apply()
    }

    fun root(context: Context): Uri? =
        prefs(context).getString("root", null)?.let { Uri.parse(it) }

    fun configured(context: Context): Boolean =
        server(context) != null && user(context) != null && appPassword(context) != null && root(context) != null
}
