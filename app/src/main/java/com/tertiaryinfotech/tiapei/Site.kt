package com.tertiaryinfotech.tiapei

/** The academy site this app talks to (the PEI's LMS, /api/mobile/v1). */
object Site {
    const val appName = "TIA LMS"
    const val academy = "Tertiary Infotech Academy"
    const val legalName = "Tertiary Infotech Academy Pte Ltd"
    const val email = "enquiry@tertiaryinfotech.com"
    /** Class times from the site are Singapore time. */
    const val timeZone = "Asia/Singapore"

    /** Debug builds may point at a local server (adb extra base_url); release builds never change this. */
    @Volatile var baseUrl = "https://www.tertiaryinfotech.edu.sg"

    val apiUrl get() = "$baseUrl/api/mobile/v1/"
    val portalUrl get() = "$baseUrl/learnerlogin"
    /** The company's privacy and terms pages, the same for every app of the group. */
    const val privacyUrl = "https://www.tertiaryinfotech.com/privacy"
    const val termsUrl = "https://www.tertiaryinfotech.com/terms"
}
