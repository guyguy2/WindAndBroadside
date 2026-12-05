package com.happypuppy.windandbroadside.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.Texture.TextureFilter
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.happypuppy.windandbroadside.sim.AdmiralId
import com.happypuppy.windandbroadside.sim.Faction
import com.happypuppy.windandbroadside.sim.PortKind
import com.happypuppy.windandbroadside.sim.ShipClass
import com.happypuppy.windandbroadside.sim.ShotType

class NavalSprites {
    private val textures = mutableMapOf<String, Texture>()
    val font: BitmapFont = BitmapFont(Gdx.files.internal("fonts/arcade_ui.fnt")).apply {
        region.texture.setFilter(TextureFilter.Linear, TextureFilter.Linear)
    }
    val happyPuppyLogo: Texture = Texture(Gdx.files.internal("images/happy_puppy_logo.png")).apply {
        setFilter(TextureFilter.Linear, TextureFilter.Linear)
    }

    private fun loadSprite(key: String): Texture =
        textures.getOrPut(key) {
            Texture(Gdx.files.internal("sprites/$key.png")).apply {
                setFilter(TextureFilter.Linear, TextureFilter.Linear)
            }
        }

    init {
        val allKeys = listOf(
            // 6 Backdrops
            "bg_sea_azure",
            "bg_sea_storm",
            "bg_sea_trafalgar_sunset",
            "bg_sea_caribbean_reef",
            "bg_sea_fog_strait",
            "bg_boarding_cutaway_deck",
            // 10 Strategic Chart Icons & Ports
            "port_repair_blue",
            "port_repair_red",
            "port_supply_blue",
            "port_supply_red",
            "crown_white",
            "crown_black",
            "coastal_battery",
            "island_rock",
            "reef_shoal",
            "wind_cherub_compass",
            // 14 Top-Down Warships & Merchant
            "ship_frigate_blue",
            "ship_frigate_blue_damaged",
            "ship_frigate_red",
            "ship_frigate_red_damaged",
            "ship_line_blue",
            "ship_line_blue_damaged",
            "ship_line_red",
            "ship_line_red_damaged",
            "ship_flagship_blue",
            "ship_flagship_blue_damaged",
            "ship_flagship_red",
            "ship_flagship_red_damaged",
            "ship_merchant_white",
            "ship_wake_foam",
            // 8 Cutaway Boarding Crew
            "sailor_blue_cutlass",
            "sailor_blue_slash",
            "sailor_red_cutlass",
            "sailor_red_slash",
            "marine_blue_musket",
            "marine_blue_fire",
            "marine_red_musket",
            "marine_red_fire",
            // 6 Naval FX
            "fx_cannonball",
            "fx_chain_shot",
            "fx_grape_scatter",
            "fx_water_plume",
            "fx_cannon_smoke",
            "fx_grapple_hook",
            // 6 Admiral Portraits
            "admiral_thor_foote",
            "admiral_medina",
            "admiral_blackbeard",
            "admiral_tromp",
            "admiral_jpjones",
            "admiral_nelson",
        )
        for (k in allKeys) {
            loadSprite(k)
        }
    }

    fun backdrop(key: String): Texture = textures[key] ?: textures.getValue("bg_sea_azure")

    fun sprite(key: String): Texture = textures[key] ?: textures.getValue("ship_frigate_blue")

    fun shipTexture(shipClass: ShipClass, faction: Faction, damaged: Boolean): Texture {
        if (shipClass == ShipClass.MERCHANT) return sprite("ship_merchant_white")
        val cls = when (shipClass) {
            ShipClass.FRIGATE -> "frigate"
            ShipClass.SHIP_OF_THE_LINE -> "line"
            ShipClass.FLAGSHIP -> "flagship"
            ShipClass.MERCHANT -> "frigate"
        }
        val side = if (faction == Faction.PLAYER) "blue" else "red"
        val suffix = if (damaged) "_damaged" else ""
        return sprite("ship_${cls}_${side}$suffix")
    }

    fun portTexture(kind: PortKind, owner: Faction): Texture {
        val side = if (owner == Faction.PLAYER) "blue" else "red"
        return when (kind) {
            PortKind.REPAIR_PORT -> sprite("port_repair_$side")
            PortKind.SUPPLY_PORT -> sprite("port_supply_$side")
            PortKind.WHITE_CROWN -> sprite("crown_white")
            PortKind.BLACK_CROWN -> sprite("crown_black")
            PortKind.COASTAL_BATTERY -> sprite("coastal_battery")
        }
    }

    fun shotTexture(shot: ShotType): Texture = when (shot) {
        ShotType.ROUND_SHOT -> sprite("fx_cannonball")
        ShotType.CHAIN_SHOT -> sprite("fx_chain_shot")
        ShotType.GRAPE_SHOT -> sprite("fx_grape_scatter")
    }

    fun admiralPortrait(admiral: AdmiralId): Texture = sprite(admiral.portraitKey)

    fun dispose() {
        font.dispose()
        happyPuppyLogo.dispose()
        for (tex in textures.values) {
            tex.dispose()
        }
        textures.clear()
    }
}
