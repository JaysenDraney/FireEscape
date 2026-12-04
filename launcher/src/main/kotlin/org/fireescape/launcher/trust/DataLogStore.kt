package org.fireescape.launcher.trust

import org.fireescape.model.DataHandover
import org.fireescape.model.DataHandoverPolicy
import org.fireescape.model.DataLevel
import java.io.File
import java.time.Instant

/**
 * The data handover log, persisted as a JSON file in the launcher's private storage.
 * Every recommendation handover appends an entry (newest first, capped); the settings
 * screen reads it back so the user can see what left the device and when.
 */
class DataLogStore(private val file: File) {

    /** The recorded handovers, newest first; a corrupt or missing file reads back empty. */
    @Synchronized
    fun list(): List<DataHandover> {
        if (!file.isFile) return emptyList()
        return try {
            DataHandoverPolicy.fromJson(file.readText())
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Records one handover, trimming the log to [DataHandoverPolicy.MAX_ENTRIES]. */
    @Synchronized
    fun record(
        providerPackage: String,
        providerName: String,
        dataLevel: DataLevel,
        timestampIso: String = Instant.now().toString(),
    ) {
        val entry = DataHandover(providerPackage, providerName, dataLevel, timestampIso)
        write(DataHandoverPolicy.record(list(), entry))
    }

    /** Empties the log. */
    @Synchronized
    fun clear() {
        write(emptyList())
    }

    private fun write(entries: List<DataHandover>) {
        file.parentFile?.mkdirs()
        file.writeText(DataHandoverPolicy.toJson(entries))
    }
}
