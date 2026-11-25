package app.morning.glory.core.alarmscreen

/** The premade patterns, drawn on the theme's surface colour in theme colours (see `AlarmBackdrop`). */
enum class PatternPreset(val key: String, val label: String) {
    FLOWER("flower", "Flower"),
    BLOOM_FIELD("bloom_field", "Blooms"),
    DOTS("dots", "Dots"),
    WAVES("waves", "Waves"),
    RINGS("rings", "Rings")
}
