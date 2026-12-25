package com.happypuppy.windandbroadside.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.windandbroadside.sim.Faction
import com.happypuppy.windandbroadside.sim.NavalEngine
import com.happypuppy.windandbroadside.sim.PortKind
import com.happypuppy.windandbroadside.sim.SeaTileType
import com.happypuppy.windandbroadside.sim.ShoppeSettings
import com.happypuppy.windandbroadside.sim.StrategicMapState
import com.happypuppy.windandbroadside.sim.StrategicSeaSystem
import com.happypuppy.windandbroadside.sim.WindAndSailingPhysics
import com.happypuppy.windandbroadside.ui.GameUiPalette
import com.happypuppy.windandbroadside.ui.GameUiPrimitives
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class StrategicChartRenderer(
    private val sprites: NavalSprites,
) {
    private val layout = GlyphLayout()
    private val scratchColor = Color()
    private val scratchText = StringBuilder(16)
    private val shoalTint = Color(0.20f, 0.78f, 0.80f, 0.28f)
    private val reefTint = Color(0.95f, 0.44f, 0.36f, 0.34f)
    private val roughTint = Color(0.45f, 0.68f, 0.88f, 0.22f)
    private val fogUnexploredTint = Color(0.03f, 0.05f, 0.11f, 0.86f)
    private val fogShroudTint = Color(0.04f, 0.07f, 0.14f, 0.50f)
    private val windRibbonColor = Color(0.76f, 0.92f, 1.0f, 0.24f)
    private val safeRouteColor = Color(0.13f, 0.83f, 0.93f, 0.85f)
    private val hazardRouteColor = Color(0.96f, 0.62f, 0.04f, 0.92f)

    fun renderCoverBackdrop(
        batch: SpriteBatch,
        tex: Texture,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        tintAlpha: Float = 1f,
    ) {
        val scale = max(worldW / tex.width.toFloat(), worldH / tex.height.toFloat())
        val drawW = tex.width * scale
        val drawH = tex.height * scale
        batch.setColor(0.94f, 0.96f, 1.0f, tintAlpha)
        batch.draw(tex, leftX + (worldW - drawW) * 0.5f, bottomY + (worldH - drawH) * 0.5f, drawW, drawH)
        batch.setColor(1f, 1f, 1f, 1f)
    }

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        map: StrategicMapState,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        animTime: Float,
        effectiveReducedMotion: Boolean = false,
    ) {
        val activeSettings = engine.effectiveSettings(map)

        // 1. Cover-aspect backdrop
        batch.begin()
        renderCoverBackdrop(batch, sprites.backdrop(map.campaign.backdropKey), leftX, bottomY, worldW, worldH)
        batch.end()

        // 2. Chart grid hazard tints, wind ribbons, and route lines
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        renderTerrainOverlays(shapes, map)
        if (!effectiveReducedMotion) {
            renderWindRibbons(shapes, map, animTime)
        }
        renderSelectedRoute(shapes, engine, map)
        shapes.end()

        // 3. Islands, ports, crowns, merchants, and squadrons
        val selectedId = engine.selectedStrategicSquadron()?.id
        batch.begin()
        renderTerrainSprites(batch, map)
        renderPorts(batch, map, activeSettings)
        renderMerchants(batch, map, activeSettings)
        renderSquadrons(batch, map, selectedId)
        batch.end()

        // 4. Fog of War shroud + squadron pips
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        renderSquadronPips(shapes, map, selectedId)
        if (activeSettings.fogOfWar) {
            renderFogOverlay(shapes, map)
        }
        shapes.end()

        // 5. Crisp labels for ports and squadron counts
        batch.begin()
        renderPortAndSquadronLabels(batch, map, activeSettings)
        batch.end()
    }

    private fun renderTerrainOverlays(shapes: ShapeRenderer, map: StrategicMapState) {
        val tw = StrategicSeaSystem.TILE_W
        val th = StrategicSeaSystem.TILE_H
        for (r in 0 until StrategicSeaSystem.GRID_ROWS) {
            for (c in 0 until StrategicSeaSystem.GRID_COLS) {
                val tile = map.tiles[r][c]
                if (tile == SeaTileType.DEEP_WATER || tile == SeaTileType.LAND) continue
                val tx = StrategicSeaSystem.CHART_LEFT + c * tw
                val ty = StrategicSeaSystem.CHART_BOTTOM + r * th
                shapes.color = when (tile) {
                    SeaTileType.SHOAL -> shoalTint
                    SeaTileType.REEF -> reefTint
                    SeaTileType.ROUGH_SEA -> roughTint
                    else -> shoalTint
                }
                shapes.rect(tx + 1f, ty + 1f, tw - 2f, th - 2f)
            }
        }
    }

    private fun renderWindRibbons(shapes: ShapeRenderer, map: StrategicMapState, animTime: Float) {
        val pushDeg = WindAndSailingPhysics.normalizeDegrees(map.wind.fromDeg + 180f)
        val rad = pushDeg * WindAndSailingPhysics.DEG_TO_RAD
        val dx = cos(rad)
        val dy = sin(rad)
        val spd = 28f * map.wind.strength
        shapes.color = windRibbonColor
        val cols = 6
        val rows = 4
        for (i in 0 until cols) {
            for (j in 0 until rows) {
                val phase = (animTime * spd + (i * 53 + j * 37)) % 140f
                val bx = StrategicSeaSystem.CHART_LEFT + 70f + i * 145f + dx * (phase - 70f) * 0.45f
                val by = StrategicSeaSystem.CHART_BOTTOM + 55f + j * 95f + dy * (phase - 70f) * 0.45f
                shapes.rectLine(bx - dx * 16f, by - dy * 16f, bx + dx * 16f, by + dy * 16f, 2.2f)
            }
        }
    }

    private fun renderSelectedRoute(shapes: ShapeRenderer, engine: NavalEngine, map: StrategicMapState) {
        val sel = engine.selectedStrategicSquadron() ?: return
        val wx = sel.waypointX ?: return
        val wy = sel.waypointY ?: return
        val hazard = StrategicSeaSystem.pathHasDraftHazard(map, sel, wx, wy)
        shapes.color = if (hazard) hazardRouteColor else safeRouteColor
        shapes.rectLine(sel.x, sel.y, wx, wy, 2.5f)
        shapes.circle(wx, wy, 6f, 12)
    }

    private fun renderTerrainSprites(batch: SpriteBatch, map: StrategicMapState) {
        val islandTex = sprites.sprite("island_rock")
        val reefTex = sprites.sprite("reef_shoal")
        for (r in 0 until StrategicSeaSystem.GRID_ROWS) {
            for (c in 0 until StrategicSeaSystem.GRID_COLS) {
                if (map.tiles[r][c] == SeaTileType.LAND) {
                    val cx = StrategicSeaSystem.tileCenterX(c)
                    val cy = StrategicSeaSystem.tileCenterY(r)
                    batch.draw(islandTex, cx - 18f, cy - 16f, 36f, 32f)
                } else if (map.tiles[r][c] == SeaTileType.REEF) {
                    val cx = StrategicSeaSystem.tileCenterX(c)
                    val cy = StrategicSeaSystem.tileCenterY(r)
                    batch.draw(reefTex, cx - 16f, cy - 13f, 32f, 26f)
                }
            }
        }
    }

    private fun renderPorts(batch: SpriteBatch, map: StrategicMapState, settings: ShoppeSettings) {
        val batteriesActive = if (map.campaign.isCustom) {
            settings.coastalBatteriesEnabled
        } else {
            settings.ruleset == com.happypuppy.windandbroadside.sim.Ruleset.ADMIRAL_16BIT &&
                settings.coastalBatteriesEnabled
        }
        for (p in map.ports) {
            if (p.kind == PortKind.COASTAL_BATTERY && !batteriesActive) continue
            if (settings.fogOfWar && p.owner == Faction.ENEMY) {
                val c = StrategicSeaSystem.colAt(p.x)
                val r = StrategicSeaSystem.rowAt(p.y)
                if (!map.fogExplored[r][c]) continue
            }
            val tex = sprites.portTexture(p.kind, p.owner)
            val size = if (p.kind == PortKind.WHITE_CROWN || p.kind == PortKind.BLACK_CROWN) 34f else 32f
            batch.draw(tex, p.x - size * 0.5f, p.y - size * 0.5f, size, size)
        }
    }

    private fun renderMerchants(batch: SpriteBatch, map: StrategicMapState, settings: ShoppeSettings) {
        val tex = sprites.sprite("ship_merchant_white")
        for (m in map.merchants) {
            if (!m.alive) continue
            if (settings.fogOfWar && m.faction == Faction.ENEMY) {
                val c = StrategicSeaSystem.colAt(m.x)
                val r = StrategicSeaSystem.rowAt(m.y)
                if (!map.fogVisible[r][c]) continue
            }
            val tint = if (m.faction == Faction.PLAYER) Color.WHITE else scratchColor.set(1f, 0.85f, 0.85f, 1f)
            batch.color = tint
            val rot = m.headingDeg - 90f // Sprite bow points North (+Y = 90 deg)
            batch.draw(tex, m.x - 13f, m.y - 16f, 13f, 16f, 26f, 32f, 1f, 1f, rot, 0, 0, tex.width, tex.height, false, false)
            batch.setColor(1f, 1f, 1f, 1f)
        }
    }

    private fun renderSquadrons(batch: SpriteBatch, map: StrategicMapState, selectedId: Int?) {
        for (sq in map.squadrons) {
            if (!sq.isAlive) continue
            if (sq.faction == Faction.ENEMY) {
                val c = StrategicSeaSystem.colAt(sq.x)
                val r = StrategicSeaSystem.rowAt(sq.y)
                if (!map.fogVisible[r][c]) continue
            }
            val lead = sq.leadShip ?: continue
            val tex = sprites.shipTexture(lead.shipClass, sq.faction, lead.isDamagedVisual)
            val w = 28f
            val h = 36f
            val rot = sq.headingDeg - 90f
            if (sq.id == selectedId) {
                batch.setColor(1f, 1f, 1f, 1f)
            }
            batch.draw(tex, sq.x - w * 0.5f, sq.y - h * 0.5f, w * 0.5f, h * 0.5f, w, h, 1f, 1f, rot, 0, 0, tex.width, tex.height, false, false)
        }
    }

    private fun renderSquadronPips(shapes: ShapeRenderer, map: StrategicMapState, selectedId: Int?) {
        for (sq in map.squadrons) {
            if (!sq.isAlive) continue
            if (sq.faction == Faction.ENEMY) {
                val c = StrategicSeaSystem.colAt(sq.x)
                val r = StrategicSeaSystem.rowAt(sq.y)
                if (!map.fogVisible[r][c]) continue
            }
            if (sq.id == selectedId) {
                shapes.color = GameUiPalette.ACCENT_PRIMARY
                shapes.rectLine(sq.x - 20f, sq.y - 20f, sq.x + 20f, sq.y - 20f, 2f)
                shapes.rectLine(sq.x - 20f, sq.y + 20f, sq.x + 20f, sq.y + 20f, 2f)
                shapes.rectLine(sq.x - 20f, sq.y - 20f, sq.x - 20f, sq.y + 20f, 2f)
                shapes.rectLine(sq.x + 20f, sq.y - 20f, sq.x + 20f, sq.y + 20f, 2f)
            }
            // Hull bar under squadron (zero-GC)
            var totalHull = 0f
            var maxHull = 0f
            for (sIdx in sq.ships.indices) {
                val sh = sq.ships[sIdx]
                if (sh.isAlive) {
                    totalHull += sh.hull
                    maxHull += sh.maxHullScaled
                }
            }
            if (maxHull < 1f) maxHull = 1f
            val pct = (totalHull / maxHull).coerceIn(0f, 1f)
            shapes.color = GameUiPalette.BG_CANVAS
            shapes.rect(sq.x - 15f, sq.y - 24f, 30f, 4f)
            shapes.color = if (sq.faction == Faction.PLAYER) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
            shapes.rect(sq.x - 15f, sq.y - 24f, 30f * pct, 4f)
        }
    }

    private fun renderFogOverlay(shapes: ShapeRenderer, map: StrategicMapState) {
        val tw = StrategicSeaSystem.TILE_W
        val th = StrategicSeaSystem.TILE_H
        for (r in 0 until StrategicSeaSystem.GRID_ROWS) {
            for (c in 0 until StrategicSeaSystem.GRID_COLS) {
                if (map.fogVisible[r][c]) continue
                shapes.color = if (map.fogExplored[r][c]) fogShroudTint else fogUnexploredTint
                shapes.rect(
                    StrategicSeaSystem.CHART_LEFT + c * tw,
                    StrategicSeaSystem.CHART_BOTTOM + r * th,
                    tw + 0.5f,
                    th + 0.5f,
                )
            }
        }
    }

    private fun renderPortAndSquadronLabels(batch: SpriteBatch, map: StrategicMapState, settings: ShoppeSettings) {
        for (sq in map.squadrons) {
            if (!sq.isAlive) continue
            if (sq.faction == Faction.ENEMY) {
                val c = StrategicSeaSystem.colAt(sq.x)
                val r = StrategicSeaSystem.rowAt(sq.y)
                if (!map.fogVisible[r][c]) continue
            }
            var count = 0
            for (sIdx in sq.ships.indices) {
                if (sq.ships[sIdx].isAlive) count++
            }
            val label = if (count in COUNT_LABELS.indices) {
                COUNT_LABELS[count]
            } else {
                scratchText.setLength(0)
                scratchText.append('x').append(count)
            }
            val col = if (sq.faction == Faction.PLAYER) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.ACCENT_DANGER
            GameUiPrimitives.drawCenteredText(
                batch,
                sprites.font,
                layout,
                label,
                sq.x + 17f,
                sq.y + 15f,
                scale = 0.62f,
                color = col,
            )
        }
        if (settings.supplyMode == com.happypuppy.windandbroadside.sim.SupplyMode.REALISTIC) {
            for (p in map.ports) {
                if (p.kind == PortKind.COASTAL_BATTERY) continue
                if (settings.fogOfWar && p.owner == Faction.ENEMY) {
                    val c = StrategicSeaSystem.colAt(p.x)
                    val r = StrategicSeaSystem.rowAt(p.y)
                    if (!map.fogExplored[r][c]) continue
                }
                scratchText.setLength(0)
                scratchText.append(p.stock)
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    scratchText,
                    p.x,
                    p.y - 21f,
                    scale = 0.55f,
                    color = GameUiPalette.TEXT_SECONDARY,
                )
            }
        }
    }

    companion object {
        private val COUNT_LABELS = arrayOf("x0", "x1", "x2", "x3", "x4")
    }
}
