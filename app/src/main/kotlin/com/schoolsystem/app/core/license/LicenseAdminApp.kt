package com.schoolsystem.app.core.license

import java.awt.*
import java.awt.datatransfer.StringSelection
import java.io.File
import java.security.SecureRandom
import java.time.LocalDate
import javax.swing.*

private const val ID_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

private val KEYS_DIR = File("keys")
private val PRIVATE_KEY_FILE = File(KEYS_DIR, "private.key")
private val PUBLIC_KEY_FILE = File(KEYS_DIR, "public.key")

private val COLOR_PRIMARY = Color(31, 78, 121)
private val COLOR_SUCCESS = Color(39, 137, 68)
private val COLOR_INFO = Color(40, 116, 166)
private val COLOR_DANGER = Color(192, 57, 43)
private val COLOR_BG = Color(245, 247, 250)
private val COLOR_TEXT_MUTED = Color(100, 100, 100)

fun main() {
    SwingUtilities.invokeLater {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName())
        } catch (_: Exception) { }

        val frame = JFrame("SchoolSystem — إدارة التراخيص").apply {
            defaultCloseOperation = JFrame.EXIT_ON_CLOSE
            setSize(900, 680)
            minimumSize = Dimension(760, 560)
            setLocationRelativeTo(null)
            componentOrientation = ComponentOrientation.RIGHT_TO_LEFT
            layout = BorderLayout()
        }

        val header = JLabel("  إدارة تراخيص SchoolSystem").apply {
            font = Font("Tahoma", Font.BOLD, 18)
            foreground = Color.WHITE
            background = COLOR_PRIMARY
            isOpaque = true
            border = BorderFactory.createEmptyBorder(14, 10, 14, 10)
        }

        val tabs = JTabbedPane().apply {
            font = Font("Tahoma", Font.BOLD, 13)
            componentOrientation = ComponentOrientation.RIGHT_TO_LEFT
            border = BorderFactory.createEmptyBorder(10, 10, 10, 10)
            addTab("إصدار مفتاح تفعيل", issuePanel())
            addTab("فحص مفتاح", inspectPanel())
            addTab("المفاتيح والبصمة", keysPanel())
        }

        frame.add(header, BorderLayout.NORTH)
        frame.add(tabs, BorderLayout.CENTER)
        frame.isVisible = true
    }
}


private fun pageWrapper(content: JComponent): JPanel = JPanel(BorderLayout()).apply {
    background = COLOR_BG
    border = BorderFactory.createEmptyBorder(20, 24, 20, 24)
    add(content, BorderLayout.CENTER)
}

private fun formPanel(rows: List<Pair<String, JComponent>>): JPanel {
    val panel = JPanel(GridBagLayout()).apply {
        isOpaque = false
        componentOrientation = ComponentOrientation.RIGHT_TO_LEFT
    }
    rows.forEachIndexed { index, (label, field) ->
        val lbl = GridBagConstraints().apply {
            gridx = 0; gridy = index
            anchor = GridBagConstraints.EAST
            insets = Insets(8, 4, 8, 12)
        }
        panel.add(JLabel(label).apply { font = Font("Tahoma", Font.PLAIN, 13) }, lbl)

        val fld = GridBagConstraints().apply {
            gridx = 1; gridy = index
            fill = GridBagConstraints.HORIZONTAL
            weightx = 1.0
            insets = Insets(8, 4, 8, 4)
        }
        panel.add(field, fld)
    }
    return panel
}

private fun textField(initial: String = "", mono: Boolean = false): JTextField =
    JTextField(initial, 25).apply {
        font = Font(if (mono) "Monospaced" else "Tahoma", Font.PLAIN, 13)
        componentOrientation = ComponentOrientation.LEFT_TO_RIGHT
        border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color(190, 195, 205)),
            BorderFactory.createEmptyBorder(4, 6, 4, 6)
        )
    }

private fun readOnlyArea(rows: Int, mono: Boolean = true, rtl: Boolean = false): JTextArea = JTextArea(rows, 40).apply {
    isEditable = false
    font = Font(if (mono) "Monospaced" else "Tahoma", Font.PLAIN, 13)
    componentOrientation = if (rtl) ComponentOrientation.RIGHT_TO_LEFT else ComponentOrientation.LEFT_TO_RIGHT
    lineWrap = true
    wrapStyleWord = true
    border = BorderFactory.createEmptyBorder(8, 8, 8, 8)
}

private fun styledButton(text: String, color: Color): JButton = JButton(text).apply {
    background = color
    foreground = Color.WHITE
    font = Font("Tahoma", Font.BOLD, 13)
    isOpaque = true
    isBorderPainted = false
    isFocusPainted = false
    cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
    border = BorderFactory.createEmptyBorder(10, 18, 10, 18)
}

private fun secondaryButton(text: String): JButton = JButton(text).apply {
    font = Font("Tahoma", Font.PLAIN, 13)
    isFocusPainted = false
    cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
    border = BorderFactory.createEmptyBorder(9, 16, 9, 16)
}

private fun statusLabel(): JLabel = JLabel(" ").apply {
    font = Font("Tahoma", Font.BOLD, 13)
    foreground = COLOR_TEXT_MUTED
}

private fun buttonRow(vararg buttons: JComponent): JPanel =
    JPanel(FlowLayout(FlowLayout.RIGHT, 10, 0)).apply {
        isOpaque = false
        componentOrientation = ComponentOrientation.RIGHT_TO_LEFT
        buttons.forEach { add(it) }
    }

private fun showError(parent: Component, e: Exception) {
    JOptionPane.showMessageDialog(parent, e.message ?: "خطأ غير معروف", "خطأ", JOptionPane.ERROR_MESSAGE)
}


private fun issuePanel(): JPanel {
    val initialFp = try { DeviceFingerprint.forThisMachine() } catch (_: Exception) { "" }
    val fpField = textField(initialFp, mono = true)
    val maxField = textField("1")
    val expiryField = textField("2027-12-31")
    val resultArea = readOnlyArea(6, mono = true, rtl = false)
    val status = statusLabel()

    var lastKey: String? = null

    val form = formPanel(listOf(
        "بصمة جهاز العميل:" to fpField,
        "عدد الأجهزة المسموحة:" to maxField,
        "تاريخ الانتهاء (YYYY-MM-DD أو LIFETIME):" to expiryField
    ))

    val generateBtn = styledButton("توليد المفتاح", COLOR_INFO)
    val copyBtn = secondaryButton("نسخ المفتاح")

    generateBtn.addActionListener {
        try {
            require(PRIVATE_KEY_FILE.exists() && PUBLIC_KEY_FILE.exists()) {
                "ملفات المفاتيح غير موجودة. أنشئها من تبويب 'المفاتيح والبصمة' أولاً"
            }

            val rawFp = fpField.text.trim().uppercase()
            val fp = if (rawFp.isEmpty()) "ANY" else rawFp

            val max = maxField.text.trim().toIntOrNull()
                ?: error("عدد الأجهزة يجب أن يكون رقماً صحيحاً")

            val payload = LicensePayload(
                productCode = LicenseConfig.PRODUCT_CODE,
                fingerprint = fp,
                maxActivations = max,
                expiry = expiryField.text.trim().uppercase(),
                issuedOn = LocalDate.now().toString(),
                licenseId = randomId(8)
            )

            val confirm = JOptionPane.showConfirmDialog(
                generateBtn,
                "سيتم إصدار ترخيص بالبيانات التالية:\n\n" +
                        "البصمة: ${payload.fingerprint}\n" +
                        "عدد الأجهزة: ${payload.maxActivations}\n" +
                        "الانتهاء: ${payload.expiry}\n\n" +
                        "هل البصمة صحيحة لجهاز العميل؟",
                "تأكيد الإصدار",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            )
            if (confirm != JOptionPane.YES_OPTION) return@addActionListener

            val key = LicenseToken.issue(payload, PRIVATE_KEY_FILE.readText().trim())

            val (body, sig) = LicenseToken.split(key)
            require(Ed25519.verify(body, sig, PUBLIC_KEY_FILE.readText().trim())) {
                "فشل التحقق الذاتي من المفتاح"
            }

            lastKey = key
            resultArea.text = key
            status.foreground = COLOR_SUCCESS
            status.text = "تم التوليد بنجاح — معرّف الترخيص: ${payload.licenseId}"
        } catch (e: Exception) {
            showError(generateBtn, e)
        }
    }

    copyBtn.addActionListener {
        val key = lastKey
        if (key.isNullOrBlank()) {
            status.foreground = COLOR_DANGER
            status.text = "لا يوجد مفتاح لنسخه، ولّد مفتاحاً أولاً"
        } else {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(key), null)
            status.foreground = COLOR_SUCCESS
            status.text = "تم نسخ المفتاح إلى الحافظة"
        }
    }

    val center = JPanel(BorderLayout(0, 8)).apply {
        isOpaque = false
        add(form, BorderLayout.NORTH)
        add(buttonRow(generateBtn, copyBtn), BorderLayout.CENTER)
        add(JPanel(BorderLayout(0, 6)).apply {
            isOpaque = false
            add(status, BorderLayout.NORTH)
            add(JScrollPane(resultArea), BorderLayout.CENTER)
        }, BorderLayout.SOUTH)
    }

    return pageWrapper(center)
}


private fun inspectPanel(): JPanel {
    val keyField = textField(mono = true)
    val infoArea = readOnlyArea(10, mono = false, rtl = true)
    val inspectBtn = styledButton("فحص المفتاح", COLOR_INFO)

    val form = formPanel(listOf("مفتاح التفعيل الكامل:" to keyField))

    inspectBtn.addActionListener {
        try {
            require(PUBLIC_KEY_FILE.exists()) { "ملف public.key غير موجود" }
            val raw = keyField.text.trim()
            require(raw.isNotEmpty()) { "أدخل مفتاح التفعيل أولاً" }

            val (body, sig) = LicenseToken.split(raw)
            val valid = Ed25519.verify(body, sig, PUBLIC_KEY_FILE.readText().trim())

            infoArea.text = if (valid) {
                val p = LicensePayload.fromCanonical(String(body, Charsets.UTF_8))
                "التوقيع: صحيح وموثوق\n\n" +
                        "المنتج: ${p.productCode}\n" +
                        "البصمة: ${p.fingerprint}\n" +
                        "الحد الأقصى للتفعيل: ${p.maxActivations}\n" +
                        "تاريخ الانتهاء: ${p.expiry}\n" +
                        "تاريخ الإصدار: ${p.issuedOn}\n" +
                        "معرّف الترخيص: ${p.licenseId}"
            } else {
                "التوقيع غير صحيح، أو تم التلاعب بالمفتاح"
            }
        } catch (e: Exception) {
            infoArea.text = "خطأ: ${e.message}"
        }
    }

    val center = JPanel(BorderLayout(0, 8)).apply {
        isOpaque = false
        add(form, BorderLayout.NORTH)
        add(buttonRow(inspectBtn), BorderLayout.CENTER)
        add(JScrollPane(infoArea), BorderLayout.SOUTH)
    }

    return pageWrapper(center)
}


private fun keysPanel(): JPanel {
    val myFp = try {
        DeviceFingerprint.forThisMachine()
    } catch (e: Exception) {
        "تعذّر قراءة البصمة: ${e.message}"
    }

    val fpField = textField(myFp, mono = true).apply { isEditable = false }
    val copyFpBtn = secondaryButton("نسخ البصمة")
    val genKeysBtn = styledButton("إنشاء زوج مفاتيح جديد", COLOR_SUCCESS)
    val statusArea = readOnlyArea(6, mono = false, rtl = true)

    val form = formPanel(listOf(
        "بصمة هذا الجهاز (Admin):" to fpField,
        "مسار مجلد المفاتيح:" to textField(KEYS_DIR.absolutePath).apply { isEditable = false }
    ))

    copyFpBtn.addActionListener {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(fpField.text), null)
        JOptionPane.showMessageDialog(copyFpBtn, "تم نسخ البصمة إلى الحافظة بنجاح!", "نسخ", JOptionPane.INFORMATION_MESSAGE)
    }

    genKeysBtn.addActionListener {
        try {
            KEYS_DIR.mkdirs()

            if (PRIVATE_KEY_FILE.exists() || PUBLIC_KEY_FILE.exists()) {
                val choice = JOptionPane.showConfirmDialog(
                    genKeysBtn,
                    "المفاتيح موجودة مسبقاً! هل تريد استبدالها وإنشاء مفاتيح جديدة؟\n\n" +
                            "تنبيه مهم: استبدال المفاتيح سيؤدي إلى إبطال جميع التراخيص الصادرة سابقاً بهذه المفاتيح.",
                    "تأكيد استبدال المفاتيح",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
                )
                if (choice != JOptionPane.YES_OPTION) return@addActionListener
            }

            val (priv, pub) = Ed25519.newKeyPairBase64()
            PRIVATE_KEY_FILE.writeText(priv)
            PUBLIC_KEY_FILE.writeText(pub)

            statusArea.text = "تم إنشاء المفاتيح بنجاح في:\n${KEYS_DIR.absolutePath}\n\n" +
                    "• ضع ملف public.key داخل تطبيق SchoolSystem فقط.\n" +
                    "• احتفظ بملف private.key خارج أي مشروع، وخذ نسخة احتياطية مشفرة."
        } catch (e: Exception) {
            showError(genKeysBtn, e)
        }
    }

    val center = JPanel(BorderLayout(0, 8)).apply {
        isOpaque = false
        add(form, BorderLayout.NORTH)
        add(buttonRow(copyFpBtn, genKeysBtn), BorderLayout.CENTER)
        add(JScrollPane(statusArea), BorderLayout.SOUTH)
    }

    return pageWrapper(center)
}


private fun randomId(length: Int): String {
    val rnd = SecureRandom()
    return buildString(length) {
        repeat(length) { append(ID_ALPHABET[rnd.nextInt(ID_ALPHABET.length)]) }
    }
}
