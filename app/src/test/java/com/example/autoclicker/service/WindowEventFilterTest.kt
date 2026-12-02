package com.example.autoclicker.service

import org.junit.Assert.assertEquals
import org.junit.Test

class WindowEventFilterTest {

    private val targetPkg = "com.example.targetapp"
    private val ownPkg = "com.example.autoclicker"
    private val imePkgs = setOf("com.google.android.inputmethod.latin", "com.samsung.android.honeyboard")

    @Test
    fun `target package returns SHOW`() {
        val action = WindowEventFilter.evaluate(
            eventPackage = targetPkg,
            targetPackage = targetPkg,
            ownPackage = ownPkg,
            activeImePackages = imePkgs
        )
        assertEquals(WindowAction.SHOW, action)
    }

    @Test
    fun `own package returns IGNORE`() {
        val action = WindowEventFilter.evaluate(
            eventPackage = ownPkg,
            targetPackage = targetPkg,
            ownPackage = ownPkg,
            activeImePackages = imePkgs
        )
        assertEquals(WindowAction.IGNORE, action)
    }

    @Test
    fun `systemui returns IGNORE`() {
        val action = WindowEventFilter.evaluate(
            eventPackage = "com.android.systemui",
            targetPackage = targetPkg,
            ownPackage = ownPkg,
            activeImePackages = imePkgs
        )
        assertEquals(WindowAction.IGNORE, action)
    }

    @Test
    fun `active IME returns IGNORE so keyboard does not hide overlay`() {
        val action = WindowEventFilter.evaluate(
            eventPackage = "com.google.android.inputmethod.latin",
            targetPackage = targetPkg,
            ownPackage = ownPkg,
            activeImePackages = imePkgs
        )
        assertEquals(WindowAction.IGNORE, action)
    }

    @Test
    fun `null or blank package returns IGNORE`() {
        assertEquals(
            WindowAction.IGNORE,
            WindowEventFilter.evaluate(null, targetPkg, ownPkg, imePkgs)
        )
        assertEquals(
            WindowAction.IGNORE,
            WindowEventFilter.evaluate("   ", targetPkg, ownPkg, imePkgs)
        )
    }

    @Test
    fun `launcher or other app returns SCHEDULE_HIDE`() {
        val action = WindowEventFilter.evaluate(
            eventPackage = "com.google.android.apps.nexuslauncher",
            targetPackage = targetPkg,
            ownPackage = ownPkg,
            activeImePackages = imePkgs
        )
        assertEquals(WindowAction.SCHEDULE_HIDE, action)
    }
}

