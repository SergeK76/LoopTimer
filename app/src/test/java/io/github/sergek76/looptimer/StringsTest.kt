package io.github.sergek76.looptimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringsTest {

    @Test
    fun everyLanguageHasAllTextsFilled() {
        for (language in AppLanguage.entries) {
            val strings = stringsFor(language)
            for (field in AppStrings::class.java.declaredFields) {
                if (field.type != String::class.java) continue
                field.isAccessible = true
                val value = field.get(strings) as String
                assertTrue("${language.name}: пустая строка ${field.name}", value.isNotBlank())
            }
        }
    }

    @Test
    fun everyLanguageNamesAllPalettes() {
        for (language in AppLanguage.entries) {
            val strings = stringsFor(language)
            assertEquals("${language.name}: тёмные палитры", DarkPalettes.size, strings.darkPalettes.size)
            assertEquals("${language.name}: светлые палитры", LightPalettes.size, strings.lightPalettes.size)
            assertTrue((strings.darkPalettes + strings.lightPalettes).all { it.isNotBlank() })
        }
    }

    @Test
    fun unknownLanguageFallsBackToEnglish() {
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("xx"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.RU, AppLanguage.fromCode("ru"))
    }

    @Test
    fun languageMenuStartsWithEnglish() {
        assertEquals(AppLanguage.EN, AppLanguage.entries.first())
    }
}
