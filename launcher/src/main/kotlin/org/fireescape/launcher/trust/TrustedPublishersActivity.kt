package org.fireescape.launcher.trust

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.DataHandover
import org.fireescape.model.TrustedPublisher
import java.io.File

/**
 * Trusted publishers and the data log (M3.1). Launched from settings to manage the list,
 * or from the install flow with a candidate to confirm. Intent extras pick the opening
 * screen: a candidate opens [AddPublisherScreen]; [EXTRA_SHOW_LOG] opens [DataLogScreen].
 */
class TrustedPublishersActivity : ComponentActivity() {

    private enum class View { LIST, ADD, LOG }

    private lateinit var store: TrustedPublisherStore
    private lateinit var dataLog: DataLogStore

    private var view by mutableStateOf(View.LIST)
    private var candidate by mutableStateOf<TrustedPublisher?>(null)
    private var publishers by mutableStateOf<List<TrustedPublisher>>(emptyList())
    private var entries by mutableStateOf<List<DataHandover>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsStore(File(filesDir, "settings.properties"))
        store = TrustedPublisherStore(settings)
        dataLog = DataLogStore(File(filesDir, "data-log.json"))

        val fingerprint = intent.getStringExtra(EXTRA_FINGERPRINT)
        val name = intent.getStringExtra(EXTRA_NAME)
        val sourceUrl = intent.getStringExtra(EXTRA_SOURCE_URL)
        view = when {
            fingerprint != null && name != null && sourceUrl != null -> {
                candidate = TrustedPublisher(fingerprint, name, sourceUrl)
                View.ADD
            }
            intent.getBooleanExtra(EXTRA_SHOW_LOG, false) -> View.LOG
            else -> View.LIST
        }
        refresh()

        setContent {
            when (view) {
                // A cancelled add keeps its candidate, so "Add publisher" can reopen it.
                View.ADD -> candidate?.let { current ->
                    AddPublisherScreen(
                        candidate = current,
                        onConfirm = { confirm(current) },
                        onCancel = { view = View.LIST },
                    )
                }
                View.LOG -> DataLogScreen(entries = entries, onBack = { view = View.LIST })
                View.LIST -> TrustedPublishersScreen(
                    publishers = publishers,
                    onAddClick = candidate?.let { { view = View.ADD } },
                    onRemove = { fingerprintToRemove ->
                        store.remove(fingerprintToRemove)
                        refresh()
                    },
                    onOpenLog = { view = View.LOG },
                )
            }
        }
    }

    private fun confirm(publisher: TrustedPublisher) {
        if (store.add(publisher) == null) {
            candidate = null
            view = View.LIST
        }
        refresh()
    }

    private fun refresh() {
        publishers = store.list()
        entries = dataLog.list()
    }

    companion object {
        const val EXTRA_FINGERPRINT = "fingerprint"
        const val EXTRA_NAME = "name"
        const val EXTRA_SOURCE_URL = "sourceUrl"
        const val EXTRA_SHOW_LOG = "showLog"
    }
}
