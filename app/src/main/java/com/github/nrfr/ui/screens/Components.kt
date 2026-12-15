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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.github.nrfr.R
import com.github.nrfr.ui.theme.Display
import com.github.nrfr.ui.theme.LocalAppearance
import com.github.nrfr.ui.theme.LocalMiuix

internal val colors @Composable get() = MaterialTheme.colorScheme
internal val miui @Composable get() = LocalMiuix.current

@Composable
internal fun Page(
    title: String, home: Boolean = false, back: (() -> Unit)? = null, settings: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit
) {
    val narrow = LocalConfiguration.current.screenWidthDp / LocalConfiguration.current.fontScale < 365
    val gutter = if (miui) 18.dp else 20.dp
    val buttons: @Composable () -> Unit = {
        if (footer != null) Row(
            Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = 6.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(if (miui) 14.dp else 6.dp),
            content = footer
        )
    }
    Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().imePadding().wrapContentWidth().widthIn(max = 680.dp)) {
            // Match the gear's visual inset, including while the settings button is busy.
            val start = if (back == null) gutter + 14.dp else gutter
            Row(Modifier.fillMaxWidth().padding(start = start, end = gutter).heightIn(min = 64.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (back != null) IconButton(onClick = back) {
                    Icon(Icons.Default.ArrowBack, stringResource(R.string.back))
                }
                Text(title, Modifier.weight(1f), fontSize = if (narrow && actions != null) 18.sp else if (miui) 22.sp else 24.sp,
                    lineHeight = 26.sp, fontWeight = if (miui) FontWeight.Medium else FontWeight.Bold)
                actions?.invoke(this)
                if (settings != null) IconButton(onClick = settings) {
                    Box {
                        Icon(Icons.Default.Settings, stringResource(R.string.settings))
                        if (LocalUpdates.current.available) Box(Modifier.align(Alignment.TopEnd)
                            .size(9.dp).background(Color(0xFFE53935), CircleShape))
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (home) HomeArt()
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = gutter, vertical = 10.dp)) {
                    body()
                }
            }
            buttons()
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
internal fun Group(home: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (miui) 20.dp else 28.dp))
        .background(when {
            !miui -> Color.Transparent
            !home -> colors.surface
            LocalAppearance.current.display == Display.Black -> colors.surface.copy(alpha = .35f)
            else -> colors.surface.homeSurface()
        }),
        verticalArrangement = Arrangement.spacedBy(if (miui) 0.dp else 3.dp), content = content)
}

@Composable
internal fun Item(
    label: String, value: String = "", selected: Boolean? = null, icon: ImageVector? = null,
    expanded: Boolean? = null, home: Boolean = false, onClick: (() -> Unit)? = null
) {
    val config = LocalConfiguration.current
    val inline = selected == null && miui && config.screenWidthDp / config.fontScale >= 370
    val active = selected == true || expanded == true
    val bg by animateColorAsState(if (miui) colors.surface else if (active) colors.primaryContainer
        else colors.surfaceVariant, label = "row")
    val ink = if (active && miui) colors.primary else if (active) colors.onPrimaryContainer else colors.onSurface
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (miui) 0.dp else 6.dp))
        .background(if (!home) bg else if (miui) Color.Transparent else bg.homeSurface())
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
        .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
        .heightIn(min = if (selected != null) 54.dp else if (miui) 62.dp else 68.dp).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icon != null && !miui) Icon(icon, null, tint = ink)
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, color = ink, fontWeight = if (miui) FontWeight.Normal else FontWeight.Medium)
            if (!inline && value.isNotEmpty()) Text(value, color = colors.onSurfaceVariant,
                fontSize = if (selected == null) 14.sp else 13.sp,
                lineHeight = if (selected == null) 24.sp else 18.sp)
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
