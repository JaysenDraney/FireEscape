package org.fireescape.launcher.packs

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.fireescape.launcher.settings.SettingsStore
import org.fireescape.model.ThemePack
import org.fireescape.model.ThemePackFormat
import java.io.File

/** Bundled and installed Tier 0 packs. Invalid packs are skipped, never applied. */
class ThemeManager(private val context: Context, private val settings: SettingsStore) {

    data class Loaded(val pack: ThemePack, val image: ImageBitmap?)

    fun bundled(): List<Loaded> =
        (context.assets.list("packs") ?: emptyArray())
            .filter { it.endsWith(".json") }
            .mapNotNull { name ->
                runCatching {
                    val pack = ThemePackFormat.parse(
                        context.assets.open("packs/$name").readBytes().decodeToString(),
                    )
                    Loaded(pack, pack.backgroundImage?.let { image ->
                        BitmapFactory.decodeByteArray(
                            context.assets.open("packs/$image").readBytes(), 0,
                            context.assets.open("packs/$image").readBytes().size,
                        )?.asImageBitmap()
                    })
                }.getOrNull()
            }

    fun installed(): List<Loaded> =
        File(context.filesDir, "packs").listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { dir ->
                runCatching {
                    val pack = ThemePackFormat.parse(File(dir, "pack.json").readText())
                    Loaded(pack, pack.backgroundImage?.let { image ->
                        File(dir, image).takeIf { it.isFile }?.readBytes()?.let {
                            BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap()
                        }
                    })
                }.getOrNull()
            }
            ?: emptyList()

    fun all(): List<Loaded> = bundled() + installed()

    fun currentId(): String = settings["theme.pack"] ?: "dark-default"

    /** Selects a pack and persists the choice; null when the id is unknown or invalid. */
    fun select(id: String): Loaded? {
        val loaded = all().firstOrNull { it.pack.id == id } ?: return null
        settings.put("theme.pack", id)
        return loaded
    }

    fun current(): Loaded =
        all().firstOrNull { it.pack.id == currentId() } ?: bundled().first()
}
