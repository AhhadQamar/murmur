// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcTest {
    private fun ev(q: String) = Calc.eval(q)

    @Test fun precedenceAndParentheses() {
        assertEquals("14", ev("2+3*4"))
        assertEquals("20", ev("(2+3)*4"))
        assertEquals("5", ev("10-2-3")) // left to right
        assertEquals("5", ev("5/2*2"))
    }

    @Test fun powerIsRightAssociativeAndUnaryMinusBindsLooser() {
        assertEquals("512", ev("2^3^2"))
        assertEquals("-4", ev("-2^2"))
        assertEquals("0.111111111111", ev("3^-2"))
    }

    @Test fun percent() {
        assertEquals("0.5", ev("50%"))
        assertEquals("10.5", ev("50%+10"))
        assertEquals("5", ev("100*5%"))
        assertEquals("1", ev("10%3")) // followed by an operand: modulo, not percent
        assertEquals("0.5", ev("(50%)"))
        assertEquals("-0.5", ev("-50%"))
    }

    @Test fun implicitMultiplication() {
        assertEquals("6", ev("2(3)+0"))
    }

    @Test fun formatting() {
        assertEquals("0.3", ev("0.1+0.2"))
        assertEquals("0.333333333333", ev("1/3"))
        assertEquals("1", ev(".5+.5"))
        assertEquals("3000000", ev("1000000*3"))
        assertEquals("0", ev("-0"))
        assertEquals("1.07150860719e301", ev("2^1000"))
        assertEquals("9.09494701773e-13", ev("2^-40"))
    }

    @Test fun whitespaceIsIgnored() {
        assertEquals("15", ev("12 + 3"))
        assertEquals("6", ev(" 2*3 "))
    }

    @Test fun notMathGivesNull() {
        assertNull(ev("42"))            // no operator
        assertNull(ev("abc"))
        assertNull(ev("+"))
        assertNull(ev("1/0"))           // infinity
        assertNull(ev("0/0"))           // NaN
        assertNull(ev("5%0"))
        assertNull(ev("1+"))
        assertNull(ev("()"))
        assertNull(ev("1.2.3+4"))
    }

    @Test fun phoneNumbersAndDatesAreNotSums() {
        assertNull(ev("2 3+4"))
        assertNull(ev("0300-1234567"))
        assertNull(ev("+92 300 1234567"))
        assertNull(ev("555-1234"))
        assertNull(ev("12-05-2026"))
        assertNull(ev("2026-12-05"))
    }

    @Test fun absurdNestingDoesNotCrash() {
        val deep = "(".repeat(50_000) + "1" + ")".repeat(50_000) + "+1"
        val r = ev(deep)
        assertTrue("got $r", r == null || r == "2")
    }
}
