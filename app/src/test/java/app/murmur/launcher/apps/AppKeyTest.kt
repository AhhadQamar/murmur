// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppKeyTest {
    private val component = "com.example.mail/com.example.mail.Main"

    @Test fun primaryUserKeepsTheBareComponent() {
        assertEquals(component, appKey(component, PRIMARY_USER_SERIAL))
    }

    @Test fun otherProfilesAreSuffixedWithTheirSerial() {
        assertEquals("$component#10", appKey(component, 10))
    }

    @Test fun samePackageInTwoProfilesIsTwoEntries() {
        assertTrue(appKey(component, 0) != appKey(component, 10))
        assertTrue(appKey(component, 10) != appKey(component, 11))
    }
}
