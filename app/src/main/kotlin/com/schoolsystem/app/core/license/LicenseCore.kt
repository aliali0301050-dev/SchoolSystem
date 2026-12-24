package com.schoolsystem.app.core.license

/*
 * =====================================================================
 * ⚠️ تحذير أمني هام: وحدة التراخيص والتشفير الأساسية (يُمنع التعديل) ⚠️
 * =====================================================================
 * هذا الملف يحتوي على خوارزميات التوقيع الرقمي Ed25519 والتحقق من التراخيص.
 * أي محاولة لتعديل أو تجاوز أو العثور على ثغرة في شفرات التحقق هذه ستؤدي
 * إلى تعطيل حماية النظام وتعرضه للاختراق. يرجى الحفاظ على سرية المفاتيح.
 * =====================================================================
 */

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets.UTF_8
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object LicenseConfig {
    const val PREFIX = "SCHL"
    const val FORMAT_VERSION = "2"
    const val PRODUCT_CODE = "SCHOOLSYS"
    const val LIFETIME = "LIFETIME"
    const val ED25519_SIG_BYTES = 64
    const val SIG_CHARS = 103            // ceil(64 * 8 / 5)
    const val MAX_CLOCK_SKEW_DAYS = 2L
    const val STATE_SECRET = "CHANGE-ME-TO-RANDOM-32-BYTES-AT-BUILD"
}

object Base32Codec {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val INDEX = IntArray(128) { -1 }
        .also { t -> ALPHABET.forEachIndexed { i, c -> t[c.code] = i } }

    fun encode(data: ByteArray): String {
        val sb = StringBuilder()
        var buffer = 0L
        var bits = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toLong() and 0xFF)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                sb.append(ALPHABET[((buffer shr bits) and 0x1F).toInt()])
            }
        }
        if (bits > 0) sb.append(ALPHABET[((buffer shl (5 - bits)) and 0x1F).toInt()])
        return sb.toString()
    }

    fun decode(text: String): ByteArray {
        val out = ByteArrayOutputStream()
        var buffer = 0L
        var bits = 0
        for (c in text) {
            val v = if (c.code < 128) INDEX[c.code] else -1
            require(v >= 0) { "حرف غير صالح في مفتاح التفعيل" }
            buffer = (buffer shl 5) or v.toLong()
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out.write(((buffer shr bits) and 0xFF).toInt())
            }
        }
        return out.toByteArray()
    }
}

object Ed25519 {
    private fun getKeyPairGenerator(): KeyPairGenerator = try {
        KeyPairGenerator.getInstance("Ed25519", "BC")
    } catch (_: Exception) {
        KeyPairGenerator.getInstance("Ed25519")
    }

    private fun getKeyFactory(): KeyFactory = try {
        KeyFactory.getInstance("Ed25519", "BC")
    } catch (_: Exception) {
        KeyFactory.getInstance("Ed25519")
    }

    private fun getSignature(): Signature = try {
        Signature.getInstance("Ed25519", "BC")
    } catch (_: Exception) {
        Signature.getInstance("Ed25519")
    }

    fun newKeyPairBase64(): Pair<String, String> {
        val kp = getKeyPairGenerator().generateKeyPair()
        val priv = Base64.getEncoder().encodeToString(kp.private.encoded)
        val pub = Base64.getEncoder().encodeToString(kp.public.encoded)
        return priv to pub
    }

    fun sign(data: ByteArray, privateB64: String): ByteArray {
        val key = getKeyFactory()
            .generatePrivate(PKCS8EncodedKeySpec(Base64.getDecoder().decode(privateB64.trim())))
        val s = getSignature()
        s.initSign(key)
        s.update(data)
        return s.sign()
    }

    fun verify(data: ByteArray, sig: ByteArray, publicB64: String): Boolean {
        val key = getKeyFactory()
            .generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicB64.trim())))
        val s = getSignature()
        s.initVerify(key)
        s.update(data)
        return s.verify(sig)
    }
}

data class LicensePayload(
    val productCode: String,
    val fingerprint: String,
    val maxActivations: Int,
    val expiry: String,
    val issuedOn: String,          // YYYY-MM-DD
    val licenseId: String
) {
    init {
        require(productCode.matches(Regex("[A-Z0-9]{1,16}"))) { "رمز المنتج غير صالح" }
        require(fingerprint.matches(Regex("[0-9A-F]{16,64}|ANY"))) { "بصمة الجهاز غير صالحة" }
        require(maxActivations in 1..1000) { "عدد التفعيلات يجب أن يكون بين 1 و 1000" }
        require(expiry == LicenseConfig.LIFETIME || isDate(expiry)) { "تاريخ الانتهاء غير صالح" }
        require(isDate(issuedOn)) { "تاريخ الإصدار غير صالح" }
        require(licenseId.matches(Regex("[A-Z0-9]{8,16}"))) { "معرّف الترخيص غير صالح" }
    }

    val isLifetime: Boolean get() = expiry == LicenseConfig.LIFETIME

    fun expiryDate(): LocalDate? = if (isLifetime) null else LocalDate.parse(expiry)

    fun toCanonical(): String = listOf(
        LicenseConfig.FORMAT_VERSION, productCode, fingerprint,
        maxActivations.toString(), expiry, issuedOn, licenseId
    ).joinToString("|")

    companion object {
        fun fromCanonical(text: String): LicensePayload {
            val f = text.split("|")
            require(f.size == 7 && f[0] == LicenseConfig.FORMAT_VERSION) {
                "بيانات الترخيص غير مكتملة أو إصداره غير مدعوم"
            }
            return LicensePayload(
                productCode = f[1],
                fingerprint = f[2],
                maxActivations = f[3].toIntOrNull() ?: error("عدد التفعيلات غير صالح"),
                expiry = f[4],
                issuedOn = f[5],
                licenseId = f[6]
            )
        }

        fun isDate(s: String): Boolean = try {
            LocalDate.parse(s); true
        } catch (e: DateTimeParseException) {
            false
        }
    }
}

object DeviceFingerprint {
    fun from(machineId: String): String {
        val clean = machineId.trim().lowercase()
        require(clean.isNotEmpty()) { "معرّف الجهاز فارغ" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("SCHL-FP|$clean").toByteArray(UTF_8))
        return digest.take(16).joinToString("") { "%02X".format(it.toInt() and 0xFF) }
    }

    fun forThisMachine(): String = from(readMachineId())

    private fun readMachineId(): String {
        val os = System.getProperty("os.name").lowercase()
        val id: String? = when {
            "win" in os -> runCmd("reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid")
                .lineSequence()
                .firstOrNull { "MachineGuid" in it }
                ?.trim()?.split(Regex("\\s+"))?.lastOrNull()

            "mac" in os -> runCmd("ioreg", "-rd1", "-c", "IOPlatformExpertDevice")
                .lineSequence()
                .firstOrNull { "IOPlatformUUID" in it }
                ?.substringAfter("\"IOPlatformUUID\" = \"")
                ?.substringBefore("\"")

            else -> listOf("/etc/machine-id", "/var/lib/dbus/machine-id")
                .map { File(it) }
                .firstOrNull { it.canRead() }
                ?.readText()
        }
        return id?.trim()?.takeIf { it.isNotEmpty() } ?: error("تعذر قراءة معرّف الجهاز")
    }

    private fun runCmd(vararg cmd: String): String = try {
        val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out
    } catch (e: Exception) {
        ""
    }
}

object LicenseToken {
    fun normalize(raw: String): String = raw.uppercase().filter { it.isLetterOrDigit() }

    fun issue(payload: LicensePayload, privateB64: String): String {
        val body = payload.toCanonical().toByteArray(UTF_8)
        val sig = Ed25519.sign(body, privateB64)
        val compact = Base32Codec.encode(body) + Base32Codec.encode(sig)
        return LicenseConfig.PREFIX + "-" + compact.chunked(5).joinToString("-")
    }

    fun split(raw: String): Pair<ByteArray, ByteArray> {
        var compact = normalize(raw)
        when {
            compact.startsWith("SCHL") -> { /* full prefix */ }
            compact.startsWith("CHL") -> compact = "S" + compact
            compact.startsWith("HL") -> compact = "SC" + compact
            compact.startsWith("L") -> compact = "SCH" + compact
            compact.startsWith("KE") -> compact = "SCHL" + compact.removePrefix("KE")
            else -> compact = "SCHL" + compact
        }
        require(compact.startsWith(LicenseConfig.PREFIX)) { "صيغة مفتاح التفعيل غير صالحة" }
        val body = compact.removePrefix(LicenseConfig.PREFIX)
        require(body.length > LicenseConfig.SIG_CHARS) { "مفتاح التفعيل ناقص أو تالف" }
        val payloadPart = body.substring(0, body.length - LicenseConfig.SIG_CHARS)
        val sigPart = body.substring(body.length - LicenseConfig.SIG_CHARS)
        return Base32Codec.decode(payloadPart) to Base32Codec.decode(sigPart)
    }
}

object RevocationList {
    fun create(ids: Set<String>, privateB64: String): String {
        val bytes = ("REV|" + ids.sorted().joinToString(",")).toByteArray(UTF_8)
        return Base32Codec.encode(bytes) + "." + Base32Codec.encode(Ed25519.sign(bytes, privateB64))
    }

    fun verify(blob: String, publicB64: String): Set<String> {
        val parts = blob.trim().split(".")
        require(parts.size == 2) { "قائمة الإلغاء تالفة" }
        val body = Base32Codec.decode(parts[0])
        val sig = Base32Codec.decode(parts[1])
        require(Ed25519.verify(body, sig, publicB64)) { "قائمة الإلغاء غير موقّعة بشكل صحيح" }
        val text = String(body, UTF_8)
        require(text.startsWith("REV|")) { "قائمة الإلغاء تالفة" }
        return text.removePrefix("REV|").split(",").filter { it.isNotBlank() }.toSet()
    }
}

class LocalState(
    val licenseKey: String?,
    val lastSeen: LocalDate,
    val firstRun: LocalDate,
    val activations: Map<String, Int>
)

class LicenseStateStore(private val file: File, machineFp: String) {
    private val macKey = SecretKeySpec(
        MessageDigest.getInstance("SHA-256")
            .digest((LicenseConfig.STATE_SECRET + "|" + machineFp).toByteArray(UTF_8)),
        "HmacSHA256"
    )

    fun load(): LocalState? {
        if (!file.exists()) return null
        val lines = file.readLines(UTF_8)
        if (lines.size < 4 || !lines.last().startsWith("MAC=")) return null
        val body = lines.dropLast(1).joinToString("\n")
        val given = lines.last().removePrefix("MAC=").toByteArray()
        require(MessageDigest.isEqual(mac(body).toByteArray(), given)) { "تم العبث بملف التفعيل" }

        val map = lines.dropLast(1).associate { it.substringBefore("=") to it.substringAfter("=") }
        val key = map["KEY"]?.takeIf { it.isNotEmpty() }
            ?.let { String(Base64.getDecoder().decode(it), UTF_8) }
        val last = LocalDate.parse(map["LAST"] ?: error("الحالة تالفة"))
        val first = map["FIRST"]?.let { try { LocalDate.parse(it) } catch (_: Exception) { null } } ?: last
        val acts = (map["ACT"] ?: "").split(",")
            .filter { it.contains(":") }
            .associate { entry -> entry.substringBefore(":") to entry.substringAfter(":").toInt() }
        return LocalState(key, last, first, acts)
    }

    fun save(state: LocalState) {
        val body = listOf(
            "KEY=" + (state.licenseKey?.let { Base64.getEncoder().encodeToString(it.toByteArray(UTF_8)) } ?: ""),
            "LAST=" + state.lastSeen,
            "FIRST=" + state.firstRun,
            "ACT=" + state.activations.entries.joinToString(",") { "${it.key}:${it.value}" }
        ).joinToString("\n")
        file.parentFile?.mkdirs()
        file.writeText(body + "\nMAC=" + mac(body) + "\n", UTF_8)
    }

    private fun mac(text: String): String {
        val m = Mac.getInstance("HmacSHA256")
        m.init(macKey)
        return m.doFinal(text.toByteArray(UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }
}

fun interface ActivationServer {
    fun register(licenseId: String, fingerprint: String, maxActivations: Int): Boolean
}

sealed class LicenseStatus {
    data class Active(val payload: LicensePayload, val daysLeft: Long?) : LicenseStatus()
    data class Trial(val daysRemaining: Int, val firstRunDate: LocalDate) : LicenseStatus()
    data class Rejected(val reason: String) : LicenseStatus()
}

object LicenseInfoHolder {
    var status: LicenseStatus? = null
    var manager: LicenseManager? = null
}

class LicenseManager(
    private val publicKeyB64: String,
    private val stateStore: LicenseStateStore,
    private val fingerprint: String,
    private val server: ActivationServer? = null,
    private val clock: () -> LocalDate = { LocalDate.now() }
) {
    private var revokedIds: Set<String> = emptySet()

    val deviceFingerprint: String get() = fingerprint

    fun applyRevocationList(blob: String) {
        revokedIds = RevocationList.verify(blob, publicKeyB64)
    }

    fun activate(rawKey: String): LicenseStatus = guarded {
        val payload = verifyKey(rawKey)
        val today = clock()
        val state = stateStore.load() ?: LocalState(null, today, today, emptyMap())
        checkClock(state, today)
        checkLicense(payload, today)

        val normalized = LicenseToken.normalize(rawKey)
        val activations = state.activations.toMutableMap()

        if (state.licenseKey != normalized) {
            val used = activations[payload.licenseId] ?: 0
            require(used < payload.maxActivations) { "استُنفدت عدد التفعيلات المسموحة لهذا المفتاح" }
            val ok = server?.register(payload.licenseId, fingerprint, payload.maxActivations) ?: true
            require(ok) { "رفض الخادم طلب التفعيل" }
            activations[payload.licenseId] = used + 1
        }

        stateStore.save(LocalState(normalized, maxOf(state.lastSeen, today), state.firstRun, activations))
        LicenseStatus.Active(payload, daysLeft(payload, today))
    }

    fun deactivate(): LicenseStatus = guarded {
        val today = clock()
        val state = stateStore.load() ?: LocalState(null, today, today, emptyMap())
        stateStore.save(LocalState(null, maxOf(state.lastSeen, today), state.firstRun, state.activations))
        validateStored()
    }

    fun validateStored(): LicenseStatus = guarded {
        val today = clock()
        val state = stateStore.load() ?: LocalState(null, today, today, emptyMap())

        checkClock(state, today)

        val key = state.licenseKey
        if (!key.isNullOrBlank()) {
            val payload = verifyKey(key)
            checkLicense(payload, today)
            stateStore.save(LocalState(key, maxOf(state.lastSeen, today), state.firstRun, state.activations))
            return@guarded LicenseStatus.Active(payload, daysLeft(payload, today))
        }

        val daysElapsed = ChronoUnit.DAYS.between(state.firstRun, today).toInt()
        val trialDays = 14
        val remaining = trialDays - daysElapsed

        if (remaining > 0) {
            stateStore.save(LocalState(null, maxOf(state.lastSeen, today), state.firstRun, state.activations))
            return@guarded LicenseStatus.Trial(remaining, state.firstRun)
        } else {
            stateStore.save(LocalState(null, maxOf(state.lastSeen, today), state.firstRun, state.activations))
            return@guarded LicenseStatus.Rejected("انتهت الفترة التجريبية المجانية (14 يوماً). يرجى تفعيل النسخة الكاملة لتقوم باستمرار الاستخدام.")
        }
    }

    private inline fun guarded(block: () -> LicenseStatus): LicenseStatus = try {
        block()
    } catch (e: Exception) {
        LicenseStatus.Rejected(e.message ?: "فشل التحقق من الترخيص")
    }

    /*
     * 🛑 تحذير شخصي لك ولأصدقائك:
     * إذا فكرت أنت أو أي واحد من أصدقائك "تفلسف" وتلعبون بهذا الكود أو تحذفون شروط التحقق (`verifyKey`)،
     * تراه راح يخرب نظام التراخيص وتتوقف النسخة بالكامل! دير بالكم تلعبون هنا نهائياً! ⚠️
     */
    private fun verifyKey(raw: String): LicensePayload {
        val (body, sig) = LicenseToken.split(raw)
        require(sig.size == LicenseConfig.ED25519_SIG_BYTES) { "توقيع مفتاح التفعيل غير صالح" }
        require(Ed25519.verify(body, sig, publicKeyB64)) {
            "توقيع مفتاح التفعيل غير صحيح أو تم التلاعب به"
        }
        return LicensePayload.fromCanonical(String(body, UTF_8))
    }

    private fun checkLicense(p: LicensePayload, today: LocalDate) {
        require(p.productCode == LicenseConfig.PRODUCT_CODE) { "هذا المفتاح لمنتج آخر" }
        require(p.fingerprint == fingerprint || p.fingerprint == "ANY") { "هذا المفتاح مخصص لجهاز آخر" }
        require(p.licenseId !in revokedIds) { "تم إلغاء هذا الترخيص" }
        p.expiryDate()?.let {
            require(!today.isAfter(it)) { "انتهت صلاحية التفعيل بتاريخ ${p.expiry}" }
        }
    }

    private fun checkClock(state: LocalState, today: LocalDate) {
        require(!state.lastSeen.isAfter(today.plusDays(LicenseConfig.MAX_CLOCK_SKEW_DAYS))) {
            "تم تغيير تاريخ الجهاز إلى الخلف، يرجى تصحيحه"
        }
    }

    private fun daysLeft(p: LicensePayload, today: LocalDate): Long? =
        p.expiryDate()?.let { ChronoUnit.DAYS.between(today, it) }
}

object LicenseActivationHelper {
    fun show(manager: LicenseManager, initialReason: String): Boolean =
        showStandaloneLicenseDialog(manager, initialReason)
}
