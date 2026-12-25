package com.example.data.export

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.Base64

/**
 * Encrypts generated PDF bytes with standard AES-256 PDF password protection
 * using pdfbox-android so files open in any standard PDF viewer when unlocked.
 */
object PdfEncryptor {

    const val MIN_PASSPHRASE_LENGTH = 8
    private const val OWNER_PASSWORD_BYTES = 32
    private val secureRandom = SecureRandom()

    @Volatile
    private var initialized = false

    private fun ensureInitialized(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    initialized = true
                }
            }
        }
    }

    fun encryptPdfBytes(
        context: Context,
        rawPdfBytes: ByteArray,
        userPassphrase: String
    ): ByteArray {
        val cleanUserPass = userPassphrase.trim()
        require(cleanUserPass.length >= MIN_PASSPHRASE_LENGTH) {
            "PDF passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
        }
        ensureInitialized(context)

        val ownerBytes = ByteArray(OWNER_PASSWORD_BYTES)
        secureRandom.nextBytes(ownerBytes)
        val ownerPassword = Base64.getEncoder().encodeToString(ownerBytes)

        val permissions = AccessPermission().apply {
            setCanPrint(true)
            setCanExtractContent(true)
            setCanExtractForAccessibility(true)
            setCanModify(false)
            setCanModifyAnnotations(false)
            setCanFillInForm(false)
            setCanAssembleDocument(false)
        }

        val policy = StandardProtectionPolicy(ownerPassword, cleanUserPass, permissions).apply {
            encryptionKeyLength = 256
            setPreferAES(true)
        }

        PDDocument.load(rawPdfBytes).use { document ->
            document.protect(policy)
            val output = ByteArrayOutputStream()
            document.save(output)
            return output.toByteArray()
        }
    }
}
