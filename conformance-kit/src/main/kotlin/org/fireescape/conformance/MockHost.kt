package org.fireescape.conformance

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import org.fireescape.plugin.availability.AvailabilityContract
import org.fireescape.plugin.availability.IAvailability
import org.fireescape.plugin.catalog.CatalogContract
import org.fireescape.plugin.catalog.ICatalog
import org.fireescape.plugin.contentrows.ContentRowsContract
import org.fireescape.plugin.contentrows.IContentRows
import org.fireescape.plugin.idle.IIdle
import org.fireescape.plugin.idle.IdleContract
import org.fireescape.plugin.launchsource.ILaunchSource
import org.fireescape.plugin.launchsource.LaunchSourceContract
import org.fireescape.plugin.recommendation.IRecommendation
import org.fireescape.plugin.recommendation.RecommendationContract
import org.fireescape.plugin.recommendation.RecommendationRequest
import org.fireescape.plugin.spike.ISpikePlugin
import org.fireescape.plugin.wallpaper.IWallpaper
import org.fireescape.plugin.wallpaper.WallpaperContract
import org.fireescape.plugin.widget.IWidget
import org.fireescape.plugin.widget.WidgetContract
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * A minimal host that runs a plugin without the launcher (M0.8). It binds the plugin
 * service directly and checks the published contract rules, reporting pass or fail per
 * rule. Calls run under a timeout so a hanging plugin fails the rule instead of the kit.
 */
class MockHost(private val context: Context) {

    /** Checks the spike/1 contract (plugin-api/README.md) against one service component. */
    fun checkSpikeContract(component: ComponentName, timeoutMs: Long = 2_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = ISpikePlugin.Stub.asInterface(binder)

            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) {
                    RuleResult("api-version", true, "declared spike/1, reported 1")
                } else {
                    RuleResult("api-version", false, "declared spike/1 but reported $version")
                },
            )

            val description = timed(timeoutMs) { plugin.describe() }
            results.add(
                if (!description.isNullOrEmpty()) {
                    RuleResult("describe", true, description)
                } else {
                    RuleResult("describe", false, "no answer within ${timeoutMs}ms or empty")
                },
            )

            val echo = timed(timeoutMs) { plugin.slowEcho("kit", 100) }
            results.add(
                if (echo == "kit") {
                    RuleResult("echo", true, "slowEcho returned the text")
                } else {
                    RuleResult("echo", false, "expected 'kit', got '$echo' within ${timeoutMs}ms")
                },
            )
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /** Checks the launchsource/1 contract. The kit never calls open(): items must not open on their own. */
    fun checkLaunchSourceContract(component: ComponentName, timeoutMs: Long = 2_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = ILaunchSource.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared launchsource/1, reported 1")
                else RuleResult("api-version", false, "declared launchsource/1 but reported $version"),
            )
            val items = timed(timeoutMs) { plugin.items() }
            val itemsOk = items != null && items.isNotEmpty() && runCatching {
                LaunchSourceContract.validateItems(items)
            }.isSuccess
            results.add(
                if (itemsOk) RuleResult("items", true, "${items!!.size} valid items")
                else RuleResult("items", false, "missing, empty or invalid item list within ${timeoutMs}ms"),
            )
            // The kit never starts the intent: items must not open on their own.
            val intent = if (itemsOk) timed(timeoutMs) { plugin.intentFor(items!![0].id) } else null
            results.add(
                if (intent != null) RuleResult("intentFor", true, "first item yields an intent")
                else RuleResult("intentFor", false, "first item yielded no intent within ${timeoutMs}ms"),
            )
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /**
     * Checks the contentrows/1 contract. The kit never starts the intent and never
     * decodes the artwork: cards must not open on their own, images are bytes only.
     */
    fun checkContentRowsContract(component: ComponentName, timeoutMs: Long = 5_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = IContentRows.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared contentrows/1, reported 1")
                else RuleResult("api-version", false, "declared contentrows/1 but reported $version"),
            )
            val cards = timed(timeoutMs) { plugin.cards("en-US") }
            val cardsOk = cards != null && cards.isNotEmpty() && runCatching {
                ContentRowsContract.validateCards(cards)
            }.isSuccess
            results.add(
                if (cardsOk) RuleResult("cards", true, "${cards!!.size} valid cards")
                else RuleResult("cards", false, "missing, empty or invalid card list within ${timeoutMs}ms"),
            )
            // The kit never starts the intent: cards must not open on their own.
            val intent = if (cardsOk) timed(timeoutMs) { plugin.intentFor(cards!![0].id) } else null
            results.add(
                if (intent != null) RuleResult("intentFor", true, "first card yields an intent")
                else RuleResult("intentFor", false, "first card yielded no intent within ${timeoutMs}ms"),
            )
            val withImage = if (cardsOk) cards!!.firstOrNull { it.hasImage } else null
            if (withImage == null) {
                results.add(RuleResult("openImage", true, "no card declares an image"))
            } else {
                val pfd = timed(timeoutMs) { plugin.openImage(withImage.id) }
                val bytesOk = pfd != null && pfd.statSize > 0
                results.add(
                    if (bytesOk) RuleResult("openImage", true, "'${withImage.id}' yields ${pfd!!.statSize} bytes")
                    else RuleResult("openImage", false, "'${withImage.id}' declared an image but yielded no bytes"),
                )
                pfd?.close()
            }
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /**
     * Checks the catalog/1 contract. The kit sends a plain query and a browse request;
     * it never hands the provider anything about installed apps or watch history.
     */
    fun checkCatalogContract(component: ComponentName, timeoutMs: Long = 5_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = ICatalog.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared catalog/1, reported 1")
                else RuleResult("api-version", false, "declared catalog/1 but reported $version"),
            )
            val found = timed(timeoutMs) { plugin.search("a", "en-US") }
            val searchOk = found != null && runCatching { CatalogContract.validateTitles(found) }.isSuccess
            results.add(
                if (searchOk) RuleResult("search", true, "${found!!.size} valid titles for 'a'")
                else RuleResult("search", false, "search answered missing or invalid titles within ${timeoutMs}ms"),
            )
            val categories = timed(timeoutMs) { plugin.categories() }
            val categoriesOk = !categories.isNullOrEmpty()
            results.add(
                if (categoriesOk) RuleResult("categories", true, "${categories!!.size} categories")
                else RuleResult("categories", false, "no categories within ${timeoutMs}ms"),
            )
            val browsed = if (categoriesOk) timed(timeoutMs) { plugin.browse(categories!![0], "en-US") } else null
            val browseOk = browsed != null && runCatching { CatalogContract.validateTitles(browsed) }.isSuccess
            results.add(
                if (browseOk) RuleResult("browse", true, "${browsed!!.size} valid titles in '${categories!![0]}'")
                else RuleResult("browse", false, "browse answered missing or invalid titles within ${timeoutMs}ms"),
            )
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /**
     * Checks the availability/1 contract. The kit never starts an option's intent:
     * opening something is the user's selection, started by the launcher.
     */
    fun checkAvailabilityContract(component: ComponentName, timeoutMs: Long = 5_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = IAvailability.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared availability/1, reported 1")
                else RuleResult("api-version", false, "declared availability/1 but reported $version"),
            )
            val options = timed(timeoutMs) { plugin.optionsFor("kit-title", "Kit Title", 2020, "movie", "US") }
            val validated = runCatching {
                AvailabilityContract.validateOptions(options ?: emptyList())
            }
            val optionsOk = options != null && options.isNotEmpty() && validated.isSuccess
            results.add(
                if (optionsOk) {
                    RuleResult("options", true, "${options!!.size} valid options")
                } else {
                    val why = when {
                        options == null -> "no answer within ${timeoutMs}ms"
                        options.isEmpty() -> "empty list"
                        else -> validated.exceptionOrNull()
                            ?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "invalid list"
                    }
                    RuleResult("options", false, "options: $why")
                },
            )
            val first = if (optionsOk) options!![0] else null
            val intentOk = first != null && (first.intent.action != null || first.intent.data != null)
            results.add(
                if (intentOk) {
                    RuleResult("intent", true, "first option opens via ${first!!.intent.action ?: first.intent.data}")
                } else {
                    RuleResult("intent", false, "first option carries an intent with neither action nor data")
                },
            )
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /**
     * Checks the recommendation/1 contract at the lowest data level: a provider must
     * answer usefully with nothing granted. The kit never reads backdrop bytes into
     * memory beyond a size check, and never hands the provider any user data.
     */
    fun checkRecommendationContract(component: ComponentName, timeoutMs: Long = 5_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = IRecommendation.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared recommendation/1, reported 1")
                else RuleResult("api-version", false, "declared recommendation/1 but reported $version"),
            )
            val request = RecommendationRequest("CANDIDATE_POOL", "en-US", 5)
            val proposals = timed(timeoutMs) { plugin.propose(request) }
            val validated = runCatching {
                RecommendationContract.validateProposals(proposals ?: emptyList())
            }
            val proposalsOk = proposals != null && proposals.isNotEmpty() && validated.isSuccess
            results.add(
                if (proposalsOk) {
                    RuleResult("propose", true, "${proposals!!.size} valid proposals at CANDIDATE_POOL")
                } else {
                    val why = when {
                        proposals == null -> "no answer within ${timeoutMs}ms"
                        proposals.isEmpty() -> "empty list"
                        else -> validated.exceptionOrNull()
                            ?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "invalid list"
                    }
                    RuleResult("propose", false, "propose: $why")
                },
            )
            val withBackdrop = if (proposalsOk) proposals!!.firstOrNull { it.hasBackdrop } else null
            if (withBackdrop == null) {
                results.add(RuleResult("openBackdrop", true, "no proposal declares a backdrop"))
            } else {
                val pfd = timed(timeoutMs) { plugin.openBackdrop(withBackdrop.id) }
                val bytesOk = pfd != null && pfd.statSize > 0
                results.add(
                    if (bytesOk) {
                        RuleResult("openBackdrop", true, "'${withBackdrop.id}' yields ${pfd!!.statSize} bytes")
                    } else {
                        RuleResult("openBackdrop", false, "'${withBackdrop.id}' declared a backdrop but yielded no bytes")
                    },
                )
                pfd?.close()
            }
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /**
     * Checks the widget/1 contract. The kit reads one value; widgets are display-only,
     * so there is nothing to open and nothing that may take focus.
     */
    fun checkWidgetContract(component: ComponentName, timeoutMs: Long = 2_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = IWidget.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared widget/1, reported 1")
                else RuleResult("api-version", false, "declared widget/1 but reported $version"),
            )
            val widgets = timed(timeoutMs) { plugin.widgets() }
            val validated = runCatching { WidgetContract.validateWidgets(widgets ?: emptyList()) }
            val widgetsOk = widgets != null && widgets.isNotEmpty() && validated.isSuccess
            results.add(
                if (widgetsOk) {
                    RuleResult("widgets", true, "${widgets!!.size} valid widgets")
                } else {
                    val why = when {
                        widgets == null -> "no answer within ${timeoutMs}ms"
                        widgets.isEmpty() -> "empty list"
                        else -> validated.exceptionOrNull()
                            ?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "invalid list"
                    }
                    RuleResult("widgets", false, "widgets: $why")
                },
            )
            val first = if (widgetsOk) widgets!![0] else null
            val value = if (first != null) timed(timeoutMs) { plugin.value(first.id) } else null
            results.add(
                if (!value.isNullOrBlank()) {
                    RuleResult("value", true, "'${first!!.id}' answers '${value}'")
                } else {
                    RuleResult("value", false, "'${first?.id}' answered no value within ${timeoutMs}ms")
                },
            )
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /**
     * Checks the idle/1 contract. Bytes are size-checked only: the kit decodes and
     * plays nothing, and never enters an idle state.
     */
    fun checkIdleContract(component: ComponentName, timeoutMs: Long = 5_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = IIdle.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared idle/1, reported 1")
                else RuleResult("api-version", false, "declared idle/1 but reported $version"),
            )
            val items = timed(timeoutMs) { plugin.items() }
            val validated = runCatching { IdleContract.validateItems(items ?: emptyList()) }
            val itemsOk = items != null && items.isNotEmpty() && validated.isSuccess
            results.add(
                if (itemsOk) {
                    RuleResult("items", true, "${items!!.size} valid idle items")
                } else {
                    val why = when {
                        items == null -> "no answer within ${timeoutMs}ms"
                        items.isEmpty() -> "empty list"
                        else -> validated.exceptionOrNull()
                            ?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "invalid list"
                    }
                    RuleResult("items", false, "items: $why")
                },
            )
            val first = if (itemsOk) items!![0] else null
            val pfd = if (first != null) timed(timeoutMs) { plugin.openMedia(first.id) } else null
            val bytesOk = pfd != null && pfd.statSize > 0
            results.add(
                if (bytesOk) {
                    RuleResult("openMedia", true, "'${first!!.id}' yields ${pfd!!.statSize} bytes")
                } else {
                    RuleResult("openMedia", false, "'${first?.id}' yielded no bytes within ${timeoutMs}ms")
                },
            )
            pfd?.close()
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    /** Checks the wallpaper/1 contract. The kit decodes nothing and plays nothing. */
    fun checkWallpaperContract(component: ComponentName, timeoutMs: Long = 5_000): ConformanceReport {
        val results = mutableListOf<RuleResult>()
        var binder: IBinder? = null
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                binder = null
            }
        }
        val bound = context.bindService(
            Intent().setComponent(component), connection, Context.BIND_AUTO_CREATE,
        )
        val connected = bound && latch.await(5, TimeUnit.SECONDS)
        results.add(
            RuleResult("bind", connected, if (connected) "service connected" else "service did not connect"),
        )
        if (!connected) {
            if (bound) context.unbindService(connection)
            return ConformanceReport(component.flattenToShortString(), results)
        }
        try {
            val plugin = IWallpaper.Stub.asInterface(binder)
            val version = timed(timeoutMs) { plugin.pluginApiVersion }
            results.add(
                if (version == 1) RuleResult("api-version", true, "declared wallpaper/1, reported 1")
                else RuleResult("api-version", false, "declared wallpaper/1 but reported $version"),
            )
            val items = timed(timeoutMs) { plugin.media() }
            val itemsOk = items != null && items.isNotEmpty() && runCatching {
                WallpaperContract.validateMedia(items)
            }.isSuccess
            results.add(
                if (itemsOk) RuleResult("media", true, "${items!!.size} valid media items")
                else RuleResult("media", false, "missing, empty or invalid media list within ${timeoutMs}ms"),
            )
            val pfd = if (itemsOk) timed(timeoutMs) { plugin.openMedia(items!![0].id) } else null
            val bytesOk = pfd != null && pfd.statSize > 0
            results.add(
                if (bytesOk) RuleResult("openMedia", true, "first item yields ${pfd!!.statSize} bytes")
                else RuleResult("openMedia", false, "first item yielded no bytes within ${timeoutMs}ms"),
            )
            pfd?.close()
        } finally {
            context.unbindService(connection)
        }
        return ConformanceReport(component.flattenToShortString(), results)
    }

    private fun <T> timed(timeoutMs: Long, block: () -> T): T? {
        val executor = Executors.newSingleThreadExecutor()
        return try {
            executor.submit(Callable { block() }).get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            null
        } finally {
            executor.shutdownNow()
        }
    }
}
