package com.tertiaryinfotech.tiapei

import org.junit.Assert.assertEquals
import org.junit.Test

class HelpersTest {
    @Test fun moduleLabelKeepsATitleThatAlreadyNamesTheModule() {
        assertEquals("Module 2: Network Security", moduleLabel(2, "Module 2: Network Security"))
        assertEquals("Module 2: Network Security", moduleLabel(2, "Network Security"))
        assertEquals("Module 3", moduleLabel(3, null))
        assertEquals("Module 3", moduleLabel(3, ""))
    }

    @Test fun datesAreShownInSingaporeTime() {
        assertEquals("Tue, 8 Dec 2026", Day.long("2026-12-08"))
        assertEquals("8 Dec 2026", Day.short("2026-12-08T19:00:00"))
        assertEquals("TUE", Day.weekday("2026-12-08"))
        assertEquals("", Day.long(""))
        assertEquals("not a date", Day.long("not a date"))
    }

    @Test fun timesUseTheTwelveHourClock() {
        assertEquals("7:00 pm", Day.time("19:00:00"))
        assertEquals("12:30 am", Day.time("00:30"))
        assertEquals("12:00 pm", Day.time("12:00:00"))
        assertEquals("soon", Day.time("soon"))
    }

    @Test fun policyLinksAreTheCompanyPages() {
        assertEquals("https://www.tertiaryinfotech.com/privacy", Site.privacyUrl)
        assertEquals("https://www.tertiaryinfotech.com/terms", Site.termsUrl)
    }
}
