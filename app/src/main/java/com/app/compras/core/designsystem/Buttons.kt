package com.app.compras.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.compras.R

/** Smallest height of anything the user has to touch. */
internal val touchHeight = 56.dp
private val shape = RoundedCornerShape(14.dp)
private val inside = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

@Composable
private fun RowScope.Label(text: String, icon: ImageVector?, @DrawableRes drawable: Int?, align: TextAlign = TextAlign.Center) {
    if (icon != null) Icon(icon, contentDescription = null)
    if (drawable != null) Icon(painterResource(drawable), contentDescription = null)
    if (icon != null || drawable != null) Spacer(Modifier.width(12.dp))
    Text(text, style = MaterialTheme.typography.labelLarge, textAlign = align, modifier = Modifier.weight(1f, fill = false))
}

/** The main action. Use only one per screen. */
@Composable
internal fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, @DrawableRes drawable: Int? = null) {
    Button(onClick, modifier.fillMaxWidth().heightIn(min = touchHeight), enabled, shape, contentPadding = inside) { Label(text, icon, drawable) }
}

@Composable
internal fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, @DrawableRes drawable: Int? = null) =
    Outlined(text, onClick, modifier, enabled, icon, drawable, MaterialTheme.colorScheme.primary)

/** For actions that delete. Keep it apart from the others and ask for confirmation. */
@Composable
internal fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) =
    Outlined(text, onClick, modifier, enabled, icon, null, MaterialTheme.colorScheme.error)

@Composable
private fun Outlined(text: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean, icon: ImageVector?, drawable: Int?, color: Color) {
    OutlinedButton(onClick, modifier.fillMaxWidth().heightIn(min = touchHeight), enabled, shape,
        ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, contentColor = color),
        border = BorderStroke(2.dp, if (enabled) color else MaterialTheme.colorScheme.outline), contentPadding = inside) { Label(text, icon, drawable) }
}

@Composable
internal fun BackButton(onClick: () -> Unit, enabled: Boolean = true, text: String = stringResource(R.string.volver)) {
    TextButton(onClick, Modifier.heightIn(min = touchHeight), enabled, contentPadding = PaddingValues(end = 16.dp)) {
        Label(text, Icons.AutoMirrored.Outlined.ArrowBack, null, TextAlign.Start)
    }
}

/** Dialog buttons keep the same reading size and touch height as the rest. */
@Composable
internal fun DialogButton(text: String, onClick: () -> Unit, danger: Boolean = false) {
    TextButton(onClick, Modifier.heightIn(min = touchHeight), colors = ButtonDefaults.textButtonColors(
        contentColor = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)) { Text(text) }
}
