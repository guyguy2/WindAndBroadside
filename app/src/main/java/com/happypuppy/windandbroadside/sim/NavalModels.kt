package com.happypuppy.windandbroadside.sim

data class SimRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= x + w && py >= y && py <= y + h

    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f
}

data class SimVec2(
    var x: Float = 0f,
    var y: Float = 0f,
)

/**
 * Deterministic 64-bit SplitMix64 PRNG for wind shifts, dispersion, boarding, and sea generation.
 */
class SplitMix64(initialSeed: Long) {
    private var state: Long = if (initialSeed == 0L) 0x9E3779B97F4A7C15UL.toLong() else initialSeed

    fun nextLong(): Long {
        state += 0x9E3779B97F4A7C15UL.toLong()
        var z = state
        z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
        z = (z xor (z ushr 27)) * 0x94D049BB133111EBUL.toLong()
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float {
        val bits = (nextLong() ushr 40) and 0xFFFFFFL
        return bits.toFloat() / 16777216f
    }

    fun nextRange(min: Float, max: Float): Float = min + (max - min) * nextFloat()

    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        return ((nextLong() ushr 1) % bound.toLong()).toInt()
    }
}

enum class Faction {
    PLAYER,
    ENEMY,
}

enum class ShipClass(
    val displayName: String,
    val shortCode: String,
    val maxSpeed: Float,
    val maxHull: Float,
    val maxSails: Float,
    val maxCrew: Int,
    val broadsideGuns: Int,
    val sightTiles: Int,
    val draftFactor: Float,
    val maxAmmo: Int,
    val reloadSeconds: Float,
    val turnRateDegPerSec: Float,
) {
    FRIGATE(
        displayName = "Frigate",
        shortCode = "FRG",
        maxSpeed = 100f,
        maxHull = 100f,
        maxSails = 90f,
        maxCrew = 65,
        broadsideGuns = 16,
        sightTiles = 6,
        draftFactor = 0.35f,
        maxAmmo = 48,
        reloadSeconds = 4.2f,
        turnRateDegPerSec = 68f,
    ),
    SHIP_OF_THE_LINE(
        displayName = "Ship of the Line",
        shortCode = "SOL",
        maxSpeed = 68f,
        maxHull = 220f,
        maxSails = 130f,
        maxCrew = 135,
        broadsideGuns = 36,
        sightTiles = 4,
        draftFactor = 1.00f,
        maxAmmo = 72,
        reloadSeconds = 5.4f,
        turnRateDegPerSec = 44f,
    ),
    FLAGSHIP(
        displayName = "Flagship",
        shortCode = "FLG",
        maxSpeed = 60f,
        maxHull = 280f,
        maxSails = 150f,
        maxCrew = 170,
        broadsideGuns = 44,
        sightTiles = 5,
        draftFactor = 1.25f,
        maxAmmo = 90,
        reloadSeconds = 5.8f,
        turnRateDegPerSec = 38f,
    ),
    MERCHANT(
        displayName = "Merchant",
        shortCode = "MRC",
        maxSpeed = 75f, // Strictly 0.75x undamaged Frigate speed (100f * 0.75 = 75f)
        maxHull = 60f,
        maxSails = 70f,
        maxCrew = 20,
        broadsideGuns = 0,
        sightTiles = 3,
        draftFactor = 0.50f,
        maxAmmo = 0,
        reloadSeconds = 99f,
        turnRateDegPerSec = 50f,
    ),
}

enum class SailTrim(
    val label: String,
    val speedFactor: Float,
    val turnMultiplier: Float,
    val sailHitboxFactor: Float,
) {
    FURL("FURL", 0f, 1.45f, 0.35f),
    BATTLE("BATTLE", 0.70f, 1.15f, 0.72f),
    FULL("FULL", 1.00f, 0.85f, 1.00f),
}

enum class ShotType(
    val label: String,
    val hullMult: Float,
    val sailMult: Float,
    val crewMult: Float,
    val optimalRange: Float,
) {
    ROUND_SHOT("ROUND", 1.00f, 0.30f, 0.25f, 270f),
    CHAIN_SHOT("CHAIN", 0.25f, 1.50f, 0.20f, 210f),
    GRAPE_SHOT("GRAPE", 0.15f, 0.25f, 1.65f, 125f),
}

enum class SquadronOrder(val label: String) {
    LINE_AHEAD("LINE"),
    LINE_ABREAST("ABREAST"),
    INTERCEPT("INTERCEPT"),
    ESCORT("ESCORT"),
}

enum class Ruleset(val label: String) {
    ADMIRAL_16BIT("Admiral 16-Bit"),
    CLASSIC_1987("Classic 1987"),
}

enum class SupplyMode(val label: String) {
    REALISTIC("Merchant-Fed"),
    UNLIMITED("Unlimited"),
}

enum class CannonMode(val label: String) {
    MANUAL_LEAD("Manual Lead"),
    AUTO_FIRE("Auto-Fire"),
}

enum class SeaTileType {
    DEEP_WATER,
    SHOAL,
    REEF,
    LAND,
    ROUGH_SEA,
}

enum class PortKind {
    REPAIR_PORT,
    SUPPLY_PORT,
    WHITE_CROWN,
    BLACK_CROWN,
    COASTAL_BATTERY,
}

enum class AdmiralId(
    val displayName: String,
    val title: String,
    val difficulty: Int,
    val portraitKey: String,
    val tacticalBio: String,
) {
    THOR_FOOTE(
        displayName = "Thor Foote",
        title = "Wildcard Corsair",
        difficulty = 1,
        portraitKey = "admiral_thor_foote",
        tacticalBio = "Charges recklessly without wind discipline and retreats suddenly.",
    ),
    MEDINA_SIDONIA(
        displayName = "Medina Sidonia",
        title = "Armada Grandee",
        difficulty = 2,
        portraitKey = "admiral_medina",
        tacticalBio = "Keeps heavy Ships of the Line tightly grouped around Crowns.",
    ),
    BLACKBEARD(
        displayName = "Blackbeard",
        title = "Pirate Captain",
        difficulty = 3,
        portraitKey = "admiral_blackbeard",
        tacticalBio = "Hunts Merchant convoys and disables sails for close boarding.",
    ),
    MAARTEN_TROMP(
        displayName = "Maarten Tromp",
        title = "Dutch Tactician",
        difficulty = 4,
        portraitKey = "admiral_tromp",
        tacticalBio = "Tacks sharply to hold the upwind gauge and coordinate broadsides.",
    ),
    JOHN_PAUL_JONES(
        displayName = "John Paul Jones",
        title = "Continental Captain",
        difficulty = 5,
        portraitKey = "admiral_jpjones",
        tacticalBio = "Relentless close-quarters duelist pressing to board prizes.",
    ),
    HORATIO_NELSON(
        displayName = "Horatio Nelson",
        title = "Lord Admiral",
        difficulty = 6,
        portraitKey = "admiral_nelson",
        tacticalBio = "Splits lines, seizes the weather gauge, and rakes enemy bows.",
    ),
}

enum class DeckZone(val label: String, val index: Int) {
    RAILING("RAILING", 0),
    MAIN_DECK("MAIN DECK", 1),
    QUARTERDECK("QUARTERDECK", 2),
    POOP_DECK("POOP DECK", 3),
    RIGGING("RIGGING", 4),
}

enum class BoardingUnitType {
    SAILOR,
    MARINE,
}

enum class BoardingStance(val label: String) {
    CHARGE("CHARGE"),
    HOLD("HOLD"),
    VOLLEY("VOLLEY"),
    RETREAT("RETREAT"),
}

enum class WindArcZone(val label: String) {
    IN_IRONS("IN IRONS"),
    CLOSE_HAULED("CLOSE-HAULED"),
    OPTIMAL_REACH("OPTIMAL"),
    RUNNING("RUNNING"),
}

enum class GamePhase {
    INTRO,
    READY,
    CAMPAIGN_SELECT,
    CUSTOM_GENERATOR,
    STRATEGIC_CHART,
    TACTICAL_SEA,
    DECK_BOARDING,
    PAUSED,
    VICTORY,
    DEFEAT,
}

enum class VictoryCondition {
    CAPTURE_CROWN_OR_DESTROY_FLEET,
    SINK_OR_CAPTURE_FLAGSHIP,
    INTERCEPT_CONVOYS_OR_CROWN,
    CATCH_DREADNOUGHT,
}

data class WindState(
    var fromDeg: Float = 90f, // Direction wind blows FROM (0=East, 90=North, 180=West, 270=South in Y-up)
    var strength: Float = 1.0f, // 0.55..1.45
    var shiftTimer: Float = 14f,
)

data class ShipRecord(
    val id: Int,
    var name: String,
    val shipClass: ShipClass,
    var faction: Faction,
    var hull: Float = shipClass.maxHull,
    var sails: Float = shipClass.maxSails,
    var crew: Int = shipClass.maxCrew,
    var ammo: Int = shipClass.maxAmmo,
    val hullScale: Float = 1.0f,
    val isDreadnought: Boolean = false,
) {
    val maxHullScaled: Float get() = shipClass.maxHull * hullScale
    val isAlive: Boolean get() = hull > 0f && crew > 0
    val isDamagedVisual: Boolean get() = hull < maxHullScaled * 0.5f || sails < shipClass.maxSails * 0.5f
}

data class SquadronState(
    val id: Int,
    var faction: Faction,
    var x: Float,
    var y: Float,
    var headingDeg: Float = 0f,
    var waypointX: Float? = null,
    var waypointY: Float? = null,
    val ships: MutableList<ShipRecord> = mutableListOf(),
    var order: SquadronOrder = SquadronOrder.LINE_AHEAD,
    var aiRoleTimer: Float = 0f,
    var aiRetreating: Boolean = false,
) {
    val isAlive: Boolean get() = ships.any { it.isAlive }
    val leadShip: ShipRecord? get() = ships.firstOrNull { it.isAlive }
    val hasFlagship: Boolean get() = ships.any { it.isAlive && it.shipClass == ShipClass.FLAGSHIP }
}

data class MerchantShipState(
    val id: Int,
    val faction: Faction,
    var x: Float,
    var y: Float,
    var headingDeg: Float,
    val targetPortId: Int,
    var hull: Float = ShipClass.MERCHANT.maxHull,
    var alive: Boolean = true,
)

data class PortState(
    val id: Int,
    val name: String,
    var kind: PortKind,
    var owner: Faction,
    val tileCol: Int,
    val tileRow: Int,
    val x: Float,
    val y: Float,
    var stock: Int = 100,
    var fireCooldown: Float = 0f,
)

data class TacticalShipState(
    val record: ShipRecord,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var headingDeg: Float = 0f,
    var targetHeadingDeg: Float = 0f,
    var sailTrim: SailTrim = SailTrim.BATTLE,
    var activeShot: ShotType = ShotType.ROUND_SHOT,
    var portReload: Float = 0f,
    var starboardReload: Float = 0f,
    var inIrons: Boolean = false,
    var inIronsTime: Float = 0f,
    var wakeTimer: Float = 0f,
    var retreating: Boolean = false,
    var isPlayerDirectHelm: Boolean = false,
) {
    val speed: Float get() = kotlin.math.sqrt(vx * vx + vy * vy)
    val isAlive: Boolean get() = record.isAlive && !retreating
}

data class ProjectileState(
    var active: Boolean = false,
    var faction: Faction = Faction.PLAYER,
    var shotType: ShotType = ShotType.ROUND_SHOT,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var life: Float = 0f,
    var damage: Float = 0f,
    var isRakingEligible: Boolean = false,
    var manualLeadBonus: Boolean = false,
)

data class FxBurstState(
    var active: Boolean = false,
    var kind: String = "fx_cannon_smoke",
    var x: Float = 0f,
    var y: Float = 0f,
    var age: Float = 0f,
    var duration: Float = 0.55f,
    var scale: Float = 1f,
)

data class TacticalObstacle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val tileType: SeaTileType,
)

data class TacticalBattleState(
    val playerSquadronId: Int,
    val enemySquadronId: Int,
    val ships: MutableList<TacticalShipState> = mutableListOf(),
    val projectiles: MutableList<ProjectileState> = mutableListOf(),
    val fxBursts: MutableList<FxBurstState> = mutableListOf(),
    val obstacles: MutableList<TacticalObstacle> = mutableListOf(),
    var selectedPlayerShipIndex: Int = 0,
    var aiWingmanHelmEnabled: Boolean = true,
    var elapsedSeconds: Float = 0f,
    var shotsFired: Int = 0,
    var hitsLanded: Int = 0,
    var boardingAttemptCooldown: Float = 0f,
    var grappleApproachActive: Boolean = false,
)

data class BoardingZoneState(
    val zone: DeckZone,
    var playerSailors: Int = 0,
    var playerMarines: Int = 0,
    var enemySailors: Int = 0,
    var enemyMarines: Int = 0,
) {
    val playerTotal: Int get() = playerSailors + playerMarines
    val enemyTotal: Int get() = enemySailors + enemyMarines
}

data class BoardingState(
    val attackerShipId: Int,
    val defenderShipId: Int,
    val defenderClass: ShipClass,
    val zones: MutableList<BoardingZoneState> = mutableListOf(),
    var selectedZone: DeckZone = DeckZone.MAIN_DECK,
    var playerStance: BoardingStance = BoardingStance.CHARGE,
    var enemyStance: BoardingStance = BoardingStance.HOLD,
    var skirmishTimer: Float = 0f,
    var lastClashText: String = "Grapples fast! Command your crew!",
    var flashTimer: Float = 0f,
    var finished: Boolean = false,
    var captured: Boolean = false,
    var repelled: Boolean = false,
) {
    val totalPlayerCrew: Int get() = zones.sumOf { it.playerTotal }
    val totalEnemyCrew: Int get() = zones.sumOf { it.enemyTotal }
    val canQuickResolve: Boolean get() = !finished && totalEnemyCrew > 0 && totalPlayerCrew >= totalEnemyCrew * 2
}

data class StrategicMapState(
    val campaign: CampaignDef,
    val tiles: Array<Array<SeaTileType>>,
    val fogVisible: Array<BooleanArray>,
    val fogExplored: Array<BooleanArray>,
    val squadrons: MutableList<SquadronState> = mutableListOf(),
    val ports: MutableList<PortState> = mutableListOf(),
    val merchants: MutableList<MerchantShipState> = mutableListOf(),
    var wind: WindState = WindState(),
    var selectedSquadronId: Int? = null,
    var merchantSpawnTimer: Float = 4f,
    var elapsedSeconds: Float = 0f,
    var merchantsIntercepted: Int = 0,
    var shipsCaptured: Int = 0,
    var shipsLost: Int = 0,
    var enemyShipsSunkOrCaptured: Int = 0,
    var nextId: Int = 100,
)

data class ShoppeSettings(
    var musicEnabled: Boolean = true,
    var sfxEnabled: Boolean = true,
    var ambienceEnabled: Boolean = true,
    var hapticsEnabled: Boolean = true,
    var ruleset: Ruleset = Ruleset.ADMIRAL_16BIT,
    var realisticWind: Boolean = true,
    var supplyMode: SupplyMode = SupplyMode.REALISTIC,
    var fogOfWar: Boolean = true,
    var cannonMode: CannonMode = CannonMode.MANUAL_LEAD,
    var coastalBatteriesEnabled: Boolean = false,
    var autoPauseOnEncounter: Boolean = true,
    var reducedMotion: Boolean = false,
)

data class CustomSeaConfig(
    var seed: Long = 1781L,
    var admiral: AdmiralId = AdmiralId.MAARTEN_TROMP,
    var islandDensity: Float = 0.20f,
    var windVariability: Float = 0.50f,
    var supplyMode: SupplyMode = SupplyMode.REALISTIC,
    var fogOfWar: Boolean = true,
    var coastalBatteries: Boolean = false,
)

data class CampaignDef(
    val id: Int,
    val title: String,
    val admiral: AdmiralId,
    val backdropKey: String,
    val theaterName: String,
    val summary: String,
    val victoryCondition: VictoryCondition,
    val initialWindFromDeg: Float,
    val initialWindStrength: Float,
    val windVariability: Float,
    val hasCoastalBatteries: Boolean,
    val fogDefault: Boolean,
    val merchantIntervalSec: Float,
    val mapSeed: Long,
    val isCustom: Boolean = false,
    val customConfig: CustomSeaConfig? = null,
)

data class NavalSaveData(
    val unlockedCampaign: Int = 1,
    val campaignStars: Map<Int, Int> = emptyMap(),
    val totalCapturedShips: Int = 0,
    val totalVictories: Int = 0,
    val settings: ShoppeSettings = ShoppeSettings(),
)

sealed interface NavalEvent {
    data class PlaySfx(val name: String, val intensity: Float = 1f) : NavalEvent
    data class HapticPulse(val millis: Int) : NavalEvent
    data class CameraShake(val trauma: Float) : NavalEvent
    data class BannerMessage(val text: String, val isWarning: Boolean = false) : NavalEvent
    data class PhaseChanged(val newPhase: GamePhase) : NavalEvent
}
