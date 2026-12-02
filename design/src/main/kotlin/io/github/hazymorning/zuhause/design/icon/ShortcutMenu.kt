package io.github.hazymorning.zuhause.design.icon

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Icon
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

/** The shortcuts in the menu of the app's icon on the launcher. */
public object ShortcutMenu {
    /** How many scenes the menu offers after Lights off. */
    public const val SCENES: Int = 3

    /**
     * [glyph] as a shortcut's icon, drawn as the app's own icon is: in the ink of its letter on its sage ground, a
     * third of the adaptive icon's width, so the launcher's mask leaves it room.
     */
    public fun icon(context: Context, glyph: Glyph): Icon {
        val size = (ADAPTIVE_ICON_DP * context.resources.displayMetrics.density).roundToInt()
        val bitmap = createBitmap(width = size, height = size)
        val canvas = Canvas(bitmap)
        canvas.drawColor(GROUND)
        val drawable = checkNotNull(context.getDrawable(glyph.drawable)).mutate()
        drawable.setTint(INK)
        val inset = (size * (1 - GLYPH_SHARE) / 2).roundToInt()
        drawable.setBounds(inset, inset, size - inset, size - inset)
        drawable.draw(canvas)
        return Icon.createWithAdaptiveBitmap(bitmap)
    }
}

private const val ADAPTIVE_ICON_DP = 108
private const val GLYPH_SHARE = 1f / 3

// The colours of the launcher icon: icon_launcher_background.xml and the letter of icon_launcher_foreground.xml.
private const val GROUND = 0xFFC7CBAE.toInt()
private const val INK = 0xFF263024.toInt()
