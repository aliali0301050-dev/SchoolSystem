package com.schoolsystem.app.core.license

import java.time.LocalDate

fun main() {
    val privKey = "MC4CAQAwBQYDK2VwBCIEIMqsbroPkYYT+ZLBsdCzjEIWJfnbQZjphKWDs55k+38g"
    val pubKey = "MCowBQYDK2VwAyEA9URWjEr7IObSFoeEzwIaL/PcePnxYXF4ukTHMDekVe4="

    val payload = LicensePayload(
        productCode = LicenseConfig.PRODUCT_CODE,
        fingerprint = "ANY",
        maxActivations = 1,
        expiry = "2027-12-31",
        issuedOn = LocalDate.now().toString(),
        licenseId = "TEST1234"
    )

    val fullKey = LicenseToken.issue(payload, privKey)
    println("Generated Key: $fullKey")

    // Test 1: Full Key verification
    val (body1, sig1) = LicenseToken.split(fullKey)
    val isValid1 = Ed25519.verify(body1, sig1, pubKey)
    println("1. Full Key Verification: $isValid1")

    // Test 2: Auto-Prefix Recovery without SCHL prefix
    val rawWithoutPrefix = fullKey.removePrefix("SCHL-")
    val (body2, sig2) = LicenseToken.split(rawWithoutPrefix)
    val isValid2 = Ed25519.verify(body2, sig2, pubKey)
    println("2. Auto-Prefix Recovery (without SCHL-): $isValid2")

    // Test 3: Auto-Prefix Recovery when user missed 'S' (CHL-...)
    val rawMissingS = "CHL-" + rawWithoutPrefix
    val (body3, sig3) = LicenseToken.split(rawMissingS)
    val isValid3 = Ed25519.verify(body3, sig3, pubKey)
    println("3. Auto-Prefix Recovery (missing S): $isValid3")

    val parsed = LicensePayload.fromCanonical(String(body1, Charsets.UTF_8))
    println("Parsed Payload License ID: ${parsed.licenseId}")
}
