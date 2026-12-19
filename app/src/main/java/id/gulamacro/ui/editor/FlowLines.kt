package id.gulamacro.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How far each branch moves to the right of the steps around it. */
val BRANCH_INDENT = 20.dp

private val RAIL_X = 12.dp
private val LINE_WIDTH = 2.dp
private val TOUCH_TARGET = 48.dp

private fun DrawScope.dashes() = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))

/** The line that joins the steps of a list; cards lie on top of it. It ends at the middle of the last row. */
fun Modifier.rail(color: Color, startInset: Dp = 0.dp, dashed: Boolean = false) = drawBehind {
    drawLine(
        color = color,
        start = Offset(RAIL_X.toPx(), startInset.toPx()),
        end = Offset(RAIL_X.toPx(), size.height - (TOUCH_TARGET / 2).toPx()),
        strokeWidth = LINE_WIDTH.toPx(),
        pathEffect = if (dashed) dashes() else null,
    )
}

/** Puts a title next to the rail, with a dot on the rail. */
fun Modifier.railStop(color: Color) = drawBehind {
    drawCircle(color, radius = 5.dp.toPx(), center = Offset(RAIL_X.toPx(), size.height / 2))
}.padding(start = 28.dp)

/** Joins a branch title to the rail of the list the branch belongs to. */
fun Modifier.branchLine(color: Color, dashed: Boolean) = drawBehind {
    drawLine(
        color = color,
        start = Offset((RAIL_X - BRANCH_INDENT).toPx(), size.height / 2),
        end = Offset(RAIL_X.toPx(), size.height / 2),
        strokeWidth = LINE_WIDTH.toPx(),
        pathEffect = if (dashed) dashes() else null,
    )
}

/** A "+" on the rail; the whole row reacts to touch. */
@Composable
fun InsertPoint(description: String, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = TOUCH_TARGET)
        .clickable(role = Role.Button, onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(
        modifier = Modifier
            .size(RAIL_X * 2)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .border(LINE_WIDTH, MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Add, description, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

/** Takes the place of the first card while a list is empty. */
@Composable
fun EmptyStep(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.primary
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = TOUCH_TARGET)
            .clip(shape)
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(shape.topStart.toPx(size, this)),
                    style = Stroke(width = LINE_WIDTH.toPx(), pathEffect = dashes()),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = color)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}
