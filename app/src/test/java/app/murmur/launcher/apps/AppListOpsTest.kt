// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppListOpsTest {
    private data class Row(val pkg: String, val user: Long, val label: String)

    private val order = Comparator<Row> { a, b ->
        val l = a.label.compareTo(b.label)
        if (l != 0) l else a.user.compareTo(b.user)
    }

    private fun merge(current: List<Row>, pkg: String, user: Long, fresh: List<Row>) =
        mergePackage(current, pkg, user, fresh, { it.pkg }, { it.user }, order)

    private val mail = Row("mail", 0, "Mail")
    private val workMail = Row("mail", 10, "Mail")
    private val camera = Row("camera", 0, "Camera")
    private val current = listOf(camera, mail, workMail)

    @Test fun replacesOnlyThatPackageForThatUser() {
        val renamed = Row("mail", 0, "Mail Pro")
        val result = merge(current, "mail", 0, listOf(renamed))
        // the work-profile copy of the same package is untouched
        assertEquals(listOf(camera, workMail, renamed), result)
    }

    @Test fun emptyFreshListRemovesThePackage() {
        // uninstalled, or its profile went to sleep
        assertEquals(listOf(camera, mail), merge(current, "mail", 10, emptyList()))
    }

    @Test fun newPackageIsInsertedInOrder() {
        val clock = Row("clock", 0, "Clock")
        assertEquals(listOf(camera, clock, mail, workMail), merge(current, "clock", 0, listOf(clock)))
    }

    @Test fun mergingNothingNewChangesNothing() {
        assertEquals(current, merge(current, "unknown", 0, emptyList()))
    }

    @Test fun oneEventCanRestoreSeveralEntriesOfAPackage() {
        val a = Row("suite", 0, "Suite Docs")
        val b = Row("suite", 0, "Suite Sheets")
        assertEquals(listOf(camera, mail, workMail, a, b), merge(current, "suite", 0, listOf(b, a)))
    }

    @Test fun summaryWording() {
        assertEquals("1 app", appSummary(1, 0))
        assertEquals("142 apps", appSummary(142, 0))
        assertEquals("142 apps · 12 in work profile", appSummary(142, 12))
        assertEquals("0 apps", appSummary(0, 0))
    }
}
