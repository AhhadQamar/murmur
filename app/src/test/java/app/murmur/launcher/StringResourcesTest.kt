// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Android's resource compiler (AAPT2) refuses some text that looks fine: an unescaped apostrophe, or a broken
 * \\uXXXX escape. That only shows up in the "merge resources" step, a minute into a CI run. This test makes the
 * same two checks in seconds. In a string resource, write ’ (typographic) or \' for an apostrophe.
 */
class StringResourcesTest {
    private val strings = File("src/main/res/values/strings.xml") // unit tests run with the module as working dir
    private val entry = Regex("""<string\b[^>]*\bname="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)

    /** What is wrong with this string's text (as AAPT2 sees it after XML decoding), or null if it is fine. */
    private fun problem(raw: String): String? {
        val text = raw.replace("&apos;", "'").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
        var quoted = false
        var i = 0
        while (i < text.length) {
            when (val c = text[i]) {
                '"' -> quoted = !quoted
                '\'' -> if (!quoted) return "unescaped apostrophe (write \\' or use ’)"
                '\\' -> {
                    val next = text.getOrNull(i + 1) ?: return "backslash at the end of the string"
                    if (next == 'u') {
                        val hex = text.drop(i + 2).take(4)
                        if (hex.length < 4 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                            return "invalid unicode escape sequence"
                        }
                        i += 5
                    } else {
                        i += 1
                    }
                }
                else -> Unit
            }
            i++
        }
        return null
    }

    @Test fun noStringResourceBreaksTheResourceCompiler() {
        assertTrue("can't find ${strings.absolutePath}", strings.exists())
        val found = entry.findAll(strings.readText()).toList()
        assertTrue("found no strings to check", found.isNotEmpty())
        for (m in found) {
            val (name, text) = m.destructured
            val p = problem(text)
            assertTrue("string/$name: $p in \"$text\"", p == null)
        }
    }

    @Test fun theCheckCatchesWhatItGuardsAgainst() {
        assertNotNull(problem("Couldn't open that"))      // the bug that broke the first CI run
        assertNotNull(problem("Couldn&apos;t open that")) // an entity decodes to the same thing
        assertNotNull(problem("broken \\u12"))
        assertNotNull(problem("ends with \\"))
        assertNull(problem("Couldn\\'t open that"))
        assertNull(problem("Couldn’t open that"))
        assertNull(problem("\"Couldn't\" inside quotes is fine"))
        assertNull(problem("caf\\u00e9"))
        assertNull(problem("Dock is full (%1\$d). Unpin one first."))
    }
}
