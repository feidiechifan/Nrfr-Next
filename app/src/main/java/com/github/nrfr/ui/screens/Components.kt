package com.github.nrfr.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.github.nrfr.R
import com.github.nrfr.ui.theme.LocalMiuix

internal val colors @Composable get() = MaterialTheme.colorScheme
internal val miui @Composable get() = LocalMiuix.current

@Composable
internal fun Page(
    title: String, back: (() -> Unit)? = null, settings: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit
) {
    val compact = LocalConfiguration.current.screenHeightDp < 480 ||
        WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val separateTitle = (miui && !compact) || (actions != null &&
        LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale < 390)
    val buttons: @Composable () -> Unit = {
        if (footer != null) Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(if (miui) 14.dp else 6.dp),
            content = footer
        )
    }
    Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().imePadding().wrapContentWidth().widthIn(max = 680.dp)
            .padding(horizontal = if (miui) 18.dp else 20.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                if (back != null) IconButton(onClick = back) {
                    Icon(Icons.Default.ArrowBack, stringResource(R.string.back))
                }
                if (!separateTitle) Text(title, Modifier.weight(1f), fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                else Spacer(Modifier.weight(1f))
                actions?.invoke(this)
                if (settings != null) IconButton(onClick = settings) {
                    Icon(Icons.Default.Settings, stringResource(R.string.settings))
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
                if (separateTitle) Text(title, Modifier.padding(start = 6.dp, bottom = 16.dp),
                    fontSize = if (miui) 34.sp else 26.sp, lineHeight = 40.sp,
                    fontWeight = if (miui) FontWeight.Medium else FontWeight.Bold)
                body()
                if (compact) buttons()
            }
            if (!compact) buttons()
        }
    }
}

@Composable
internal fun Heading(title: String) {
    Text(title, Modifier.padding(start = 10.dp, top = 19.dp, bottom = 9.dp),
        color = if (miui) colors.onSurfaceVariant else colors.primary,
        fontSize = if (miui) 14.sp else 15.sp, fontWeight = if (miui) FontWeight.Normal else FontWeight.Bold)
}

@Composable
internal fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (miui) 20.dp else 28.dp))
        .background(if (miui) colors.surface else Color.Transparent),
        verticalArrangement = Arrangement.spacedBy(if (miui) 0.dp else 3.dp), content = content)
}

@Composable
internal fun Item(
    label: String, value: String = "", selected: Boolean? = null, icon: ImageVector? = null,
    expanded: Boolean? = null, onClick: (() -> Unit)? = null
) {
    val config = LocalConfiguration.current
    val inline = miui && config.screenWidthDp / config.fontScale >= 370
    val active = selected == true || expanded == true
    val bg by animateColorAsState(if (miui) colors.surface else if (active) colors.primaryContainer
        else colors.surfaceVariant, label = "row")
    val ink = if (active && miui) colors.primary else if (active) colors.onPrimaryContainer else colors.onSurface
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (miui) 0.dp else 6.dp))
        .background(bg)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
        .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
        .heightIn(min = if (selected != null) 54.dp else if (miui) 62.dp else 68.dp).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icon != null && !miui) Icon(icon, null, tint = ink)
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, color = ink, fontWeight = if (miui) FontWeight.Normal else FontWeight.Medium)
            if (!inline && value.isNotEmpty()) Text(value, color = colors.onSurfaceVariant, fontSize = 14.sp)
        }
        if (inline && value.isNotEmpty()) Text(value, Modifier.weight(1f), textAlign = TextAlign.End,
            color = colors.onSurfaceVariant, fontSize = 14.sp)
        when {
            selected != null -> if (miui) {
                if (selected) Icon(Icons.Default.Check, null, tint = colors.primary)
            } else RadioButton(selected, onClick = null)
            expanded != null -> {
                val angle by animateFloatAsState(if (expanded) 180f else 0f, label = "picker")
                Icon(Icons.Default.KeyboardArrowDown, null, Modifier.rotate(angle), tint = ink)
            }
            else -> Icon(Icons.Default.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun Action(text: String, modifier: Modifier, enabled: Boolean = true,
                    secondary: Boolean = false, onClick: () -> Unit) {
    Button(onClick, modifier.heightIn(min = if (miui) 52.dp else 58.dp), enabled,
        shape = if (miui) RoundedCornerShape(16.dp) else CircleShape,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        colors = if (secondary) ButtonDefaults.buttonColors(
            containerColor = if (miui) colors.surfaceVariant else colors.tertiaryContainer,
            contentColor = if (miui) colors.onSurface else colors.onTertiaryContainer
        ) else ButtonDefaults.buttonColors()) {
        Text(text, textAlign = TextAlign.Center, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
