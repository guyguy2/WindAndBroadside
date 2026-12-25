package com.happypuppy.windandbroadside.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.windandbroadside.sim.SimRect

data class AppBuildInfo(
    val versionName: String,
    val versionCode: Long,
    val systemReducedMotion: Boolean = false,
    val systemReducedMotionProvider: () -> Boolean = { systemReducedMotion },
)

/**
 * HappyPuppyApps Option A dark-first UI primitives for libGDX (Y-up world coords).
 * Handles OpenGL alpha-blend restoration after SpriteBatch passes.
 */
object GameUiPalette {
    val BG_CANVAS: Color = Color.valueOf("0B1020")
    val SURFACE_HUD: Color = Color(0.067f, 0.094f, 0.173f, 0.95f)
    val SURFACE_CARD: Color = Color(0.067f, 0.094f, 0.173f, 1.0f)
    val SURFACE_ELEVATED: Color = Color.valueOf("18223D")
    val BORDER_SUBTLE: Color = Color.valueOf("2B3A5C")
    val SCRIM_MODAL: Color = Color(0.027f, 0.043f, 0.086f, 0.72f)

    val TEXT_PRIMARY: Color = Color.valueOf("F8FAFC")
    val TEXT_SECONDARY: Color = Color.valueOf("94A3B8")

    val ACCENT_PRIMARY: Color = Color.valueOf("22D3EE")
    val ACCENT_WARN: Color = Color.valueOf("F59E0B")
    val ACCENT_DANGER: Color = Color.valueOf("FB7185")
    val ACCENT_SUCCESS: Color = Color.valueOf("34D399")
}

object GameUiPrimitives {
    /**
     * Always call before ShapeRenderer passes that use translucent colors,
     * because SpriteBatch.end() disables GL_BLEND.
     */
    fun enableAlphaBlend() {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun drawRoundedRectFilled(
        shapes: ShapeRenderer,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        radius: Float,
        color: Color,
    ) {
        val r = radius.coerceAtMost(minOf(w, h) * 0.5f)
        shapes.color = color
        shapes.rect(x + r, y, w - 2f * r, h)
        shapes.rect(x, y + r, r, h - 2f * r)
        shapes.rect(x + w - r, y + r, r, h - 2f * r)
        shapes.circle(x + r, y + r, r, 16)
        shapes.circle(x + w - r, y + r, r, 16)
        shapes.circle(x + r, y + h - r, r, 16)
        shapes.circle(x + w - r, y + h - r, r, 16)
    }

    fun drawModalBackdropAndCard(
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        card: SimRect,
        accentBorder: Color = GameUiPalette.ACCENT_PRIMARY,
    ) {
        enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(leftX, bottomY, worldW, worldH)
        drawRoundedRectFilled(shapes, card.x - 2f, card.y - 2f, card.w + 4f, card.h + 4f, 18f, accentBorder)
        drawRoundedRectFilled(shapes, card.x, card.y, card.w, card.h, 16f, GameUiPalette.SURFACE_CARD)
        shapes.end()
    }

    fun drawButtonFilled(
        shapes: ShapeRenderer,
        rect: SimRect,
        bg: Color,
        radius: Float = 12f,
    ) {
        drawRoundedRectFilled(shapes, rect.x, rect.y, rect.w, rect.h, radius, bg)
    }

    fun drawCenteredText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: CharSequence,
        centerX: Float,
        centerY: Float,
        scale: Float = 1f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, centerX - layout.width * 0.5f, centerY + layout.height * 0.5f)
    }

    fun computeFittedScale(
        font: BitmapFont,
        layout: GlyphLayout,
        text: CharSequence,
        baseScale: Float,
        maxWidth: Float,
        minScale: Float = 0.28f,
    ): Float {
        font.data.setScale(baseScale)
        layout.setText(font, text)
        return if (maxWidth > 0f && layout.width > maxWidth) {
            (baseScale * (maxWidth / layout.width)).coerceAtLeast(minScale)
        } else {
            baseScale
        }
    }

    fun drawFittedCenteredText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: CharSequence,
        centerX: Float,
        centerY: Float,
        scale: Float = 1f,
        maxWidth: Float,
        color: Color = GameUiPalette.TEXT_PRIMARY,
        minScale: Float = 0.28f,
    ) {
        font.color = color
        val fitted = computeFittedScale(font, layout, text, scale, maxWidth, minScale)
        if (fitted != scale) {
            font.data.setScale(fitted)
            layout.setText(font, text)
        }
        font.draw(batch, layout, centerX - layout.width * 0.5f, centerY + layout.height * 0.5f)
    }

    fun drawLeftText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: CharSequence,
        x: Float,
        centerY: Float,
        scale: Float = 1f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, x, centerY + layout.height * 0.5f)
    }

    fun drawFittedLeftText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: CharSequence,
        x: Float,
        centerY: Float,
        scale: Float = 1f,
        maxWidth: Float,
        color: Color = GameUiPalette.TEXT_PRIMARY,
        minScale: Float = 0.28f,
    ) {
        font.color = color
        val fitted = computeFittedScale(font, layout, text, scale, maxWidth, minScale)
        if (fitted != scale) {
            font.data.setScale(fitted)
            layout.setText(font, text)
        }
        font.draw(batch, layout, x, centerY + layout.height * 0.5f)
    }

    fun drawRightText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: CharSequence,
        rightX: Float,
        centerY: Float,
        scale: Float = 1f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, rightX - layout.width, centerY + layout.height * 0.5f)
    }

    fun drawFittedRightText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: CharSequence,
        rightX: Float,
        centerY: Float,
        scale: Float = 1f,
        maxWidth: Float,
        color: Color = GameUiPalette.TEXT_PRIMARY,
        minScale: Float = 0.28f,
    ) {
        font.color = color
        val fitted = computeFittedScale(font, layout, text, scale, maxWidth, minScale)
        if (fitted != scale) {
            font.data.setScale(fitted)
            layout.setText(font, text)
        }
        font.draw(batch, layout, rightX - layout.width, centerY + layout.height * 0.5f)
    }
}
