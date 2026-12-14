package com.kazimirau.rallyadvisor

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StringsParityTest {
    /** (English file, Russian file) pairs, relative to the repository root. */
    private val pairs = listOf(
        "shared/src/commonMain/composeResources/values/strings.xml" to
            "shared/src/commonMain/composeResources/values-ru/strings.xml",
        "androidApp/src/main/res/values/strings.xml" to "androidApp/src/main/res/values-ru/strings.xml",
    )

    private val entry = Regex("""<string\s+name="([A-Za-z0-9_]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    private val placeholder = Regex("""%\d+\$[sd]""")

    private fun root(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) dir = dir.parentFile
        return dir ?: error("repository root not found")
    }

    private fun read(path: String): Map<String, String> {
        val text = File(root(), path).readText()
        return entry.findAll(text).associate { it.groupValues[1] to it.groupValues[2].trim() }
    }

    @Test
    fun everyKeyExistsInBothLanguagesWithTheSamePlaceholders() {
        for ((en, ru) in pairs) {
            val english = read(en)
            val russian = read(ru)
            assertTrue(english.isNotEmpty(), "no strings found in $en")
            assertEquals(english.keys, russian.keys, "keys differ between $en and $ru")
            for ((key, value) in english) {
                assertTrue(value.isNotEmpty(), "empty English value for $key")
                assertTrue(russian.getValue(key).isNotEmpty(), "empty Russian value for $key")
                assertEquals(
                    placeholder.findAll(value).map { it.value }.sorted().toList(),
                    placeholder.findAll(russian.getValue(key)).map { it.value }.sorted().toList(),
                    "placeholders differ for $key",
                )
            }
        }
    }
}
