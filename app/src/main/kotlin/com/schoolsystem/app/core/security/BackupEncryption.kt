package com.schoolsystem.app.core.security

import com.schoolsystem.app.core.config.AppConfig
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object BackupEncryption {
    private const val MAGIC = "SCHS-AES256-GCM"
    private const val NONCE_BYTES = 12
    private const val KEY_FILE_NAME = "backup.key"

    fun encrypt(source: Path, target: Path) {
        val plaintext = Files.readAllBytes(source)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val nonce = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
        cipher.init(Cipher.ENCRYPT_MODE, loadOrCreateKey(), GCMParameterSpec(128, nonce))
        val ciphertext = cipher.doFinal(plaintext)
        val magic = MAGIC.toByteArray(StandardCharsets.US_ASCII)
        val header = ByteBuffer.allocate(Integer.BYTES + magic.size + NONCE_BYTES)
            .putInt(magic.size)
            .put(magic)
            .put(nonce)
            .array()
        Files.write(target, header + ciphertext, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)
    }

    fun decrypt(source: Path, target: Path) {
        val payload = Files.readAllBytes(source)
        val buffer = ByteBuffer.wrap(payload)
        require(buffer.remaining() >= Integer.BYTES) { "نسخة مشفرة غير صالحة" }
        val magicSize = buffer.int
        require(magicSize == MAGIC.length) { "نسخة مشفرة بتهيئة غير مدعومة" }
        require(buffer.remaining() >= magicSize + NONCE_BYTES) { "نسخة مشفرة ناقصة" }
        val magic = ByteArray(magicSize)
        buffer.get(magic)
        require(String(magic, StandardCharsets.US_ASCII) == MAGIC) { "توقيع النسخة المشفرة غير صالح" }
        val nonce = ByteArray(NONCE_BYTES)
        buffer.get(nonce)
        val ciphertext = ByteArray(buffer.remaining())
        buffer.get(ciphertext)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, loadKey(), GCMParameterSpec(128, nonce))
        val plaintext = cipher.doFinal(ciphertext)
        Files.write(target, plaintext, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)
    }

    private fun loadOrCreateKey(): SecretKey {
        val keyFile = AppConfig.dataDirectory.resolve(KEY_FILE_NAME)
        Files.createDirectories(AppConfig.dataDirectory)
        if (!Files.exists(keyFile)) {
            val key = ByteArray(32).also(SecureRandom()::nextBytes)
            Files.write(
                keyFile,
                Base64.getEncoder().encodeToString(key).toByteArray(StandardCharsets.US_ASCII),
                StandardOpenOption.CREATE_NEW
            )
        }
        return loadKey()
    }

    private fun loadKey(): SecretKey {
        val keyFile = AppConfig.dataDirectory.resolve(KEY_FILE_NAME)
        require(Files.isRegularFile(keyFile)) { "مفتاح النسخ الاحتياطية غير موجود" }
        val encoded = String(Files.readAllBytes(keyFile), StandardCharsets.US_ASCII).trim()
        val key = Base64.getDecoder().decode(encoded)
        require(key.size == 32) { "مفتاح النسخ الاحتياطية غير صالح" }
        return SecretKeySpec(key, "AES")
    }
}
