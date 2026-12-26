package com.happypuppy.windandbroadside.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation ShapeRenderer vector iconography for Wind & Broadside (Art of War: High Seas)
 * HUD bar, campaign pagination, Options Shoppe toggles, and modal action buttons.
 *
 * Caller must have an active ShapeRenderer.begin(ShapeType.Filled) pass.
 */
object NavalUiIcons {
    private const val ARC_SEGMENTS_RESTART = 20
    private const val ARC_SEGMENTS_WAVE_INNER = 8
    private const val ARC_SEGMENTS_WAVE_OUTER = 10

    private val GEAR_COS = FloatArray(8) { i -> cos(i * 45.0 * PI / 180.0).toFloat() }
    private val GEAR_SIN = FloatArray(8) { i -> sin(i * 45.0 * PI / 180.0).toFloat() }

    private val RESTART_COS = FloatArray(ARC_SEGMENTS_RESTART + 1) { i ->
        cos((-20.0 + (-290.0 * i / ARC_SEGMENTS_RESTART)) * PI / 180.0).toFloat()
    }
    private val RESTART_SIN = FloatArray(ARC_SEGMENTS_RESTART + 1) { i ->
        sin((-20.0 + (-290.0 * i / ARC_SEGMENTS_RESTART)) * PI / 180.0).toFloat()
    }
    private val RESTART_HEAD_COS = cos(50.0 * PI / 180.0).toFloat()
    private val RESTART_HEAD_SIN = sin(50.0 * PI / 180.0).toFloat()

    private val WAVE_IN_COS = FloatArray(ARC_SEGMENTS_WAVE_INNER + 1) { i ->
        cos((48.0 - 96.0 * i / ARC_SEGMENTS_WAVE_INNER) * PI / 180.0).toFloat()
    }
    private val WAVE_IN_SIN = FloatArray(ARC_SEGMENTS_WAVE_INNER + 1) { i ->
        sin((48.0 - 96.0 * i / ARC_SEGMENTS_WAVE_INNER) * PI / 180.0).toFloat()
    }
    private val WAVE_OUT_COS = FloatArray(ARC_SEGMENTS_WAVE_OUTER + 1) { i ->
        cos((52.0 - 104.0 * i / ARC_SEGMENTS_WAVE_OUTER) * PI / 180.0).toFloat()
    }
    private val WAVE_OUT_SIN = FloatArray(ARC_SEGMENTS_WAVE_OUTER + 1) { i ->
        sin((52.0 - 104.0 * i / ARC_SEGMENTS_WAVE_OUTER) * PI / 180.0).toFloat()
    }

    private val STAR_OUTER_COS = FloatArray(5) { i -> cos((90.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_OUTER_SIN = FloatArray(5) { i -> sin((90.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_INNER_COS = FloatArray(5) { i -> cos((126.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_INNER_SIN = FloatArray(5) { i -> sin((126.0 + i * 72.0) * PI / 180.0).toFloat() }

    private const val ARC_SEGMENTS_RETREAT = 12
    private val RETREAT_COS = FloatArray(ARC_SEGMENTS_RETREAT + 1) { i ->
        cos((-90.0 + 180.0 * i / ARC_SEGMENTS_RETREAT) * PI / 180.0).toFloat()
    }
    private val RETREAT_SIN = FloatArray(ARC_SEGMENTS_RETREAT + 1) { i ->
        sin((-90.0 + 180.0 * i / ARC_SEGMENTS_RETREAT) * PI / 180.0).toFloat()
    }

    private val VOLLEY_RAY_COS = FloatArray(5) { i -> cos((-36.0 + i * 18.0) * PI / 180.0).toFloat() }
    private val VOLLEY_RAY_SIN = FloatArray(5) { i -> sin((-36.0 + i * 18.0) * PI / 180.0).toFloat() }

    fun drawPauseIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val barW = 4.4f * scale
        val barH = 16.0f * scale
        val gap = 4.2f * scale
        val half = barW + gap * 0.5f
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - half, cy - barH * 0.5f, barW, barH, 1.6f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + gap * 0.5f, cy - barH * 0.5f, barW, barH, 1.6f * scale, color)
    }

    fun drawMenuBarsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val barW = 18.0f * scale
        val barH = 2.8f * scale
        val offset = 5.6f * scale
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - barW * 0.5f, cy + offset - barH * 0.5f, barW, barH, 1.2f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - barW * 0.5f, cy - barH * 0.5f, barW, barH, 1.2f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - barW * 0.5f, cy - offset - barH * 0.5f, barW, barH, 1.2f * scale, color)
    }

    fun drawCloseIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val r = 7.4f * scale
        val thick = 2.8f * scale
        shapes.color = color
        drawThickLine(shapes, cx - r, cy - r, cx + r, cy + r, thick)
        drawThickLine(shapes, cx - r, cy + r, cx + r, cy - r, thick)
    }

    fun drawChevronIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        pointingRight: Boolean,
        color: Color,
        scale: Float = 1f,
    ) {
        val dir = if (pointingRight) 1f else -1f
        val thick = 2.5f * scale
        shapes.color = color
        drawThickLine(shapes, cx - 3.6f * dir * scale, cy + 6.4f * scale, cx + 3.6f * dir * scale, cy, thick)
        drawThickLine(shapes, cx + 3.6f * dir * scale, cy, cx - 3.6f * dir * scale, cy - 6.4f * scale, thick)
    }

    fun drawBackArrowIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 8.4f * scale, cy,
            cx - 0.8f * scale, cy + 6.6f * scale,
            cx - 0.8f * scale, cy - 6.6f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 2.2f * scale, cy - 2.2f * scale, 10.8f * scale, 4.4f * scale, 1.5f * scale, color,
        )
    }

    fun drawSpeakerIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.rect(cx - 8.5f * scale, cy - 3.6f * scale, 4.2f * scale, 7.2f * scale)
        drawQuad(
            shapes,
            cx - 4.6f * scale, cy - 3.6f * scale,
            cx + 1.0f * scale, cy - 8.2f * scale,
            cx + 1.0f * scale, cy + 8.2f * scale,
            cx - 4.6f * scale, cy + 3.6f * scale,
        )
        if (!muted) {
            drawPrecomputedArc(shapes, cx + 1.6f * scale, cy, 3.2f * scale, 5.0f * scale, WAVE_IN_COS, WAVE_IN_SIN)
            drawPrecomputedArc(shapes, cx + 1.6f * scale, cy, 6.8f * scale, 8.6f * scale, WAVE_OUT_COS, WAVE_OUT_SIN)
        } else {
            drawThickLine(shapes, cx + 3.4f * scale, cy - 4.2f * scale, cx + 9.4f * scale, cy + 4.2f * scale, 2.2f * scale)
            drawThickLine(shapes, cx + 3.4f * scale, cy + 4.2f * scale, cx + 9.4f * scale, cy - 4.2f * scale, 2.2f * scale)
        }
    }

    fun drawMusicNoteIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx - 5.2f * scale, cy - 5.2f * scale, 3.0f * scale, 12)
        shapes.circle(cx + 4.4f * scale, cy - 3.8f * scale, 3.0f * scale, 12)
        shapes.rect(cx - 3.2f * scale, cy - 5.2f * scale, 2.2f * scale, 12.2f * scale)
        shapes.rect(cx + 6.4f * scale, cy - 3.8f * scale, 2.2f * scale, 12.6f * scale)
        drawQuad(
            shapes,
            cx - 3.2f * scale, cy + 7.0f * scale,
            cx + 8.6f * scale, cy + 9.2f * scale,
            cx + 8.6f * scale, cy + 6.4f * scale,
            cx - 3.2f * scale, cy + 4.2f * scale,
        )
        if (muted) {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 8.2f * scale, cx + 9.0f * scale, cy + 8.6f * scale, 2.4f * scale)
        }
    }

    fun drawSeaWavesIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val thick = 2.1f * scale
        // Two stylized ocean wave crests
        drawThickLine(shapes, cx - 8.8f * scale, cy + 2.2f * scale, cx - 3.2f * scale, cy + 5.2f * scale, thick)
        drawThickLine(shapes, cx - 3.2f * scale, cy + 5.2f * scale, cx + 3.0f * scale, cy + 1.8f * scale, thick)
        drawThickLine(shapes, cx + 3.0f * scale, cy + 1.8f * scale, cx + 8.8f * scale, cy + 4.8f * scale, thick)

        drawThickLine(shapes, cx - 8.8f * scale, cy - 4.0f * scale, cx - 3.2f * scale, cy - 1.0f * scale, thick)
        drawThickLine(shapes, cx - 3.2f * scale, cy - 1.0f * scale, cx + 3.0f * scale, cy - 4.4f * scale, thick)
        drawThickLine(shapes, cx + 3.0f * scale, cy - 4.4f * scale, cx + 8.8f * scale, cy - 1.4f * scale, thick)

        if (muted) {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 7.8f * scale, cx + 9.0f * scale, cy + 7.8f * scale, 2.4f * scale)
        }
    }

    fun drawHapticsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 4.6f * scale, cy - 8.2f * scale, 9.2f * scale, 16.4f * scale, 2.0f * scale, color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 3.0f * scale, cy - 5.4f * scale, 6.0f * scale, 10.8f * scale, 1.0f * scale, bgCutout,
        )
        shapes.color = color
        if (!muted) {
            shapes.rect(cx - 7.8f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx + 6.0f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx - 10.6f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
            shapes.rect(cx + 9.0f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
        } else {
            drawThickLine(shapes, cx - 8.8f * scale, cy - 7.8f * scale, cx + 8.8f * scale, cy + 7.8f * scale, 2.3f * scale)
        }
    }

    fun drawMotionIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        reduced: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val r = 5.4f * scale
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale + r, cy, cx + 3.0f * scale, cy - r)
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale - r, cy, cx + 3.0f * scale, cy - r)
        if (!reduced) {
            shapes.rect(cx - 9.4f * scale, cy + 3.2f * scale, 6.6f * scale, 2.0f * scale)
            shapes.rect(cx - 10.8f * scale, cy - 1.0f * scale, 7.6f * scale, 2.0f * scale)
            shapes.rect(cx - 8.4f * scale, cy - 5.2f * scale, 5.6f * scale, 2.0f * scale)
        } else {
            shapes.rect(cx - 9.2f * scale, cy - 1.0f * scale, 5.8f * scale, 2.0f * scale)
        }
    }

    fun drawSettingsGearIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val innerR = 6.2f * scale
        val outerR = 10.6f * scale
        val halfW = 2.0f * scale
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            val px = -uy * halfW
            val py = ux * halfW
            val x1 = cx + ux * innerR
            val y1 = cy + uy * innerR
            val x2 = cx + ux * outerR
            val y2 = cy + uy * outerR
            drawQuad(
                shapes,
                x1 - px, y1 - py,
                x1 + px, y1 + py,
                x2 + px * 0.82f, y2 + py * 0.82f,
                x2 - px * 0.82f, y2 - py * 0.82f,
            )
        }
        shapes.circle(cx, cy, 7.6f * scale, 20)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 3.6f * scale, 16)
    }

    fun drawInfoIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 10.0f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 7.9f * scale, 20)
        shapes.color = color
        shapes.circle(cx, cy + 4.2f * scale, 1.55f * scale, 12)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 1.4f * scale, cy - 5.4f * scale, 2.8f * scale, 7.2f * scale, 1.2f * scale, color,
        )
    }

    fun drawRestartIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val rMid = 8.4f * scale
        val halfThick = 1.75f * scale
        shapes.color = color
        drawPrecomputedArc(shapes, cx, cy, rMid - halfThick, rMid + halfThick, RESTART_COS, RESTART_SIN)
        val ux = RESTART_HEAD_COS
        val uy = RESTART_HEAD_SIN
        val tx = uy
        val ty = -ux
        val ax = cx + ux * rMid
        val ay = cy + uy * rMid
        val tipLen = 5.8f * scale
        val backLen = 1.4f * scale
        val barbHalfW = 4.8f * scale
        shapes.triangle(
            ax + tx * tipLen, ay + ty * tipLen,
            ax - tx * backLen + ux * barbHalfW, ay - ty * backLen + uy * barbHalfW,
            ax - tx * backLen - ux * barbHalfW, ay - ty * backLen - uy * barbHalfW,
        )
    }

    fun drawHomeIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 10.8f * scale, cy + 0.4f * scale,
            cx + 10.8f * scale, cy + 0.4f * scale,
            cx, cy + 9.8f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 7.8f * scale, cy - 9.0f * scale, 15.6f * scale, 10.2f * scale, 1.6f * scale, color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 2.6f * scale, cy - 9.2f * scale, 5.2f * scale, 6.2f * scale, 1.2f * scale, bgCutout,
        )
    }

    fun drawShieldIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val w = 8.0f * scale
        val topY = cy + 9.4f * scale
        val midY = cy + 6.4f * scale
        val waistY = cy - 1.4f * scale
        val botY = cy - 9.4f * scale
        shapes.color = color
        shapes.triangle(cx, topY, cx - w, midY, cx + w, midY)
        shapes.rect(cx - w, waistY, w * 2f, midY - waistY)
        shapes.triangle(cx - w, waistY, cx + w, waistY, cx, botY)

        val iw = 5.4f * scale
        val iTop = cy + 6.8f * scale
        val iMid = cy + 4.6f * scale
        val iWaist = cy - 1.0f * scale
        val iBot = cy - 6.4f * scale
        shapes.color = bgCutout
        shapes.triangle(cx, iTop, cx - iw, iMid, cx + iw, iMid)
        shapes.rect(cx - iw, iWaist, iw * 2f, iMid - iWaist)
        shapes.triangle(cx - iw, iWaist, cx + iw, iWaist, cx, iBot)

        shapes.color = color
        drawThickLine(shapes, cx - 3.2f * scale, cy - 0.4f * scale, cx - 0.6f * scale, cy - 3.0f * scale, 1.9f * scale)
        drawThickLine(shapes, cx - 1.0f * scale, cy - 2.8f * scale, cx + 3.6f * scale, cy + 2.4f * scale, 1.9f * scale)
    }

    fun drawStarIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val outerR = 10.2f * scale
        val innerR = 4.4f * scale
        shapes.color = color
        for (i in 0 until 5) {
            val prevInner = (i + 4) % 5
            shapes.triangle(
                cx, cy,
                cx + STAR_OUTER_COS[i] * outerR, cy + STAR_OUTER_SIN[i] * outerR,
                cx + STAR_INNER_COS[i] * innerR, cy + STAR_INNER_SIN[i] * innerR,
            )
            shapes.triangle(
                cx, cy,
                cx + STAR_OUTER_COS[i] * outerR, cy + STAR_OUTER_SIN[i] * outerR,
                cx + STAR_INNER_COS[prevInner] * innerR, cy + STAR_INNER_SIN[prevInner] * innerR,
            )
        }
    }

    /**
     * Diverging ship-split arrows (<-- diamond -->) for Strategic Chart Detach.
     */
    fun drawDetachIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        drawDiamond(shapes, cx, cy, 3.0f * scale, 4.8f * scale)
        val thick = 2.2f * scale
        // Left outward arrow
        drawThickLine(shapes, cx - 3.6f * scale, cy, cx - 7.6f * scale, cy, thick)
        shapes.triangle(
            cx - 11.2f * scale, cy,
            cx - 6.6f * scale, cy + 4.4f * scale,
            cx - 6.6f * scale, cy - 4.4f * scale,
        )
        // Right outward arrow
        drawThickLine(shapes, cx + 3.6f * scale, cy, cx + 7.6f * scale, cy, thick)
        shapes.triangle(
            cx + 11.2f * scale, cy,
            cx + 6.6f * scale, cy + 4.4f * scale,
            cx + 6.6f * scale, cy - 4.4f * scale,
        )
    }

    /**
     * Converging ship-merge arrows (--> diamond <--) for Strategic Chart Attach.
     */
    fun drawAttachIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        drawDiamond(shapes, cx, cy, 3.2f * scale, 5.0f * scale)
        val thick = 2.2f * scale
        // Left inward arrow
        drawThickLine(shapes, cx - 11.0f * scale, cy, cx - 6.8f * scale, cy, thick)
        shapes.triangle(
            cx - 3.2f * scale, cy,
            cx - 7.6f * scale, cy + 4.2f * scale,
            cx - 7.6f * scale, cy - 4.2f * scale,
        )
        // Right inward arrow
        drawThickLine(shapes, cx + 11.0f * scale, cy, cx + 6.8f * scale, cy, thick)
        shapes.triangle(
            cx + 3.2f * scale, cy,
            cx + 7.6f * scale, cy + 4.2f * scale,
            cx + 7.6f * scale, cy - 4.2f * scale,
        )
    }

    /**
     * Stylized flagship sail silhouette + forward chevron for Strategic Chart Next Squadron.
     */
    fun drawNextSquadronIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val sx = cx - 4.2f * scale
        // Hull trapezoid
        drawQuad(
            shapes,
            sx - 5.2f * scale, cy - 3.2f * scale,
            sx + 5.6f * scale, cy - 3.2f * scale,
            sx + 3.6f * scale, cy - 6.6f * scale,
            sx - 3.6f * scale, cy - 6.6f * scale,
        )
        // Mast + billowing sail
        shapes.rect(sx - 1.2f * scale, cy - 3.4f * scale, 1.8f * scale, 11.2f * scale)
        shapes.triangle(
            sx + 0.6f * scale, cy + 7.2f * scale,
            sx + 0.6f * scale, cy - 2.0f * scale,
            sx + 6.4f * scale, cy + 1.0f * scale,
        )
        // Forward next chevron
        val thick = 2.4f * scale
        val chX = cx + 6.6f * scale
        drawThickLine(shapes, chX - 3.0f * scale, cy + 5.8f * scale, chX + 2.8f * scale, cy, thick)
        drawThickLine(shapes, chX + 2.8f * scale, cy, chX - 3.0f * scale, cy - 5.8f * scale, thick)
    }

    /**
     * Three-tier naval mast/sail trim icon:
     * level 0 = Furl (bare mast + tied horizontal yardarm),
     * level 1 = Battle (single reefed billowing sail),
     * level 2 = Full (double billowing main + topsail + masthead pennant).
     */
    fun drawSailIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        level: Int,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        // Hull keel base
        drawQuad(
            shapes,
            cx - 7.6f * scale, cy - 5.8f * scale,
            cx + 7.8f * scale, cy - 5.8f * scale,
            cx + 5.2f * scale, cy - 9.0f * scale,
            cx - 5.2f * scale, cy - 9.0f * scale,
        )
        // Central mast
        val mastX = cx - 2.0f * scale
        shapes.rect(mastX - 1.0f * scale, cy - 6.0f * scale, 2.0f * scale, 15.2f * scale)

        when (level.coerceIn(0, 2)) {
            0 -> {
                // Furled horizontal spar tied neatly across mast
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    mastX - 6.0f * scale,
                    cy + 1.6f * scale,
                    12.6f * scale,
                    2.8f * scale,
                    1.2f * scale,
                    color,
                )
                shapes.color = color
                shapes.rect(mastX - 3.8f * scale, cy + 0.6f * scale, 1.4f * scale, 4.8f * scale)
                shapes.rect(mastX + 2.8f * scale, cy + 0.6f * scale, 1.4f * scale, 4.8f * scale)
            }
            1 -> {
                // Single reefed billowing battle sail
                shapes.rect(mastX - 4.2f * scale, cy + 4.4f * scale, 9.6f * scale, 1.6f * scale)
                drawQuad(
                    shapes,
                    mastX + 0.8f * scale, cy + 4.6f * scale,
                    mastX + 6.4f * scale, cy + 2.4f * scale,
                    mastX + 7.6f * scale, cy - 1.6f * scale,
                    mastX + 0.8f * scale, cy - 3.0f * scale,
                )
                // Small foresail jib on left
                shapes.triangle(
                    mastX - 1.0f * scale, cy + 3.6f * scale,
                    mastX - 1.0f * scale, cy - 2.8f * scale,
                    mastX - 5.4f * scale, cy - 2.8f * scale,
                )
            }
            else -> {
                // Full double billowing sails (mainsail + topsail + masthead pennant)
                drawQuad(
                    shapes,
                    mastX + 0.8f * scale, cy + 1.8f * scale,
                    mastX + 8.6f * scale, cy - 0.4f * scale,
                    mastX + 9.4f * scale, cy - 4.2f * scale,
                    mastX + 0.8f * scale, cy - 4.8f * scale,
                )
                drawQuad(
                    shapes,
                    mastX + 0.8f * scale, cy + 7.8f * scale,
                    mastX + 6.8f * scale, cy + 5.8f * scale,
                    mastX + 7.6f * scale, cy + 2.8f * scale,
                    mastX + 0.8f * scale, cy + 2.6f * scale,
                )
                // Full jib foresail on left
                shapes.triangle(
                    mastX - 1.0f * scale, cy + 6.8f * scale,
                    mastX - 1.0f * scale, cy - 4.4f * scale,
                    mastX - 6.8f * scale, cy - 4.4f * scale,
                )
                // Pennant at masthead
                shapes.triangle(
                    mastX + 0.8f * scale, cy + 9.4f * scale,
                    mastX + 0.8f * scale, cy + 7.8f * scale,
                    mastX + 5.8f * scale, cy + 8.6f * scale,
                )
            }
        }
    }

    /**
     * Squadron tactical formation diagram:
     * 0 = Line Ahead, 1 = Line Abreast, 2 = Intercept, 3 = Escort.
     */
    fun drawFormationIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        orderIndex: Int,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        when (orderIndex and 3) {
            0 -> {
                // Line Ahead: 3 ships in vertical column
                shapes.rect(cx - 0.8f * scale, cy - 6.6f * scale, 1.6f * scale, 13.0f * scale)
                drawUpShipChevron(shapes, cx, cy + 6.2f * scale, 3.4f * scale)
                drawUpShipChevron(shapes, cx, cy, 3.4f * scale)
                drawUpShipChevron(shapes, cx, cy - 6.2f * scale, 3.4f * scale)
            }
            1 -> {
                // Line Abreast: 3 ships horizontally side-by-side
                shapes.rect(cx - 7.0f * scale, cy - 1.2f * scale, 14.0f * scale, 1.5f * scale)
                drawUpShipChevron(shapes, cx - 7.0f * scale, cy + 0.8f * scale, 3.6f * scale)
                drawUpShipChevron(shapes, cx, cy + 0.8f * scale, 3.6f * scale)
                drawUpShipChevron(shapes, cx + 7.0f * scale, cy + 0.8f * scale, 3.6f * scale)
            }
            2 -> {
                // Intercept: 2 converging pursuit arrows onto forward target diamond
                drawDiamond(shapes, cx, cy + 5.6f * scale, 3.2f * scale, 3.2f * scale)
                val thick = 2.0f * scale
                drawThickLine(shapes, cx - 7.4f * scale, cy - 6.6f * scale, cx - 2.4f * scale, cy + 1.4f * scale, thick)
                drawThickLine(shapes, cx + 7.4f * scale, cy - 6.6f * scale, cx + 2.4f * scale, cy + 1.4f * scale, thick)
                drawUpShipChevron(shapes, cx - 7.4f * scale, cy - 6.6f * scale, 3.0f * scale)
                drawUpShipChevron(shapes, cx + 7.4f * scale, cy - 6.6f * scale, 3.0f * scale)
            }
            else -> {
                // Escort: central flagship protected by 2 flanking escorts
                drawDiamond(shapes, cx, cy + 1.0f * scale, 4.0f * scale, 5.2f * scale)
                drawUpShipChevron(shapes, cx - 7.6f * scale, cy - 2.4f * scale, 3.2f * scale)
                drawUpShipChevron(shapes, cx + 7.6f * scale, cy - 2.4f * scale, 3.2f * scale)
            }
        }
    }

    /**
     * Classic 8-spoked ship's steering wheel helm icon.
     */
    fun drawHelmIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val outerHandleR = 10.2f * scale
        val spokeThick = 1.8f * scale
        // 8 protruding outer handles
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            drawThickLine(
                shapes,
                cx + ux * 6.2f * scale,
                cy + uy * 6.2f * scale,
                cx + ux * outerHandleR,
                cy + uy * outerHandleR,
                spokeThick,
            )
        }
        // Wheel ring with cutout interior
        shapes.circle(cx, cy, 7.6f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 5.2f * scale, 18)
        // Inner spokes connecting hub to rim
        shapes.color = color
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            drawThickLine(
                shapes,
                cx,
                cy,
                cx + ux * 5.6f * scale,
                cy + uy * 5.6f * scale,
                1.4f * scale,
            )
        }
        // Central brass hub
        shapes.circle(cx, cy, 2.5f * scale, 14)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 1.0f * scale, 10)
    }

    /**
     * Solid iron cannonball with subtle specular highlight for Round Shot.
     */
    fun drawRoundShotIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 8.8f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx - 3.0f * scale, cy + 3.0f * scale, 2.1f * scale, 12)
        shapes.circle(cx - 5.2f * scale, cy + 0.6f * scale, 0.9f * scale, 10)
    }

    /**
     * Two iron balls linked by a diagonal heavy chain bar for Chain Shot.
     */
    fun drawChainShotIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val ox = 5.6f * scale
        val oy = 4.8f * scale
        val r = 4.4f * scale
        drawThickLine(shapes, cx - ox, cy - oy, cx + ox, cy + oy, 2.2f * scale)
        // Perpendicular chain link ticks along center
        drawThickLine(shapes, cx - 2.6f * scale, cy + 0.6f * scale, cx - 0.2f * scale, cy - 2.2f * scale, 1.8f * scale)
        drawThickLine(shapes, cx + 0.2f * scale, cy + 2.2f * scale, cx + 2.6f * scale, cy - 0.6f * scale, 1.8f * scale)
        shapes.circle(cx - ox, cy - oy, r, 16)
        shapes.circle(cx + ox, cy + oy, r, 16)
    }

    /**
     * Triangular 6-sphere pyramid cluster for Grape Shot.
     */
    fun drawGrapeShotIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val r = 2.85f * scale
        // Bottom row (3)
        shapes.circle(cx - 6.2f * scale, cy - 5.0f * scale, r, 14)
        shapes.circle(cx, cy - 5.0f * scale, r, 14)
        shapes.circle(cx + 6.2f * scale, cy - 5.0f * scale, r, 14)
        // Middle row (2)
        shapes.circle(cx - 3.1f * scale, cy + 0.4f * scale, r, 14)
        shapes.circle(cx + 3.1f * scale, cy + 0.4f * scale, r, 14)
        // Apex (1)
        shapes.circle(cx, cy + 5.8f * scale, r, 14)
    }

    /**
     * Directional naval deck cannon pointing Port (facingLeft = true) or Starboard (facingLeft = false),
     * with muzzle flash starburst when loaded and ready to fire.
     */
    fun drawCannonIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        facingLeft: Boolean,
        ready: Boolean,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val dir = if (facingLeft) -1f else 1f
        val shift = if (ready) -1.2f * dir * scale else 0f
        val bx = cx + shift
        shapes.color = color

        // Tapered barrel (breech -> muzzle)
        drawQuad(
            shapes,
            bx - dir * 5.6f * scale, cy + 4.4f * scale,
            bx + dir * 5.4f * scale, cy + 3.2f * scale,
            bx + dir * 5.4f * scale, cy - 1.2f * scale,
            bx - dir * 5.6f * scale, cy - 2.2f * scale,
        )
        // Cascabel breech knob
        shapes.circle(bx - dir * 6.8f * scale, cy + 1.1f * scale, 1.7f * scale, 12)
        // Muzzle lip ring
        drawQuad(
            shapes,
            bx + dir * 4.4f * scale, cy + 3.8f * scale,
            bx + dir * 6.0f * scale, cy + 3.8f * scale,
            bx + dir * 6.0f * scale, cy - 1.8f * scale,
            bx + dir * 4.4f * scale, cy - 1.8f * scale,
        )
        // Gun carriage + front/rear truck wheels
        drawQuad(
            shapes,
            bx - dir * 5.2f * scale, cy - 1.8f * scale,
            bx + dir * 3.8f * scale, cy - 1.8f * scale,
            bx + dir * 3.8f * scale, cy - 5.0f * scale,
            bx - dir * 5.8f * scale, cy - 5.0f * scale,
        )
        val wheelY = cy - 5.4f * scale
        shapes.circle(bx - dir * 2.8f * scale, wheelY, 2.7f * scale, 14)
        shapes.circle(bx + dir * 2.4f * scale, wheelY, 2.3f * scale, 14)
        shapes.color = bgCutout
        shapes.circle(bx - dir * 2.8f * scale, wheelY, 1.0f * scale, 10)
        shapes.circle(bx + dir * 2.4f * scale, wheelY, 0.85f * scale, 10)

        if (ready) {
            shapes.color = color
            val mx = bx + dir * 6.4f * scale
            val my = cy + 1.0f * scale
            // Center flash spike
            shapes.triangle(
                mx, my + 1.6f * scale,
                mx, my - 1.6f * scale,
                mx + dir * 5.4f * scale, my,
            )
            // Upper flash spike
            shapes.triangle(
                mx, my + 1.0f * scale,
                mx + dir * 1.4f * scale, my + 2.4f * scale,
                mx + dir * 4.2f * scale, my + 4.8f * scale,
            )
            // Lower flash spike
            shapes.triangle(
                mx, my - 1.0f * scale,
                mx + dir * 1.4f * scale, my - 2.4f * scale,
                mx + dir * 4.2f * scale, my - 4.8f * scale,
            )
        }
    }

    /**
     * Three-fluke naval grappling iron for Grapple / Board action.
     */
    fun drawGrappleHookIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        // Rope eye ring at bottom-left
        shapes.circle(cx - 6.4f * scale, cy - 6.4f * scale, 3.1f * scale, 14)
        shapes.color = bgCutout
        shapes.circle(cx - 6.4f * scale, cy - 6.4f * scale, 1.45f * scale, 12)
        // Main diagonal shank
        shapes.color = color
        drawThickLine(shapes, cx - 4.4f * scale, cy - 4.4f * scale, cx + 5.6f * scale, cy + 5.6f * scale, 2.5f * scale)
        // Center crown spear tip
        shapes.triangle(
            cx + 9.4f * scale, cy + 9.4f * scale,
            cx + 4.0f * scale, cy + 6.8f * scale,
            cx + 6.8f * scale, cy + 4.0f * scale,
        )
        // Upper-left barbed fluke
        drawThickLine(shapes, cx + 5.2f * scale, cy + 5.4f * scale, cx + 0.6f * scale, cy + 7.6f * scale, 2.2f * scale)
        shapes.triangle(
            cx - 2.8f * scale, cy + 5.4f * scale,
            cx + 1.8f * scale, cy + 9.0f * scale,
            cx + 1.2f * scale, cy + 5.8f * scale,
        )
        // Lower-right barbed fluke
        drawThickLine(shapes, cx + 5.4f * scale, cy + 5.2f * scale, cx + 7.6f * scale, cy + 0.6f * scale, 2.2f * scale)
        shapes.triangle(
            cx + 5.4f * scale, cy - 2.8f * scale,
            cx + 9.0f * scale, cy + 1.8f * scale,
            cx + 5.8f * scale, cy + 1.2f * scale,
        )
    }

    /**
     * Crossed naval cutlasses for Deck Boarding Charge stance.
     */
    fun drawCrossedSwordsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val bladeW = 2.3f * scale
        val guardW = 2.0f * scale
        // Sword 1: bottom-left -> top-right
        drawThickLine(shapes, cx - 5.2f * scale, cy - 5.2f * scale, cx + 6.4f * scale, cy + 6.4f * scale, bladeW)
        shapes.triangle(
            cx + 9.0f * scale, cy + 9.0f * scale,
            cx + 5.0f * scale, cy + 7.4f * scale,
            cx + 7.4f * scale, cy + 5.0f * scale,
        )
        drawThickLine(shapes, cx - 7.0f * scale, cy - 2.4f * scale, cx - 2.4f * scale, cy - 7.0f * scale, guardW)
        drawThickLine(shapes, cx - 5.0f * scale, cy - 5.0f * scale, cx - 8.2f * scale, cy - 8.2f * scale, 2.1f * scale)

        // Sword 2: bottom-right -> top-left
        drawThickLine(shapes, cx + 5.2f * scale, cy - 5.2f * scale, cx - 6.4f * scale, cy + 6.4f * scale, bladeW)
        shapes.triangle(
            cx - 9.0f * scale, cy + 9.0f * scale,
            cx - 5.0f * scale, cy + 7.4f * scale,
            cx - 7.4f * scale, cy + 5.0f * scale,
        )
        drawThickLine(shapes, cx + 7.0f * scale, cy - 2.4f * scale, cx + 2.4f * scale, cy - 7.0f * scale, guardW)
        drawThickLine(shapes, cx + 5.0f * scale, cy - 5.0f * scale, cx + 8.2f * scale, cy - 8.2f * scale, 2.1f * scale)
    }

    /**
     * Naval musket muzzle + 5-ray blast burst for Deck Boarding Volley stance.
     */
    fun drawVolleyBurstIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        // Musket barrel + stock on left
        drawThickLine(shapes, cx - 9.4f * scale, cy - 1.2f * scale, cx - 1.4f * scale, cy + 1.2f * scale, 2.4f * scale)
        drawThickLine(shapes, cx - 9.6f * scale, cy - 5.2f * scale, cx - 5.4f * scale, cy - 0.8f * scale, 3.0f * scale)
        // Fanning volley blast rays
        val ox = cx - 0.6f * scale
        val oy = cy + 1.4f * scale
        for (i in 0 until 5) {
            val ux = VOLLEY_RAY_COS[i]
            val uy = VOLLEY_RAY_SIN[i]
            val len = if (i == 2) 9.8f * scale else if (i == 1 || i == 3) 8.4f * scale else 6.8f * scale
            drawThickLine(shapes, ox + ux * 1.4f * scale, oy + uy * 1.4f * scale, ox + ux * len, oy + uy * len, 1.7f * scale)
        }
        // Lead shot pellets flying right
        shapes.circle(cx + 8.8f * scale, cy + 5.6f * scale, 1.35f * scale, 10)
        shapes.circle(cx + 9.8f * scale, cy + 1.4f * scale, 1.45f * scale, 10)
        shapes.circle(cx + 8.8f * scale, cy - 2.8f * scale, 1.35f * scale, 10)
    }

    /**
     * Curved U-turn back-arrow for Deck Boarding Retreat stance.
     */
    fun drawRetreatIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val arcCx = cx + 2.4f * scale
        val arcCy = cy - 0.4f * scale
        val rMid = 5.4f * scale
        val halfThick = 1.45f * scale
        // Smooth U-turn arc on right
        drawPrecomputedArc(shapes, arcCx, arcCy, rMid - halfThick, rMid + halfThick, RETREAT_COS, RETREAT_SIN)
        // Lower tail entering arc
        shapes.rect(cx - 6.2f * scale, arcCy - rMid - halfThick, 8.8f * scale, halfThick * 2f)
        // Upper return shaft + bold leftward arrowhead
        shapes.rect(cx - 3.6f * scale, arcCy + rMid - halfThick, 6.2f * scale, halfThick * 2f)
        shapes.triangle(
            cx - 9.4f * scale, arcCy + rMid,
            cx - 2.6f * scale, arcCy + rMid + 4.8f * scale,
            cx - 2.6f * scale, arcCy + rMid - 4.8f * scale,
        )
    }

    /**
     * Fast-forward double chevrons (>>) for Deck Boarding Quick Resolve.
     */
    fun drawQuickResolveIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 8.6f * scale, cy + 6.6f * scale,
            cx - 8.6f * scale, cy - 6.6f * scale,
            cx - 0.2f * scale, cy,
        )
        shapes.triangle(
            cx + 0.2f * scale, cy + 6.6f * scale,
            cx + 0.2f * scale, cy - 6.6f * scale,
            cx + 8.6f * scale, cy,
        )
    }

    private fun drawDiamond(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        halfW: Float,
        halfH: Float,
    ) {
        shapes.triangle(cx, cy + halfH, cx - halfW, cy, cx + halfW, cy)
        shapes.triangle(cx, cy - halfH, cx - halfW, cy, cx + halfW, cy)
    }

    private fun drawUpShipChevron(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        r: Float,
    ) {
        shapes.triangle(
            cx, cy + r,
            cx - r * 0.85f, cy - r * 0.75f,
            cx + r * 0.85f, cy - r * 0.75f,
        )
    }

    private fun drawPrecomputedArc(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        cosTable: FloatArray,
        sinTable: FloatArray,
    ) {
        for (i in 0 until cosTable.size - 1) {
            val c0 = cosTable[i]
            val s0 = sinTable[i]
            val c1 = cosTable[i + 1]
            val s1 = sinTable[i + 1]
            drawQuad(
                shapes,
                cx + c0 * rIn, cy + s0 * rIn,
                cx + c0 * rOut, cy + s0 * rOut,
                cx + c1 * rOut, cy + s1 * rOut,
                cx + c1 * rIn, cy + s1 * rIn,
            )
        }
    }

    private fun drawThickLine(
        shapes: ShapeRenderer,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        thickness: Float,
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        drawQuad(
            shapes,
            x1 - nx, y1 - ny,
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x2 - nx, y2 - ny,
        )
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
    ) {
        shapes.triangle(x1, y1, x2, y2, x3, y3)
        shapes.triangle(x1, y1, x3, y3, x4, y4)
    }
}
