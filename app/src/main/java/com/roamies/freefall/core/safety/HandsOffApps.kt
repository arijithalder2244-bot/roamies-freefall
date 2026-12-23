package com.roamies.freefall.core.safety

/**
 * HANDS_OFF blocklist of high-sensitivity Android packages where automated
 * observation, typing, or clicking is strictly prohibited.
 */
object HandsOffApps {

    private val BLOCKED_EXACT: Set<String> = setOf(
        // Password managers
        "com.x8bit.bitwarden",
        "com.onepassword.android",
        "com.agilebits.onepassword",
        "com.lastpass.lpandroid",
        "com.dashlane",
        "keepass2android.keepass2android",
        // Authenticators / 2FA
        "com.google.android.apps.authenticator2",
        "com.authy.authy",
        "com.azure.authenticator",
        "com.duosecurity.duomobile",
        // Payments & UPI apps
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.paypal.android.p2pmobile",
        "com.venmo",
        // System credential / security installers
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.biometric",
        "com.google.android.gms.auth"
    )

    private val BLOCKED_SUBSTRINGS: List<String> = listOf(
        ".bank",
        "banking",
        "keychain",
        "password",
        "authenticator",
        "wallet",
        "metamask",
        "trustwallet",
        "coinbase",
        "binance",
        "cred.club"
    )

    fun isBlocked(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        val normalized = packageName.lowercase().trim()
        if (normalized in BLOCKED_EXACT) return true
        return BLOCKED_SUBSTRINGS.any { normalized.contains(it) }
    }
}
