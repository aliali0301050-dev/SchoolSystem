package com.schoolsystem.app.core.license

import java.io.File
import java.time.LocalDate

fun main() {
    val priv = "MC4CAQAwBQYDK2VwBCIEIMqsbroPkYYT+ZLBsdCzjEIWJfnbQZjphKWDs55k+38g"
    val pub = "MCowBQYDK2VwAyEA9URWjEr7IObSFoeEzwIaL/PcePnxYXF4ukTHMDekVe4="

    // Test fingerprint from user's screenshot
    val targetFp = "206EA78DE4A6ADAE1D9551F14A16A73B"

    val payload = LicensePayload(
        productCode = LicenseConfig.PRODUCT_CODE,
        fingerprint = targetFp,
        maxActivations = 1,
        expiry = "2027-12-31",
        issuedOn = "2026-12-24",
        licenseId = "ABC12345"
    )

    val key = LicenseToken.issue(payload, priv)
    println("GENERATED KEY FOR FINGERPRINT:\n$key\n")

    // Now test verification with desktop app LicenseManager
    val fp = targetFp
    val appDataDir = File(System.getProperty("user.home"), ".schoolsystem_test")
    appDataDir.mkdirs()
    val store = LicenseStateStore(File(appDataDir, "license.dat"), fp)
    val manager = LicenseManager(pub, store, fp)

    val result = manager.activate(key)
    println("ACTIVATION RESULT: $result")
}
