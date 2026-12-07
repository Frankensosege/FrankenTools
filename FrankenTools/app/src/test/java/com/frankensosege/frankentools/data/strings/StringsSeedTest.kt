package com.frankensosege.frankentools.data.strings

import org.junit.Assert.assertTrue
import org.junit.Test

class StringsSeedTest {
    @Test
    fun allLanguagesContainAllKeys() {
        SupportedLanguage.entries.forEach { language ->
            val missing = StringKey.entries - StringsSeed.textsOf(language).keys
            assertTrue("${language.code} missing: $missing", missing.isEmpty())
        }
    }
}
