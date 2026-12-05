package com.happypuppy.windandbroadside.sim

import kotlin.math.pow

/**
 * Pure-Kotlin versioned key=value save codec (corruption-safe) and WCAG 2.1 contrast helper.
 */
object NavalSaveCodec {
    private const val FORMAT_VERSION = 1

    fun encode(data: NavalSaveData): String {
        val starsStr = data.campaignStars.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value.coerceIn(0, 3)}" }
        val s = data.settings
        return buildString {
            append("v=").append(FORMAT_VERSION).append(';')
            append("unlocked=").append(data.unlockedCampaign.coerceIn(1, 10)).append(';')
            append("stars=").append(starsStr).append(';')
            append("captured=").append(data.totalCapturedShips.coerceAtLeast(0)).append(';')
            append("victories=").append(data.totalVictories.coerceAtLeast(0)).append(';')
            append("music=").append(s.musicEnabled).append(';')
            append("sfx=").append(s.sfxEnabled).append(';')
            append("amb=").append(s.ambienceEnabled).append(';')
            append("hap=").append(s.hapticsEnabled).append(';')
            append("rule=").append(s.ruleset.name).append(';')
            append("wind=").append(s.realisticWind).append(';')
            append("sup=").append(s.supplyMode.name).append(';')
            append("fog=").append(s.fogOfWar).append(';')
            append("can=").append(s.cannonMode.name).append(';')
            append("bat=").append(s.coastalBatteriesEnabled).append(';')
            append("autop=").append(s.autoPauseOnEncounter).append(';')
            append("rm=").append(s.reducedMotion)
        }
    }

    fun decode(raw: String?): NavalSaveData {
        if (raw.isNullOrBlank()) return NavalSaveData()
        return try {
            val map = mutableMapOf<String, String>()
            for (token in raw.split(';')) {
                val idx = token.indexOf('=')
                if (idx > 0 && idx < token.length - 1) {
                    map[token.substring(0, idx).trim()] = token.substring(idx + 1).trim()
                }
            }
            val stars = mutableMapOf<Int, Int>()
            val starsRaw = map["stars"].orEmpty()
            if (starsRaw.isNotEmpty()) {
                for (entry in starsRaw.split(',')) {
                    val parts = entry.split(':')
                    if (parts.size == 2) {
                        val cid = parts[0].toIntOrNull()
                        val st = parts[1].toIntOrNull()
                        if (cid != null && st != null && cid in 1..20) {
                            stars[cid] = st.coerceIn(0, 3)
                        }
                    }
                }
            }
            val settings = ShoppeSettings(
                musicEnabled = map["music"]?.toBooleanStrictOrNull() ?: true,
                sfxEnabled = map["sfx"]?.toBooleanStrictOrNull() ?: true,
                ambienceEnabled = map["amb"]?.toBooleanStrictOrNull() ?: true,
                hapticsEnabled = map["hap"]?.toBooleanStrictOrNull() ?: true,
                ruleset = parseEnum(map["rule"], Ruleset.ADMIRAL_16BIT),
                realisticWind = map["wind"]?.toBooleanStrictOrNull() ?: true,
                supplyMode = parseEnum(map["sup"], SupplyMode.REALISTIC),
                fogOfWar = map["fog"]?.toBooleanStrictOrNull() ?: true,
                cannonMode = parseEnum(map["can"], CannonMode.MANUAL_LEAD),
                coastalBatteriesEnabled = map["bat"]?.toBooleanStrictOrNull() ?: false,
                autoPauseOnEncounter = map["autop"]?.toBooleanStrictOrNull() ?: true,
                reducedMotion = map["rm"]?.toBooleanStrictOrNull() ?: false,
            )
            NavalSaveData(
                unlockedCampaign = (map["unlocked"]?.toIntOrNull() ?: 1).coerceIn(1, 10),
                campaignStars = stars,
                totalCapturedShips = (map["captured"]?.toIntOrNull() ?: 0).coerceAtLeast(0),
                totalVictories = (map["victories"]?.toIntOrNull() ?: 0).coerceAtLeast(0),
                settings = settings,
            )
        } catch (_: Exception) {
            NavalSaveData()
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            fallback
        }
    }

    fun contrastRatioHex(fgHex: String, bgHex: String): Double {
        val l1 = relativeLuminance(fgHex)
        val l2 = relativeLuminance(bgHex)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun relativeLuminance(hex: String): Double {
        val clean = hex.removePrefix("#")
        val r = clean.substring(0, 2).toInt(16) / 255.0
        val g = clean.substring(2, 4).toInt(16) / 255.0
        val b = clean.substring(4, 6).toInt(16) / 255.0
        fun lin(c: Double): Double = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }
}
