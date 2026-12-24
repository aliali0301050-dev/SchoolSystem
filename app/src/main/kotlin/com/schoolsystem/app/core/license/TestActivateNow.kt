package com.schoolsystem.app.core.license

import java.io.File

fun main() {
    val pub = "MCowBQYDK2VwAyEA9URWjEr7IObSFoeEzwIaL/PcePnxYXF4ukTHMDekVe4="
    val fp = "206EA78DE4A6ADAE1D9551F14A16A73B"
    val appDataDir = File(System.getProperty("user.home"), ".schoolsystem")
    appDataDir.mkdirs()
    val store = LicenseStateStore(File(appDataDir, "license.dat"), fp)
    val manager = LicenseManager(pub, store, fp)

    val key = "SCHL-GK8FG-S4JK7-HW2W4-3LP8D-ENBYJ-XAVQQ-CEJW4-ECPUB-JTAWL-NLEHE-4VLNL-GGE4E-CNKYJ-E5VGS-V6GF8-DENBU-G6YVC-NTPGN-2Z2NT-SGJ5C-4NKUF-W3DJ9-CGLXG-E2NKS-GA2A4-LK49C-WY3SH-XUTNC-NF9L5-T39Q9-ZKXR9-8EDC2-7QH5N-S9PPG-YHL9L-D6JFV-BTLVK-6TKCQ-ZCDZJ-BXJYN-N9SWH-V5GVQ-QBAFC-6C65J-KWDNW-AS"

    val result = manager.activate(key)
    println("ACTIVATION RESULT: $result")

    val status = manager.validateStored()
    println("STORED LICENSE STATUS: $status")
}
