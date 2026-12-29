package com.example

import com.example.data.remote.FinancialRssRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RssSafetyTest {

    @Test
    fun validateSafeHttpUrl_acceptsHttpAndHttpsOnly() {
        assertEquals(
            "https://www.brusselstimes.com/feed",
            FinancialRssRepository.validateSafeHttpUrl("https://www.brusselstimes.com/feed")
        )
        assertEquals(
            "http://example.com/article",
            FinancialRssRepository.validateSafeHttpUrl("  http://example.com/article  ")
        )
        assertNull(FinancialRssRepository.validateSafeHttpUrl("javascript:alert(1)"))
        assertNull(FinancialRssRepository.validateSafeHttpUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(FinancialRssRepository.validateSafeHttpUrl("file:///etc/passwd"))
        assertNull(FinancialRssRepository.validateSafeHttpUrl("intent://foo#Intent;end"))
        assertNull(FinancialRssRepository.validateSafeHttpUrl(""))
    }

    @Test
    fun stripHtmlAndEntities_sanitizesMarkup() {
        val raw = "<p>Markets &amp; Bonds: <b>+2.5%</b> &quot;rally&quot; &#39;today&#39;&nbsp;&lt;live&gt;</p>"
        val clean = FinancialRssRepository.stripHtmlAndEntities(raw)
        assertEquals("Markets & Bonds: +2.5% \"rally\" 'today' <live>", clean)
    }

    @Test
    fun curatedSources_includesRequestedFinancialPapers() {
        val ids = FinancialRssRepository.curatedSources.map { it.id }.toSet()
        assertTrue(ids.contains("bloomberg"))
        assertTrue(ids.contains("wsj"))
        assertTrue(ids.contains("nytimes"))
        assertTrue(ids.contains("brusselstimes"))
        assertTrue(ids.contains("ft"))
    }
}
