package com.example.spendtracker.domain.model

enum class GenZFontChoice(val storageKey: String) {
    BRAND_PAIRING("brand_pairing"),
    MANROPE("manrope"),
    DM_SANS("dm_sans"),
    PLUS_JAKARTA_SANS("plus_jakarta_sans"),
    SPACE_GROTESK("space_grotesk"),
    INSTRUMENT_SANS("instrument_sans"),
    SYSTEM_SANS("system_sans"),
    SERIF("serif");

    companion object {
        fun fromStorageKey(storageKey: String): GenZFontChoice =
            values().firstOrNull { it.storageKey == storageKey } ?: BRAND_PAIRING
    }
}

enum class GenZTextScale(val percent: Int) {
    STANDARD(100),
    LARGE(110),
    EXTRA_LARGE(120);

    companion object {
        fun fromPercent(percent: Int): GenZTextScale =
            values().firstOrNull { it.percent == percent } ?: STANDARD
    }
}
