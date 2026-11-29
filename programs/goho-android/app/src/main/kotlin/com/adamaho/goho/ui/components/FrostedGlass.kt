package com.adamaho.goho.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import com.adamaho.goho.theme.GohoColors
import com.adamaho.goho.theme.GohoSpacing

/** Content recorded by [backdropSource] for [frostedGlass] surfaces drawn above it to blur. */
class Backdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var coordinates: LayoutCoordinates? = null
}

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** Draws this content as usual while recording it into [backdrop]. */
fun Modifier.backdropSource(backdrop: Backdrop): Modifier = onPlaced {
    backdrop.coordinates = it
}
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

/**
 * Frosted glass: the part of [backdrop] behind this surface, blurred and clipped to [shape], under
 * the translucent `glass` tint and a `glassRing` hairline. [backdrop] must not contain this
 * surface.
 */
fun Modifier.frostedGlass(backdrop: Backdrop, shape: Shape, colors: GohoColors): Modifier =
    this.then(FrostedGlassElement(backdrop, shape))
        .background(colors.glass, shape)
        .border(GohoSpacing.hairline, colors.glassRing, shape)

private data class FrostedGlassElement(val backdrop: Backdrop, val shape: Shape) :
    ModifierNodeElement<FrostedGlassNode>() {
    override fun create() = FrostedGlassNode(backdrop, shape)

    override fun InspectorInfo.inspectableProperties() {
        name = "frostedGlass"
        properties["shape"] = shape
    }

    override fun update(node: FrostedGlassNode) {
        node.backdrop = backdrop
        node.shape = shape
        node.invalidateDraw()
    }
}

private class FrostedGlassNode(var backdrop: Backdrop, var shape: Shape) :
    Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var blurred: GraphicsLayer? = null
    private var coordinates: LayoutCoordinates? = null
    private val toSurface = Matrix()

    override fun onAttach() {
        blurred = requireGraphicsContext().createGraphicsLayer().apply { clip = true }
    }

    override fun onDetach() {
        blurred?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        blurred = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        val layer = blurred
        val source = backdrop.coordinates
        val surface = coordinates
        if (layer != null && source?.isAttached == true && surface?.isAttached == true) {
            // Includes the surface's own scale while it fades in or out.
            toSurface.reset()
            surface.transformFrom(source, toSurface)
            if (layer.renderEffect == null) {
                val radius = GohoSpacing.glassBlur.toPx()
                layer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            }
            layer.record { withTransform({ transform(toSurface) }) { drawLayer(backdrop.layer) } }
            clipPath(
                Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@draw)) },
            ) {
                drawLayer(layer)
            }
        }
        drawContent()
    }
}
