package com.happypuppy.windandbroadside.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.windandbroadside.sim.BoardingState
import com.happypuppy.windandbroadside.sim.DeckZone
import com.happypuppy.windandbroadside.sim.Faction
import com.happypuppy.windandbroadside.sim.NavalEngine
import com.happypuppy.windandbroadside.sim.NavalUiLayout
import com.happypuppy.windandbroadside.sim.SailTrim
import com.happypuppy.windandbroadside.sim.SeaTileType
import com.happypuppy.windandbroadside.sim.SimRect
import com.happypuppy.windandbroadside.sim.TacticalBattleState
import com.happypuppy.windandbroadside.sim.TacticalBroadsideSystem
import com.happypuppy.windandbroadside.sim.TacticalShipState
import com.happypuppy.windandbroadside.sim.WindAndSailingPhysics
import com.happypuppy.windandbroadside.sim.WindArcZone
import com.happypuppy.windandbroadside.ui.GameUiPalette
import com.happypuppy.windandbroadside.ui.GameUiPrimitives
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class TacticalAndBoardingRenderer(
    private val sprites: NavalSprites,
) {
    private val layout = GlyphLayout()
    private val scratchText = StringBuilder(96)
    private val windRibbonColor = Color(0.78f, 0.94f, 1.0f, 0.25f)
    private val shoalColor = Color(0.18f, 0.78f, 0.80f, 0.34f)
    private val reefColor = Color(0.95f, 0.44f, 0.36f, 0.42f)
    private val coneReadyColor = Color(0.13f, 0.83f, 0.93f, 0.14f)
    private val coneReloadColor = Color(0.58f, 0.64f, 0.72f, 0.08f)
    private val arcGreen = Color(0.20f, 0.83f, 0.60f, 0.55f)
    private val arcAmber = Color(0.96f, 0.62f, 0.04f, 0.55f)
    private val arcRed = Color(0.98f, 0.44f, 0.52f, 0.65f)
    private val zoneBoxFill = Color(0.043f, 0.063f, 0.125f, 0.42f)
    private val zoneBoxSelected = Color(0.13f, 0.83f, 0.93f, 0.20f)
    private val flashColor = Color(1f, 0.82f, 0.30f, 0.28f)

    // 5 tappable cutaway deck zone bounds in virtual world coordinates (Y-up)
    val boardingZoneRects: Map<DeckZone, SimRect> = NavalUiLayout.boardingZoneRects

    fun renderTactical(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        battle: TacticalBattleState,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        animTime: Float,
        effectiveReducedMotion: Boolean = false,
    ) {
        val map = engine.strategicMap ?: return
        val selectedShip = engine.selectedTacticalPlayerShip()

        // 1. Cover-aspect theater backdrop
        batch.begin()
        drawCover(batch, sprites.backdrop(map.campaign.backdropKey), leftX, bottomY, worldW, worldH)
        batch.end()

        // 2. Wind ribbons, shoal/reef hazards, broadside firing cones, steering wind arc
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if (!effectiveReducedMotion) {
            drawWindRibbons(shapes, map.wind.fromDeg, map.wind.strength, animTime)
        }
        for (obs in battle.obstacles) {
            if (obs.tileType == SeaTileType.SHOAL) {
                shapes.color = shoalColor
                shapes.circle(obs.x, obs.y, obs.radius, 24)
            } else if (obs.tileType == SeaTileType.REEF) {
                shapes.color = reefColor
                shapes.circle(obs.x, obs.y, obs.radius, 24)
            }
        }
        if (selectedShip != null && selectedShip.isAlive) {
            drawTouchVectorWindArc(shapes, selectedShip, map.wind.fromDeg, engine.settings.realisticWind)
            drawBroadsideCones(shapes, selectedShip)
        }
        shapes.end()

        // 3. Wakes, ships, islands, projectiles, and FX bursts
        batch.begin()
        val islandTex = sprites.sprite("island_rock")
        val reefTex = sprites.sprite("reef_shoal")
        for (obs in battle.obstacles) {
            when (obs.tileType) {
                SeaTileType.LAND -> batch.draw(islandTex, obs.x - obs.radius, obs.y - obs.radius, obs.radius * 2f, obs.radius * 2f)
                SeaTileType.REEF -> batch.draw(reefTex, obs.x - obs.radius * 0.8f, obs.y - obs.radius * 0.7f, obs.radius * 1.6f, obs.radius * 1.4f)
                else -> Unit
            }
        }

        val wakeTex = sprites.sprite("ship_wake_foam")
        for (ship in battle.ships) {
            if (!ship.isAlive) continue
            val rot = ship.headingDeg - 90f
            val rad = ship.headingDeg * WindAndSailingPhysics.DEG_TO_RAD
            if (ship.speed > 10f && ship.sailTrim != SailTrim.FURL) {
                val wx = ship.x - cos(rad) * 26f
                val wy = ship.y - sin(rad) * 26f
                batch.setColor(1f, 1f, 1f, 0.65f)
                batch.draw(wakeTex, wx - 16f, wy - 20f, 16f, 20f, 32f, 40f, 1f, 1f, rot, 0, 0, wakeTex.width, wakeTex.height, false, false)
                batch.setColor(1f, 1f, 1f, 1f)
            }
            val tex = sprites.shipTexture(ship.record.shipClass, ship.record.faction, ship.record.isDamagedVisual)
            val drawW = when (ship.record.shipClass) {
                com.happypuppy.windandbroadside.sim.ShipClass.FRIGATE -> 38f
                com.happypuppy.windandbroadside.sim.ShipClass.SHIP_OF_THE_LINE -> 46f
                com.happypuppy.windandbroadside.sim.ShipClass.FLAGSHIP -> 54f
                com.happypuppy.windandbroadside.sim.ShipClass.MERCHANT -> 36f
            }
            val drawH = drawW * (tex.height.toFloat() / max(1, tex.width))
            batch.draw(
                tex,
                ship.x - drawW * 0.5f,
                ship.y - drawH * 0.5f,
                drawW * 0.5f,
                drawH * 0.5f,
                drawW,
                drawH,
                1f,
                1f,
                rot,
                0,
                0,
                tex.width,
                tex.height,
                false,
                false,
            )
        }

        for (proj in battle.projectiles) {
            if (!proj.active) continue
            val pTex = sprites.shotTexture(proj.shotType)
            val sz = 14f
            batch.draw(pTex, proj.x - sz * 0.5f, proj.y - sz * 0.5f, sz, sz)
        }

        for (fx in battle.fxBursts) {
            if (!fx.active) continue
            val fTex = sprites.sprite(fx.kind)
            val alpha = (1f - fx.age / fx.duration).coerceIn(0f, 1f)
            val sz = 28f * fx.scale * (0.7f + 0.5f * (fx.age / fx.duration))
            batch.setColor(1f, 1f, 1f, alpha)
            batch.draw(fTex, fx.x - sz * 0.5f, fx.y - sz * 0.5f, sz, sz)
            batch.setColor(1f, 1f, 1f, 1f)
        }
        batch.end()

        // 4. Diegetic Hull/Sail/Crew micro-bars & selection indicator
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (ship in battle.ships) {
            if (!ship.isAlive) continue
            val barW = 42f
            val bx = ship.x - barW * 0.5f
            val by = ship.y + 30f
            val hullPct = (ship.record.hull / ship.record.maxHullScaled).coerceIn(0f, 1f)
            val sailPct = (ship.record.sails / ship.record.shipClass.maxSails).coerceIn(0f, 1f)
            val crewPct = (ship.record.crew.toFloat() / ship.record.shipClass.maxCrew).coerceIn(0f, 1f)

            shapes.color = GameUiPalette.BG_CANVAS
            shapes.rect(bx - 1f, by - 1f, barW + 2f, 11f)
            shapes.color = if (ship.record.faction == Faction.PLAYER) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
            shapes.rect(bx, by + 6f, barW * hullPct, 3f)
            shapes.color = GameUiPalette.ACCENT_PRIMARY
            shapes.rect(bx, by + 3f, barW * sailPct, 2.5f)
            shapes.color = GameUiPalette.ACCENT_WARN
            shapes.rect(bx, by, barW * crewPct, 2.5f)

            if (ship == selectedShip) {
                shapes.color = GameUiPalette.ACCENT_PRIMARY
                shapes.rectLine(ship.x - 28f, ship.y - 28f, ship.x + 28f, ship.y - 28f, 2f)
                shapes.rectLine(ship.x - 28f, ship.y + 28f, ship.x + 28f, ship.y + 28f, 2f)
                // Target heading rudder ray
                val rad = ship.targetHeadingDeg * WindAndSailingPhysics.DEG_TO_RAD
                shapes.rectLine(ship.x, ship.y, ship.x + cos(rad) * 58f, ship.y + sin(rad) * 58f, 2.2f)
            }
        }
        shapes.end()

        // 5. Status badge text ("IN IRONS!" or "BOARD READY!")
        batch.begin()
        for (ship in battle.ships) {
            if (!ship.isAlive) continue
            if (ship.inIrons) {
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    "IN IRONS!",
                    ship.x,
                    ship.y - 34f,
                    scale = 0.64f,
                    color = GameUiPalette.ACCENT_DANGER,
                )
            }
        }
        if (selectedShip != null && TacticalBroadsideSystem.findGrappleCandidate(battle, selectedShip) != null) {
            GameUiPrimitives.drawCenteredText(
                batch,
                sprites.font,
                layout,
                "GRAPPLE IN RANGE!",
                selectedShip.x,
                selectedShip.y + 52f,
                scale = 0.72f,
                color = GameUiPalette.ACCENT_WARN,
            )
        }
        batch.end()
    }

    fun renderBoarding(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        boarding: BoardingState,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        animTime: Float,
        effectiveReducedMotion: Boolean = false,
        playfieldBottomY: Float = NavalUiLayout.BOTTOM_BAR_H,
        playfieldTopY: Float = NavalUiLayout.WORLD_H - NavalUiLayout.TOP_BAR_H,
    ) {
        // 1. Cutaway wooden galleon backdrop
        batch.begin()
        drawCover(batch, sprites.backdrop("bg_boarding_cutaway_deck"), leftX, bottomY, worldW, worldH)
        batch.end()

        // 2. 5 tappable zone panels + crew strength highlights
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in boarding.zones.indices) {
            val z = boarding.zones[i]
            val r = boardingZoneRects.getValue(z.zone)
            val isSel = z.zone == boarding.selectedZone
            shapes.color = if (isSel) zoneBoxSelected else zoneBoxFill
            shapes.rect(r.x, r.y, r.w, r.h)
            shapes.color = if (isSel) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE
            shapes.rect(r.x, r.y + r.h - 2f, r.w, 2f)
            shapes.rect(r.x, r.y, r.w, 2f)
            shapes.rect(r.x, r.y, 2f, r.h)
            shapes.rect(r.x + r.w - 2f, r.y, 2f, r.h)
        }
        val flashH = (playfieldTopY - playfieldBottomY).coerceAtLeast(0f)
        if (boarding.flashTimer > 0f && !effectiveReducedMotion && flashH > 0f) {
            shapes.color = flashColor
            shapes.rect(leftX, playfieldBottomY, worldW, flashH)
        }
        shapes.end()

        // 3. Sailors & Marines standing inside each cutaway deck zone
        batch.begin()
        val actionBeat = ((animTime * 3.5f).toInt() % 2 == 1) && !effectiveReducedMotion
        val pSailorTex = sprites.sprite(if (actionBeat) "sailor_blue_slash" else "sailor_blue_cutlass")
        val pMarineTex = sprites.sprite(if (actionBeat) "marine_blue_fire" else "marine_blue_musket")
        val eSailorTex = sprites.sprite(if (actionBeat) "sailor_red_slash" else "sailor_red_cutlass")
        val eMarineTex = sprites.sprite(if (actionBeat) "marine_red_fire" else "marine_red_musket")

        for (i in boarding.zones.indices) {
            val z = boarding.zones[i]
            val rect = boardingZoneRects.getValue(z.zone)
            val baseY = rect.y + 18f
            val pIcons = (z.playerSailors / 12).coerceAtLeast(if (z.playerSailors > 0) 1 else 0).coerceAtMost(3)
            val pmIcons = (z.playerMarines / 10).coerceAtLeast(if (z.playerMarines > 0) 1 else 0).coerceAtMost(2)
            var px = rect.x + 12f
            repeat(pIcons) {
                batch.draw(pSailorTex, px, baseY, 44f, 48f)
                px += 30f
            }
            repeat(pmIcons) {
                batch.draw(pMarineTex, px, baseY, 44f, 48f)
                px += 30f
            }

            val eIcons = (z.enemySailors / 12).coerceAtLeast(if (z.enemySailors > 0) 1 else 0).coerceAtMost(3)
            val emIcons = (z.enemyMarines / 10).coerceAtLeast(if (z.enemyMarines > 0) 1 else 0).coerceAtMost(2)
            var ex = rect.x + rect.w - 54f
            repeat(eIcons) {
                batch.draw(eSailorTex, ex, baseY, 44f, 48f)
                ex -= 30f
            }
            repeat(emIcons) {
                batch.draw(eMarineTex, ex, baseY, 44f, 48f)
                ex -= 30f
            }

            GameUiPrimitives.drawFittedCenteredText(
                batch,
                sprites.font,
                layout,
                z.zone.label,
                rect.centerX,
                rect.y + rect.h - 14f,
                scale = 0.64f,
                maxWidth = rect.w - 10f,
                color = if (z.zone == boarding.selectedZone) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_PRIMARY,
            )
            scratchText.setLength(0)
            scratchText.append("Y:").append(z.playerTotal).append(" F:").append(z.enemyTotal)
            GameUiPrimitives.drawFittedCenteredText(
                batch,
                sprites.font,
                layout,
                scratchText,
                rect.centerX,
                rect.y + 10f,
                scale = 0.56f,
                maxWidth = rect.w - 10f,
                color = GameUiPalette.TEXT_SECONDARY,
            )
        }

        // Boarding header & crew progress summary
        scratchText.setLength(0)
        scratchText.append("BOARDING: ")
            .append(boarding.defenderClass.displayName)
            .append(" - ")
            .append(boarding.lastClashText)
        val headerY = (playfieldTopY - 16f).coerceAtLeast(446f)
        val maxHeaderW = minOf(worldW - 24f, NavalUiLayout.WORLD_W - 24f)
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            scratchText,
            480f,
            headerY,
            scale = 0.70f,
            maxWidth = maxHeaderW,
            color = GameUiPalette.ACCENT_WARN,
        )
        batch.end()
    }

    private fun drawCover(
        batch: SpriteBatch,
        tex: com.badlogic.gdx.graphics.Texture,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val scale = max(worldW / tex.width.toFloat(), worldH / tex.height.toFloat())
        val dw = tex.width * scale
        val dh = tex.height * scale
        batch.draw(tex, leftX + (worldW - dw) * 0.5f, bottomY + (worldH - dh) * 0.5f, dw, dh)
    }

    private fun drawWindRibbons(shapes: ShapeRenderer, windFromDeg: Float, strength: Float, animTime: Float) {
        val pushDeg = WindAndSailingPhysics.normalizeDegrees(windFromDeg + 180f)
        val rad = pushDeg * WindAndSailingPhysics.DEG_TO_RAD
        val dx = cos(rad)
        val dy = sin(rad)
        val spd = 48f * strength
        shapes.color = windRibbonColor
        for (i in 0..5) {
            for (j in 0..3) {
                val p = (animTime * spd + (i * 67 + j * 43)) % 180f
                val bx = 90f + i * 155f + dx * (p - 90f) * 0.55f
                val by = 120f + j * 95f + dy * (p - 90f) * 0.55f
                shapes.rectLine(bx - dx * 20f, by - dy * 20f, bx + dx * 20f, by + dy * 20f, 2f)
            }
        }
    }

    private fun drawTouchVectorWindArc(
        shapes: ShapeRenderer,
        ship: TacticalShipState,
        windFromDeg: Float,
        realisticWind: Boolean,
    ) {
        val radius = 58f
        val segments = 36
        val stepDeg = 360f / segments
        for (i in 0 until segments) {
            val a0 = i * stepDeg
            val a1 = a0 + stepDeg
            val mid = a0 + stepDeg * 0.5f
            val theta = WindAndSailingPhysics.angleOffWindDeg(mid, windFromDeg)
            val zone = if (realisticWind) WindAndSailingPhysics.classifyWindArc(theta) else WindArcZone.OPTIMAL_REACH
            shapes.color = when (zone) {
                WindArcZone.IN_IRONS -> arcRed
                WindArcZone.CLOSE_HAULED -> arcAmber
                WindArcZone.OPTIMAL_REACH, WindArcZone.RUNNING -> arcGreen
            }
            val r0 = a0 * WindAndSailingPhysics.DEG_TO_RAD
            val r1 = a1 * WindAndSailingPhysics.DEG_TO_RAD
            shapes.rectLine(
                ship.x + cos(r0) * radius,
                ship.y + sin(r0) * radius,
                ship.x + cos(r1) * radius,
                ship.y + sin(r1) * radius,
                3f,
            )
        }
    }

    private fun drawBroadsideCones(shapes: ShapeRenderer, ship: TacticalShipState) {
        val range = ship.activeShot.optimalRange
        drawSingleCone(shapes, ship, isPort = true, range = range, ready = ship.portReload <= 0f)
        drawSingleCone(shapes, ship, isPort = false, range = range, ready = ship.starboardReload <= 0f)
    }

    private fun drawSingleCone(
        shapes: ShapeRenderer,
        ship: TacticalShipState,
        isPort: Boolean,
        range: Float,
        ready: Boolean,
    ) {
        val centerDeg = WindAndSailingPhysics.normalizeDegrees(ship.headingDeg + if (isPort) 90f else -90f)
        val half = TacticalBroadsideSystem.BROADSIDE_CONE_HALF_DEG
        val segs = 6
        shapes.color = if (ready) coneReadyColor else coneReloadColor
        val step = (half * 2f) / segs
        for (i in 0 until segs) {
            val a0 = (centerDeg - half + i * step) * WindAndSailingPhysics.DEG_TO_RAD
            val a1 = (centerDeg - half + (i + 1) * step) * WindAndSailingPhysics.DEG_TO_RAD
            shapes.triangle(
                ship.x,
                ship.y,
                ship.x + cos(a0) * range,
                ship.y + sin(a0) * range,
                ship.x + cos(a1) * range,
                ship.y + sin(a1) * range,
            )
        }
    }
}
