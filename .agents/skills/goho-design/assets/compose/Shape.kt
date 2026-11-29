package com.adamaho.goho.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object GohoShapes {
    val statusCard = RoundedCornerShape(32.dp)
    val sheet = RoundedCornerShape(28.dp)
    val heldRow = RoundedCornerShape(14.dp)
    val field = RoundedCornerShape(14.dp)
    val button = RoundedCornerShape(20.dp)
    val buttonSmall = RoundedCornerShape(16.dp)
    val thumb = RoundedCornerShape(8.dp)
    val cover = RoundedCornerShape(8.dp)
    val card = RoundedCornerShape(20.dp)
    val fab = RoundedCornerShape(24.dp)
    val tag = RoundedCornerShape(4.dp)
    val pill = RoundedCornerShape(percent = 50)
    val navBar = RoundedCornerShape(percent = 50) // Section navigation pill and its highlight.
    val recipeSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

internal val GohoMaterialShapes =
    Shapes(
        extraSmall = GohoShapes.thumb,
        small = GohoShapes.thumb,
        medium = GohoShapes.card,
        large = GohoShapes.card,
        extraLarge = GohoShapes.card,
    )
