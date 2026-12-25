package com.happypuppy.windandbroadside.sim

import java.util.ArrayDeque

object SeaCampaignCatalog {
    val CAMPAIGNS: List<CampaignDef> = listOf(
        CampaignDef(
            id = 1,
            title = "Cadet Trials",
            admiral = AdmiralId.THOR_FOOTE,
            backdropKey = "bg_sea_azure",
            theaterName = "Azure Archipelago",
            summary = "Master tacking, avoid in-irons stalls, and capture Thor Foote's flagship.",
            victoryCondition = VictoryCondition.CAPTURE_CROWN_OR_DESTROY_FLEET,
            initialWindFromDeg = 90f,
            initialWindStrength = 0.90f,
            windVariability = 0.15f,
            hasCoastalBatteries = false,
            fogDefault = false,
            merchantIntervalSec = 16f,
            mapSeed = 1001L,
        ),
        CampaignDef(
            id = 2,
            title = "Caribbean Raiders",
            admiral = AdmiralId.BLACKBEARD,
            backdropKey = "bg_sea_caribbean_reef",
            theaterName = "Turquoise Reefs",
            summary = "Screen friendly merchants with agile Frigates through coral reefs.",
            victoryCondition = VictoryCondition.INTERCEPT_CONVOYS_OR_CROWN,
            initialWindFromDeg = 60f,
            initialWindStrength = 1.05f,
            windVariability = 0.35f,
            hasCoastalBatteries = false,
            fogDefault = true,
            merchantIntervalSec = 12f,
            mapSeed = 2002L,
        ),
        CampaignDef(
            id = 3,
            title = "Spanish Armada",
            admiral = AdmiralId.MEDINA_SIDONIA,
            backdropKey = "bg_sea_azure",
            theaterName = "English Channel",
            summary = "Out-sail Medina Sidonia's heavy Ships of the Line from upwind.",
            victoryCondition = VictoryCondition.CAPTURE_CROWN_OR_DESTROY_FLEET,
            initialWindFromDeg = 195f,
            initialWindStrength = 1.15f,
            windVariability = 0.45f,
            hasCoastalBatteries = false,
            fogDefault = false,
            merchantIntervalSec = 14f,
            mapSeed = 3003L,
        ),
        CampaignDef(
            id = 4,
            title = "Quiberon Bay",
            admiral = AdmiralId.MAARTEN_TROMP,
            backdropKey = "bg_sea_storm",
            theaterName = "Rocky Bay",
            summary = "Keep heavy hulls clear of shoals while dueling Tromp in stiff winds.",
            victoryCondition = VictoryCondition.CAPTURE_CROWN_OR_DESTROY_FLEET,
            initialWindFromDeg = 135f,
            initialWindStrength = 1.25f,
            windVariability = 0.55f,
            hasCoastalBatteries = false,
            fogDefault = false,
            merchantIntervalSec = 14f,
            mapSeed = 4004L,
        ),
        CampaignDef(
            id = 5,
            title = "Straits of Mist",
            admiral = AdmiralId.BLACKBEARD,
            backdropKey = "bg_sea_fog_strait",
            theaterName = "Narrow Strait",
            summary = "Scout dense fog lanes with Frigates and ambush raiders with Chain Shot.",
            victoryCondition = VictoryCondition.SINK_OR_CAPTURE_FLAGSHIP,
            initialWindFromDeg = 45f,
            initialWindStrength = 0.95f,
            windVariability = 0.40f,
            hasCoastalBatteries = false,
            fogDefault = true,
            merchantIntervalSec = 13f,
            mapSeed = 5005L,
        ),
        CampaignDef(
            id = 6,
            title = "Commerce Blockade",
            admiral = AdmiralId.MEDINA_SIDONIA,
            backdropKey = "bg_sea_caribbean_reef",
            theaterName = "Twin Harbor Sea",
            summary = "Starve hostile Supply and Repair ports by sinking 0.75x enemy Merchants.",
            victoryCondition = VictoryCondition.INTERCEPT_CONVOYS_OR_CROWN,
            initialWindFromDeg = 110f,
            initialWindStrength = 1.00f,
            windVariability = 0.35f,
            hasCoastalBatteries = false,
            fogDefault = true,
            merchantIntervalSec = 10f,
            mapSeed = 6006L,
        ),
        CampaignDef(
            id = 7,
            title = "Trafalgar",
            admiral = AdmiralId.HORATIO_NELSON,
            backdropKey = "bg_sea_trafalgar_sunset",
            theaterName = "Cape Sunset Sea",
            summary = "Cross the T and break Nelson's double battle line in fleet combat.",
            victoryCondition = VictoryCondition.SINK_OR_CAPTURE_FLAGSHIP,
            initialWindFromDeg = 225f,
            initialWindStrength = 1.10f,
            windVariability = 0.50f,
            hasCoastalBatteries = false,
            fogDefault = false,
            merchantIntervalSec = 15f,
            mapSeed = 7007L,
        ),
        CampaignDef(
            id = 8,
            title = "Crown Island Siege",
            admiral = AdmiralId.JOHN_PAUL_JONES,
            backdropKey = "bg_sea_trafalgar_sunset",
            theaterName = "Fortified Atoll",
            summary = "Storm John Paul Jones's anchorage and seize the Black Crown.",
            victoryCondition = VictoryCondition.CAPTURE_CROWN_OR_DESTROY_FLEET,
            initialWindFromDeg = 310f,
            initialWindStrength = 1.05f,
            windVariability = 0.45f,
            hasCoastalBatteries = true,
            fogDefault = true,
            merchantIntervalSec = 12f,
            mapSeed = 8008L,
        ),
        CampaignDef(
            id = 9,
            title = "Hurricane Passage",
            admiral = AdmiralId.MAARTEN_TROMP,
            backdropKey = "bg_sea_storm",
            theaterName = "Stormy Deep",
            summary = "Tack cleanly through shifting gales and rough seas without breaking up.",
            victoryCondition = VictoryCondition.CAPTURE_CROWN_OR_DESTROY_FLEET,
            initialWindFromDeg = 165f,
            initialWindStrength = 1.35f,
            windVariability = 0.85f,
            hasCoastalBatteries = false,
            fogDefault = true,
            merchantIntervalSec = 13f,
            mapSeed = 9009L,
        ),
        CampaignDef(
            id = 10,
            title = "North Sea Chase",
            admiral = AdmiralId.HORATIO_NELSON,
            backdropKey = "bg_sea_fog_strait",
            theaterName = "Northern Sea",
            summary = "Corner and sink or board Nelson's mighty Flagship dreadnought before port!",
            victoryCondition = VictoryCondition.CATCH_DREADNOUGHT,
            initialWindFromDeg = 25f,
            initialWindStrength = 1.20f,
            windVariability = 0.65f,
            hasCoastalBatteries = true,
            fogDefault = true,
            merchantIntervalSec = 14f,
            mapSeed = 10010L,
        ),
    )

    fun byId(id: Int): CampaignDef = CAMPAIGNS.firstOrNull { it.id == id } ?: CAMPAIGNS.first()

    fun generateCustomCampaign(config: CustomSeaConfig): CampaignDef {
        val backdrop = when {
            config.windVariability > 0.7f -> "bg_sea_storm"
            config.fogOfWar -> "bg_sea_fog_strait"
            config.islandDensity > 0.30f -> "bg_sea_caribbean_reef"
            else -> "bg_sea_azure"
        }
        return CampaignDef(
            id = 99,
            title = "Custom Sea #${config.seed % 10000}",
            admiral = config.admiral,
            backdropKey = backdrop,
            theaterName = "Charted Seed ${config.seed}",
            summary = "Generated theater vs ${config.admiral.displayName}.",
            victoryCondition = VictoryCondition.CAPTURE_CROWN_OR_DESTROY_FLEET,
            initialWindFromDeg = ((config.seed % 360L).toFloat() + 360f) % 360f,
            initialWindStrength = 1.0f,
            windVariability = config.windVariability.coerceIn(0f, 1f),
            hasCoastalBatteries = config.coastalBatteries,
            fogDefault = config.fogOfWar,
            merchantIntervalSec = 13f,
            mapSeed = config.seed,
            isCustom = true,
            customConfig = config.copy(),
        )
    }

    fun buildStrategicMap(campaign: CampaignDef, settings: ShoppeSettings): StrategicMapState {
        val rng = SplitMix64(campaign.mapSeed)
        val rows = StrategicSeaSystem.GRID_ROWS
        val cols = StrategicSeaSystem.GRID_COLS
        val tiles = Array(rows) { Array(cols) { SeaTileType.DEEP_WATER } }

        val islandDensity = campaign.customConfig?.islandDensity ?: when (campaign.id) {
            1 -> 0.08f
            2, 4, 6 -> 0.24f
            5, 8 -> 0.28f
            9 -> 0.14f
            else -> 0.18f
        }

        // Deterministic terrain placement leaving harbor corridors clear
        for (r in 1 until rows - 1) {
            for (c in 3 until cols - 3) {
                val roll = rng.nextFloat()
                tiles[r][c] = when {
                    roll < islandDensity * 0.42f -> SeaTileType.LAND
                    roll < islandDensity * 0.78f -> SeaTileType.SHOAL
                    roll < islandDensity -> SeaTileType.REEF
                    campaign.id == 9 && roll < 0.38f -> SeaTileType.ROUGH_SEA
                    else -> SeaTileType.DEEP_WATER
                }
            }
        }

        // Clear anchor lanes on left/right and central channel so campaigns are always solvable
        for (r in 5..8) {
            for (c in 0 until cols) {
                if (tiles[r][c] == SeaTileType.LAND) {
                    tiles[r][c] = if (c in 10..13 && campaign.id in listOf(2, 4)) SeaTileType.SHOAL else SeaTileType.DEEP_WATER
                }
            }
        }
        // Clear port tiles
        val portCoords = listOf(
            Pair(2, 7),  // White Crown
            Pair(4, 3),  // Player Repair
            Pair(4, 11), // Player Supply
            Pair(cols - 3, 7),  // Black Crown
            Pair(cols - 5, 11), // Enemy Repair
            Pair(cols - 5, 3),  // Enemy Supply
        )
        for ((pc, pr) in portCoords) {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    val rr = (pr + dr).coerceIn(0, rows - 1)
                    val cc = (pc + dc).coerceIn(0, cols - 1)
                    tiles[rr][cc] = SeaTileType.DEEP_WATER
                }
            }
        }

        val ports = mutableListOf(
            PortState(1, "White Crown", PortKind.WHITE_CROWN, Faction.PLAYER, 2, 7, StrategicSeaSystem.tileCenterX(2), StrategicSeaSystem.tileCenterY(7), 120),
            PortState(2, "Portsmouth Yard", PortKind.REPAIR_PORT, Faction.PLAYER, 4, 3, StrategicSeaSystem.tileCenterX(4), StrategicSeaSystem.tileCenterY(3), 100),
            PortState(3, "Plymouth Stores", PortKind.SUPPLY_PORT, Faction.PLAYER, 4, 11, StrategicSeaSystem.tileCenterX(4), StrategicSeaSystem.tileCenterY(11), 100),
            PortState(4, "Black Crown", PortKind.BLACK_CROWN, Faction.ENEMY, cols - 3, 7, StrategicSeaSystem.tileCenterX(cols - 3), StrategicSeaSystem.tileCenterY(7), 120),
            PortState(5, "Fort Bastion", PortKind.REPAIR_PORT, Faction.ENEMY, cols - 5, 11, StrategicSeaSystem.tileCenterX(cols - 5), StrategicSeaSystem.tileCenterY(11), 100),
            PortState(6, "Corsair Depot", PortKind.SUPPLY_PORT, Faction.ENEMY, cols - 5, 3, StrategicSeaSystem.tileCenterX(cols - 5), StrategicSeaSystem.tileCenterY(3), 100),
        )
        if (campaign.hasCoastalBatteries) {
            ports += PortState(7, "Crown Battery", PortKind.COASTAL_BATTERY, Faction.ENEMY, cols - 4, 9, StrategicSeaSystem.tileCenterX(cols - 4), StrategicSeaSystem.tileCenterY(9), 100)
        }

        var nextId = 10
        fun ship(name: String, sc: ShipClass, faction: Faction, scale: Float = 1f, dread: Boolean = false): ShipRecord =
            ShipRecord(
                id = nextId++,
                name = name,
                shipClass = sc,
                faction = faction,
                hullScale = scale,
                isDreadnought = dread,
            )

        val playerMain = SquadronState(
            id = 1,
            faction = Faction.PLAYER,
            x = StrategicSeaSystem.tileCenterX(3),
            y = StrategicSeaSystem.tileCenterY(7),
            headingDeg = 0f,
            ships = when (campaign.id) {
                1 -> mutableListOf(ship("HMS Swift", ShipClass.FRIGATE, Faction.PLAYER), ship("HMS Vanguard", ShipClass.FLAGSHIP, Faction.PLAYER))
                2, 5 -> mutableListOf(ship("HMS Lynx", ShipClass.FRIGATE, Faction.PLAYER), ship("HMS Triton", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER))
                else -> mutableListOf(
                    ship("HMS Sovereign", ShipClass.FLAGSHIP, Faction.PLAYER),
                    ship("HMS Valiant", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER),
                    ship("HMS Diana", ShipClass.FRIGATE, Faction.PLAYER),
                )
            },
        )
        val playerScout = SquadronState(
            id = 2,
            faction = Faction.PLAYER,
            x = StrategicSeaSystem.tileCenterX(5),
            y = StrategicSeaSystem.tileCenterY(10),
            headingDeg = 15f,
            ships = mutableListOf(ship("HMS Active", ShipClass.FRIGATE, Faction.PLAYER)),
        )

        val enemyMain = SquadronState(
            id = 3,
            faction = Faction.ENEMY,
            x = StrategicSeaSystem.tileCenterX(cols - 4),
            y = StrategicSeaSystem.tileCenterY(7),
            headingDeg = 180f,
            ships = when (campaign.id) {
                1 -> mutableListOf(ship("Corsair Fury", ShipClass.FRIGATE, Faction.ENEMY))
                2, 5 -> mutableListOf(ship("Queen Anne", ShipClass.FLAGSHIP, Faction.ENEMY), ship("Sea Adder", ShipClass.FRIGATE, Faction.ENEMY))
                10 -> mutableListOf(ship("Iron Bismarck", ShipClass.FLAGSHIP, Faction.ENEMY, scale = 1.45f, dread = true), ship("Nordic Wolf", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY))
                else -> mutableListOf(
                    ship("${campaign.admiral.displayName} Flag", ShipClass.FLAGSHIP, Faction.ENEMY),
                    ship("San Mateo", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY),
                    ship("Vengeance", ShipClass.FRIGATE, Faction.ENEMY),
                )
            },
        )
        val enemyRaider = SquadronState(
            id = 4,
            faction = Faction.ENEMY,
            x = StrategicSeaSystem.tileCenterX(cols - 6),
            y = StrategicSeaSystem.tileCenterY(4),
            headingDeg = 175f,
            ships = if (campaign.id == 1) {
                mutableListOf(ship("Sea Imp", ShipClass.FRIGATE, Faction.ENEMY))
            } else {
                mutableListOf(
                    ship("Galleon Bravo", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY),
                    ship("Cutlass", ShipClass.FRIGATE, Faction.ENEMY),
                )
            },
        )

        val map = StrategicMapState(
            campaign = campaign,
            tiles = tiles,
            fogVisible = Array(rows) { BooleanArray(cols) },
            fogExplored = Array(rows) { BooleanArray(cols) },
            squadrons = mutableListOf(playerMain, playerScout, enemyMain, enemyRaider),
            ports = ports,
            wind = WindState(fromDeg = campaign.initialWindFromDeg, strength = campaign.initialWindStrength),
            selectedSquadronId = playerMain.id,
            nextId = nextId + 20,
        )
        val effectiveFog = if (campaign.isCustom && campaign.customConfig != null) {
            campaign.customConfig.fogOfWar
        } else {
            settings.fogOfWar
        }
        StrategicSeaSystem.updateFogOfWar(map, effectiveFog)
        return map
    }

    /**
     * Verifies via BFS that a navigable non-LAND path exists between two grid coordinates.
     */
    fun hasNavigableWaterPath(
        tiles: Array<Array<SeaTileType>>,
        startCol: Int,
        startRow: Int,
        endCol: Int,
        endRow: Int,
    ): Boolean {
        val rows = tiles.size
        val cols = tiles[0].size
        val visited = Array(rows) { BooleanArray(cols) }
        val q = ArrayDeque<Pair<Int, Int>>()
        q.add(Pair(startRow, startCol))
        visited[startRow][startCol] = true
        val dirs = arrayOf(Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1))
        while (q.isNotEmpty()) {
            val (r, c) = q.removeFirst()
            if (r == endRow && c == endCol) return true
            for ((dr, dc) in dirs) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until rows && nc in 0 until cols && !visited[nr][nc] && tiles[nr][nc] != SeaTileType.LAND) {
                    visited[nr][nc] = true
                    q.add(Pair(nr, nc))
                }
            }
        }
        return false
    }
}
