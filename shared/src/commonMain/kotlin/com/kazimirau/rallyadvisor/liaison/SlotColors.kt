package com.kazimirau.rallyadvisor.liaison

/** The background of a big slot's card. [key] is the saved name; [argb] is 0xAARRGGBB. Every one reads well with every [SlotDigits] (contrast of at least 4.5 to 1, tested). */
enum class SlotBackground(val key: String, val argb: Long) {
    Slate("slate", 0xFF0E171B),   // today's card color
    Black("black", 0xFF000000),
    Navy("navy", 0xFF0B1A3A),
    DarkGreen("darkgreen", 0xFF0C2A1A),
    DarkRed("darkred", 0xFF3A1210),
}

/** The color of the big digits of a slot. */
enum class SlotDigits(val key: String, val argb: Long) {
    White("white", 0xFFFFFFFF),   // today's digit color
    Teal("teal", 0xFF05F7D8),
    Amber("amber", 0xFFFFB300),
    Red("red", 0xFFFF5A4D),
    Yellow("yellow", 0xFFFFE600),
    Cyan("cyan", 0xFF4DD0FF),
}

data class SlotColors(val background: SlotBackground = SlotBackground.Slate, val digits: SlotDigits = SlotDigits.White)

/**
 * The colors of each slot type; colors follow the type, not the slot. Every type always has an entry (the default is all
 * three at the default colors), so two styles with the same colors are equal whether they were built or decoded.
 */
data class SlotStyles(val colors: Map<SlotType, SlotColors> = SlotType.entries.associateWith { SlotColors() }) {
    fun colorsOf(type: SlotType): SlotColors = colors[type] ?: SlotColors()

    fun with(type: SlotType, colors: SlotColors): SlotStyles = SlotStyles(this.colors + (type to colors))

    /** The saved form, for example `odometer1=slate:white;odometer2=slate:white;speed=slate:white`. */
    fun encode(): String = SlotType.entries.joinToString(";") {
        val c = colorsOf(it)
        "${it.key}=${c.background.key}:${c.digits.key}"
    }

    companion object {
        /** Each part that names a known type and two known colors is used; anything else leaves that type at its default. Never throws. */
        fun decode(text: String?): SlotStyles {
            var styles = SlotStyles()
            for (part in text.orEmpty().split(';')) {
                val type = SlotType.entries.firstOrNull { part.substringBefore('=') == it.key } ?: continue
                val keys = part.substringAfter('=', "").split(':')
                if (keys.size != 2) continue
                val background = SlotBackground.entries.firstOrNull { it.key == keys[0] } ?: continue
                val digits = SlotDigits.entries.firstOrNull { it.key == keys[1] } ?: continue
                styles = styles.with(type, SlotColors(background, digits))
            }
            return styles
        }
    }
}
