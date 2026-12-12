package app.reelstack.data.julekalender

/**
 * What is drawn behind the doors. [hasSky] is false for the interiors: they paint opaque walls, so a
 * series' backdrop picture could never show through and is not loaded.
 */
enum class SceneKind(val hasSky: Boolean = true) {
    BLUE_MOUNTAINS, SHOP_STREET, OLD_PARLOUR(false), PLAYROOM, SNOWY_FARM, MOON_PEAK, FJORD_FERRY,
    HILLSIDE_CAVE, CASTLE_COURTYARD, CASTLE_NIGHT, PIGSTY(false), BARN_WALL(false), SNOW_FOREST_PORTAL, VIDDA,
    ICE_DOMES, COSY_ROOM, JUNKYARD, INN_CORRIDOR(false), KITCHEN_TABLE(false), BARN_CELLAR(false), PETROL_STATION,
    PRESENTS_PARLOUR(false), SNOW_FOREST,
}

/** Shape and material of the doors. */
enum class DoorStyle {
    ICE_HATCH, SHOP_DOOR, CUPBOARD, GIFT, BARN_HATCH, MOON_BAUBLE, PORTHOLE, CAVE_ARCH,
    CASTLE_WINDOW, CANDLE_WINDOW, PEN_GATE, LOFT_HATCH, FROST_WINDOW, TRAIL_MARKER, ICE_PANEL,
    ADVENT_PANE, HUBCAP, ROOM_DOOR, GINGERBREAD_WINDOW, PLANK_DOOR, LOCKER, SNOWY_HATCH,
}

/** The one calm motion of a scene. */
enum class AmbientKind {
    SKY_DEEPEN, WINDOWS_FLICKER, CANDLE_SWAY, GLITTER, SNOW, BLUE_HOUR, BUBBLES_SWELL, NOTES_RISE,
    SNOW_BEGINS, GHOST_SHIMMER, FAIRY_LIGHTS, LANTERN_DUST, AURORA, STAR_TWINKLE, WELD_SPARKS,
    LANTERN_FLICKER, STEAM, BULB_SWAY, NEON_FLICKER, BOW_TWITCH,
}

/** Five colours as 0xAARRGGBB longs. */
data class JulePalette(val night: Long, val mid: Long, val accent: Long, val warm: Long, val text: Long)

data class JulekalenderTheme(
    val key: String,
    val scene: SceneKind,
    val door: DoorStyle,
    val ambient: AmbientKind,
    /** Short ids of the small motifs the scene draws. */
    val ornaments: List<String>,
    val palette: JulePalette,
)

object JulekalenderThemes {
    private fun pal(night: Long, mid: Long, accent: Long, warm: Long, text: Long) = JulePalette(
        0xFF000000L or night, 0xFF000000L or mid, 0xFF000000L or accent, 0xFF000000L or warm,
        0xFF000000L or text,
    )

    private val snofallPalette = pal(0x0F2742, 0x7FB8E6, 0x4FD1C5, 0xFFC46B, 0xF4F9FF)

    private val blafjell = JulekalenderTheme(
        "blafjell", SceneKind.BLUE_MOUNTAINS, DoorStyle.ICE_HATCH, AmbientKind.SKY_DEEPEN,
        listOf("blue-cap", "brass-horn", "lussekatt-swirl", "icicle", "timber-gable"),
        pal(0x0B1F4A, 0x2F5FA8, 0x8EC5F0, 0xF2C46B, 0xEAF3FF),
    )
    private val skomakergata = JulekalenderTheme(
        "skomakergata", SceneKind.SHOP_STREET, DoorStyle.SHOP_DOOR, AmbientKind.WINDOWS_FLICKER,
        listOf("shoe-last", "small-shoes", "cuckoo-clock", "paper-star", "shop-bell"),
        pal(0x3B2A20, 0x8A5A34, 0xC9A66B, 0xF4D58D, 0xFFF4E0),
    )
    private val amalie = JulekalenderTheme(
        "amalie", SceneKind.OLD_PARLOUR, DoorStyle.CUPBOARD, AmbientKind.CANDLE_SWAY,
        listOf("red-cap", "grandfather-clock", "patchwork-quilt", "pine-sprig", "candle-stub"),
        pal(0x5A1E1E, 0xB3262B, 0xD9A441, 0x2E4A3A, 0xFFF2D6),
    )
    private val fantorangen = JulekalenderTheme(
        "fantorangen", SceneKind.PLAYROOM, DoorStyle.GIFT, AmbientKind.GLITTER,
        listOf("glitter-heart", "gingerbread", "lucia-crown", "stocking"),
        pal(0x3A2A7A, 0xE8423B, 0xFFC93C, 0x3DBE8B, 0xFFFFFF),
    )
    private val svingen = JulekalenderTheme(
        "svingen", SceneKind.SNOWY_FARM, DoorStyle.BARN_HATCH, AmbientKind.SNOW,
        listOf("snow-fort", "sledge", "treasure-map", "mittens-on-line", "fence-lantern"),
        pal(0x1C2B3A, 0x5E7A8C, 0xC5473A, 0xF3C969, 0xF4F7FA),
    )
    private val manetoppen = JulekalenderTheme(
        "manetoppen", SceneKind.MOON_PEAK, DoorStyle.MOON_BAUBLE, AmbientKind.BLUE_HOUR,
        listOf("blueberry-sprig", "glass-bauble", "hourglass", "echo-rings", "crescent-moon"),
        pal(0x0B1B3F, 0x1F4E8C, 0xB3262E, 0xFFC46B, 0xF4EFE6),
    )
    private val julefergaa = JulekalenderTheme(
        "julefergaa", SceneKind.FJORD_FERRY, DoorStyle.PORTHOLE, AmbientKind.BUBBLES_SWELL,
        listOf("brass-horn", "gold-star", "life-buoy", "bubbles", "ferry-silhouette"),
        pal(0x0A2A3C, 0x2F6F7E, 0xC8352B, 0xF2B84B, 0xEDE7D6),
    )
    private val theJulekalender = JulekalenderTheme(
        "the-julekalender", SceneKind.HILLSIDE_CAVE, DoorStyle.CAVE_ARCH, AmbientKind.NOTES_RISE,
        listOf("wind-up-key", "clasped-book", "drop-stone", "music-note", "potato-rows"),
        pal(0x14233A, 0x3E4F3A, 0x8C5A2B, 0xE8A33D, 0xF1E9D6),
    )
    private val julekongen = JulekalenderTheme(
        "julekongen", SceneKind.CASTLE_COURTYARD, DoorStyle.CASTLE_WINDOW, AmbientKind.SNOW_BEGINS,
        listOf("snow-glove", "crown", "heraldic-shield", "torch", "pennant"),
        pal(0x0E1A2B, 0x4B5D73, 0xA9C4D8, 0xD9A441, 0xF5F8FA),
    )
    private val greveholm = JulekalenderTheme(
        "greveholm", SceneKind.CASTLE_NIGHT, DoorStyle.CANDLE_WINDOW, AmbientKind.GHOST_SHIMMER,
        listOf("tower", "crown", "griffin-silhouette", "egg", "skeleton-key", "rocket"),
        pal(0x12101F, 0x3B2F4F, 0x6D8B6B, 0xE5B65A, 0xEFE8F2),
    )
    private val bingen = JulekalenderTheme(
        "bingen", SceneKind.PIGSTY, DoorStyle.PEN_GATE, AmbientKind.FAIRY_LIGHTS,
        listOf("hay-bale", "glitter-heart", "porridge-bowl", "pitchfork", "fairy-lights"),
        pal(0x1B1F2E, 0x8E2B2B, 0xD9B65C, 0xFF4F9A, 0xFFF6E6),
    )
    private val laaven = JulekalenderTheme(
        "laaven", SceneKind.BARN_WALL, DoorStyle.LOFT_HATCH, AmbientKind.LANTERN_DUST,
        listOf("grey-banner", "white-banner", "ballot-box", "milk-churn", "rope-pulley"),
        pal(0x2A2118, 0x7A2E22, 0xC9A24B, 0x8C8C8C, 0xFFF3DC),
    )
    private val snofall = JulekalenderTheme(
        "snofall", SceneKind.SNOW_FOREST_PORTAL, DoorStyle.FROST_WINDOW, AmbientKind.AURORA,
        listOf("snow-crystal", "portal-ring", "pole-lantern", "wax-seal", "frosted-pine"),
        snofallPalette,
    )
    private val snofall2 = JulekalenderTheme(
        "snofall-2", SceneKind.VIDDA, DoorStyle.TRAIL_MARKER, AmbientKind.AURORA,
        listOf("cairn", "red-t-marker", "sledge-track", "snow-crystal"),
        snofallPalette.copy(mid = 0xFF5E8FB8L),
    )
    private val stjernestov = JulekalenderTheme(
        "stjernestov", SceneKind.ICE_DOMES, DoorStyle.ICE_PANEL, AmbientKind.STAR_TWINKLE,
        listOf("four-point-star", "star-jar", "telescope", "constellation", "ice-carving"),
        pal(0x0B1030, 0x2B2F77, 0x9DE3F2, 0xFFD76A, 0xF2F6FF),
    )
    private val teodor = JulekalenderTheme(
        "teodor", SceneKind.COSY_ROOM, DoorStyle.ADVENT_PANE, AmbientKind.CANDLE_SWAY,
        listOf("honey-jar", "gingerbread-house", "paper-heart-basket", "straw-star", "candle"),
        pal(0x2F5D3A, 0xA63A3A, 0xE0A93B, 0x8A5A33, 0xFFF6E0),
    )
    private val vazelina = JulekalenderTheme(
        "vazelina", SceneKind.JUNKYARD, DoorStyle.HUBCAP, AmbientKind.WELD_SPARKS,
        listOf("tinsel-tyre", "wrench", "bolt-star", "hubcap-snowflake", "hazard-stripe"),
        pal(0x1D2024, 0xA8512B, 0xF2C230, 0xC62828, 0xFFF4E0),
    )
    private val gyldneHale = JulekalenderTheme(
        "gyldne-hale", SceneKind.INN_CORRIDOR, DoorStyle.ROOM_DOOR, AmbientKind.LANTERN_FLICKER,
        listOf("inn-sign", "key-ring", "copper-kettle", "line-art-hands", "wreath"),
        pal(0x1F2A44, 0x6B4A2E, 0xB8862B, 0xF2C46B, 0xFFF3DC),
    )
    private val asbjorn = JulekalenderTheme(
        "asbjorn", SceneKind.KITCHEN_TABLE, DoorStyle.GINGERBREAD_WINDOW, AmbientKind.STEAM,
        listOf("clove-orange", "wine-glass-ribbon", "knitted-border", "advent-candle", "paper-star"),
        pal(0x3A1E1A, 0x8C2F2B, 0xC9A15A, 0xF5E6C8, 0xFFF8EC),
    )
    private val skjul = JulekalenderTheme(
        "skjul", SceneKind.BARN_CELLAR, DoorStyle.PLANK_DOOR, AmbientKind.BULB_SWAY,
        listOf("hay-bale", "feed-sack", "money-sack", "bare-bulb", "floor-hatch"),
        pal(0x1B1F2A, 0x7A2E22, 0x8A6F3E, 0xE8B04A, 0xF4EFE2),
    )
    private val nissesvingen = JulekalenderTheme(
        "nissesvingen", SceneKind.PETROL_STATION, DoorStyle.LOCKER, AmbientKind.NEON_FLICKER,
        listOf("fuel-pump", "star-road-sign", "stamped-parcel", "jerry-can", "medallion"),
        pal(0x12202B, 0x2E6F6A, 0xD94B3D, 0xF2D14A, 0xF5F5EE),
    )
    private val rampenissen = JulekalenderTheme(
        "rampenissen", SceneKind.PRESENTS_PARLOUR, DoorStyle.GIFT, AmbientKind.BOW_TWITCH,
        listOf("bunting", "peephole", "tiny-chair", "gift-blue", "gift-green"),
        pal(0x13263F, 0x2F7D5B, 0x3B6FB6, 0xE5B84A, 0xFBF4E4),
    )

    /** Default theme for calendars without their own. */
    val SNOW = JulekalenderTheme(
        "sno", SceneKind.SNOW_FOREST, DoorStyle.SNOWY_HATCH, AmbientKind.SNOW,
        listOf("spruce", "star", "lantern", "snowflake"),
        pal(0x0C1210, 0x24332C, 0xF6806C, 0xF4C978, 0xD9E2DD),
    )

    val all: List<JulekalenderTheme> = listOf(
        blafjell, skomakergata, amalie, fantorangen, svingen, manetoppen, julefergaa, theJulekalender,
        julekongen, greveholm, bingen, laaven, snofall, snofall2, stjernestov, teodor, vazelina,
        gyldneHale, asbjorn, skjul, nissesvingen, rampenissen, SNOW,
    )

    private val byTmdb: Map<Int, JulekalenderTheme> = mapOf(
        68969 to blafjell, 20217 to skomakergata, 96329 to amalie, 96336 to fantorangen,
        43049 to svingen, 61817 to manetoppen, 96339 to julefergaa, 15848 to theJulekalender,
        55611 to julekongen, 90202 to greveholm, 136249 to bingen, 16014 to laaven,
        68913 to snofall, 96211 to teodor, 96206 to vazelina, 96209 to gyldneHale,
        239270 to asbjorn, 302904 to skjul, 262697 to nissesvingen, 300750 to rampenissen,
    )

    val knownTmdbIds: Set<Int> = byTmdb.keys

    fun byKey(key: String): JulekalenderTheme = all.firstOrNull { it.key == key } ?: SNOW

    fun forSeries(tmdbId: Int?, title: String, season: Int): JulekalenderTheme {
        if (tmdbId == 68913 && season >= 2) return snofall2
        tmdbId?.let { byTmdb[it] }?.let { return it }
        return if (normalize(title) == "stjernestov") stjernestov else SNOW
    }

    private fun normalize(title: String): String =
        title.trim().lowercase().replace("æ", "ae").replace("ø", "o").replace("å", "a")
}
