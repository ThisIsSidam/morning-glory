package app.morning.glory.core.alarmscreen

/** What is drawn behind the clock. The stored form is [key]; anything unrecognised parses to the default. */
sealed interface AlarmBackground {
    val key: String

    data class Gradient(val preset: GradientPreset) : AlarmBackground {
        override val key: String get() = "$GRADIENT_PREFIX${preset.key}"
    }

    /** A premade pattern; with [animated] it moves slowly (see `PatternMotion`), otherwise it stands still. */
    data class Pattern(val preset: PatternPreset, val animated: Boolean = false) : AlarmBackground {
        override val key: String get() = "$PATTERN_PREFIX${preset.key}" + if (animated) ":$ANIMATED_SUFFIX" else ""
    }

    /** The photo the user picked, stored by `AlarmImageStore`. */
    data object Image : AlarmBackground {
        override val key: String get() = IMAGE_KEY
    }

    companion object {
        private const val GRADIENT_PREFIX = "gradient:"
        private const val PATTERN_PREFIX = "pattern:"
        private const val IMAGE_KEY = "image"
        private const val ANIMATED_SUFFIX = "animated"

        val DEFAULT: AlarmBackground = Gradient(GradientPreset.THEME)

        fun parse(raw: String?): AlarmBackground = when {
            raw == null -> DEFAULT
            raw == IMAGE_KEY -> Image
            raw.startsWith(GRADIENT_PREFIX) ->
                GradientPreset.entries.firstOrNull { it.key == raw.removePrefix(GRADIENT_PREFIX) }
                    ?.let { Gradient(it) } ?: DEFAULT

            raw.startsWith(PATTERN_PREFIX) -> parsePattern(raw.removePrefix(PATTERN_PREFIX))

            else -> DEFAULT
        }

        /** "flower" or "flower:animated"; anything else, including an unknown suffix, is the default background. */
        private fun parsePattern(rest: String): AlarmBackground {
            val parts = rest.split(":")
            val animated = when (parts.size) {
                1 -> false
                2 -> if (parts[1] == ANIMATED_SUFFIX) true else return DEFAULT
                else -> return DEFAULT
            }
            return PatternPreset.entries.firstOrNull { it.key == parts[0] }?.let { Pattern(it, animated) } ?: DEFAULT
        }
    }
}

/**
 * Everything the user can change about the alarm screen: what is behind the clock. The clock and the
 * buttons are fixed (a big digital clock and quiet pill buttons).
 */
data class AlarmScreenStyle(
    val background: AlarmBackground = AlarmBackground.DEFAULT,
    /** Blur of a custom image, 0 (sharp) to 100. Ignored for gradients and patterns. */
    val blurPercent: Int = 0
) {
    companion object {
        val DEFAULT = AlarmScreenStyle()

        /** Builds a style from the raw stored values; missing or unrecognised values become the defaults. */
        fun fromStored(
            background: String?,
            blurPercent: Int
        ) = AlarmScreenStyle(
            background = AlarmBackground.parse(background),
            blurPercent = blurPercent.coerceIn(0, 100)
        )
    }
}
