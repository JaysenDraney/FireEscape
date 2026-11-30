package org.fireescape.launcher.plugin

import android.content.ComponentName
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fireescape.conformance.MockHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M0.8 L4: the kit runs against a good and a deliberately broken sample plugin APK.
 * These tests run in the emulator CI workflow, so the reference plugin's CI runs the kit.
 */
@RunWith(AndroidJUnit4::class)
class KitTest {
    private val target = InstrumentationRegistry.getInstrumentation().targetContext
    private val spikePkg = "org.fireescape.spike.plugin"

    @Test
    fun goodSamplePassesEveryRule() {
        val report = MockHost(target).checkSpikeContract(
            ComponentName(spikePkg, "$spikePkg.SpikePluginService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun brokenSampleFailsNamingTheRule() {
        val report = MockHost(target).checkSpikeContract(
            ComponentName(spikePkg, "$spikePkg.BrokenSpikeService"),
        )
        assertFalse(report.passed)
        val failed = report.results.first { !it.passed }
        assertEquals("api-version", failed.rule)
        assertTrue(report.render().contains("FAIL api-version"))
    }

    @Test
    fun referenceLaunchSourcePassesEveryRule() {
        val refPkg = "org.fireescape.reference.launchsource"
        val report = MockHost(target).checkLaunchSourceContract(
            ComponentName(refPkg, "$refPkg.SettingsShortcutsService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun referenceWallpaperPassesEveryRule() {
        val refPkg = "org.fireescape.reference.wallpaper"
        val report = MockHost(target).checkWallpaperContract(
            ComponentName(refPkg, "$refPkg.ReferenceWallpaperService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun referenceContentRowsPassesEveryRule() {
        val refPkg = "org.fireescape.reference.contentrows"
        val report = MockHost(target).checkContentRowsContract(
            ComponentName(refPkg, "$refPkg.FeaturedCardsService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun referenceCatalogPassesEveryRule() {
        val refPkg = "org.fireescape.reference.catalog"
        val report = MockHost(target).checkCatalogContract(
            ComponentName(refPkg, "$refPkg.SampleCatalogService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun referenceAvailabilityPassesEveryRule() {
        val refPkg = "org.fireescape.reference.availability"
        val report = MockHost(target).checkAvailabilityContract(
            ComponentName(refPkg, "$refPkg.SampleAvailabilityService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun referenceRecommendationPassesEveryRule() {
        val refPkg = "org.fireescape.reference.recommendation"
        val report = MockHost(target).checkRecommendationContract(
            ComponentName(refPkg, "$refPkg.LocalPicksService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun referenceWidgetsPassEveryRule() {
        val refPkg = "org.fireescape.reference.widget"
        val report = MockHost(target).checkWidgetContract(
            ComponentName(refPkg, "$refPkg.ClockWidgetService"),
        )
        assertTrue(report.render(), report.passed)
    }

    @Test
    fun referenceIdlePassesEveryRule() {
        val refPkg = "org.fireescape.reference.idle"
        val report = MockHost(target).checkIdleContract(
            ComponentName(refPkg, "$refPkg.AmbientService"),
        )
        assertTrue(report.render(), report.passed)
    }
}
