package org.fireescape.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import org.fireescape.model.ThemePack

/** The colors and background a theme pack gives the home screen. */
data class HomeTheme(
    val background: Color,
    val surface: Color,
    val text: Color,
    val accent: Color,
    val muted: Color,
    val backgroundImage: ImageBitmap? = null,
) {
    companion object {
        val Default = HomeTheme(
            background = Color(0xFF101418),
            surface = Color(0xFF2A3440),
            text = Color.White,
            accent = Color(0xFF6DB3F2),
            muted = Color(0xFFB8C2CC),
        )

        fun from(pack: ThemePack, image: ImageBitmap?): HomeTheme {
            val text = Color(android.graphics.Color.parseColor(pack.colors.getValue("text")))
            return HomeTheme(
                background = Color(android.graphics.Color.parseColor(pack.colors.getValue("background"))),
                surface = Color(android.graphics.Color.parseColor(pack.colors.getValue("surface"))),
                text = text,
                accent = Color(android.graphics.Color.parseColor(pack.colors.getValue("accent"))),
                muted = text.copy(alpha = 0.72f),
                backgroundImage = image,
            )
        }
    }
}
