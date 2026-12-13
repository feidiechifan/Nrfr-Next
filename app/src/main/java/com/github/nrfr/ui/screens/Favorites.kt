package com.github.nrfr.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import com.github.nrfr.R
import com.github.nrfr.data.Profile
import com.github.nrfr.data.Profiles
import com.github.nrfr.model.SimCardInfo

@Composable
internal fun Favorites(store: Profiles, card: SimCardInfo, busy: Boolean,
                       applyProfile: (Profile) -> Unit) {
    val slot = card.slot
    var items by remember(slot) { mutableStateOf(store.list(slot)) }
    var editing by remember(slot) { mutableStateOf<Int?>(null) }
    var deleting by remember(slot) { mutableStateOf<Int?>(null) }
    fun save(updated: List<Profile>) {
        items = updated.sortedByDescending { it.pinned }
        store.save(slot, items)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.favorites, slot), Modifier.weight(1f).padding(start = 8.dp),
            fontWeight = FontWeight.SemiBold)
        TextButton(enabled = !busy, onClick = { editing = items.size }) {
            Icon(Icons.Default.Add, null)
            Text(stringResource(R.string.add_profile))
        }
    }
    if (items.isEmpty()) {
        Text(stringResource(R.string.profile_help), Modifier.padding(horizontal = 8.dp),
            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    key(slot) {
        val columns = if (miui) 1 else 2
        val height = 60.dp + (44 * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)).dp
        Column(verticalArrangement = Arrangement.spacedBy(if (miui) 4.dp else 8.dp)) {
            items.indices.chunked(columns).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { index ->
                        val profile = items[index]
                        var menu by remember(profile) { mutableStateOf(false) }
                        val active = profile.matches(card)
                        Surface(Modifier.weight(1f).then(if (miui) Modifier else Modifier.height(height)),
                            shape = RoundedCornerShape(if (miui) 16.dp else 22.dp),
                            color = (if (active) colors.primaryContainer else colors.surface).homeSurface()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (miui) {
                                    Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable(enabled = !busy) {
                                        applyProfile(profile)
                                    }.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        if (profile.pinned) Icon(Icons.Default.Star, stringResource(R.string.pin),
                                            Modifier.size(16.dp), tint = colors.primary)
                                        if (profile.country.isNotEmpty()) Text(profile.country, fontWeight = FontWeight.Bold)
                                        Text(profile.carrier, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                        if (active) Icon(Icons.Default.Check, stringResource(R.string.current), tint = colors.primary)
                                    }
                                } else Column(Modifier.weight(1f).fillMaxHeight().clickable(enabled = !busy) { applyProfile(profile) }
                                    .padding(start = 10.dp), verticalArrangement = Arrangement.Center) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (profile.pinned) Icon(Icons.Default.Star, stringResource(R.string.pin), Modifier.size(14.dp), tint = colors.primary)
                                        if (active) Icon(Icons.Default.Check, stringResource(R.string.current), Modifier.size(14.dp), tint = colors.primary)
                                        if (profile.country.isNotEmpty()) Text(profile.country, fontWeight = FontWeight.Bold,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (profile.carrier.isNotEmpty()) Text(profile.carrier, style = MaterialTheme.typography.bodySmall,
                                        maxLines = if (profile.country.isEmpty()) 2 else 1, overflow = TextOverflow.Ellipsis)
                                }
                                Box {
                                    IconButton({ menu = true }, Modifier.size(48.dp), enabled = !busy) {
                                        Icon(Icons.Default.MoreVert, stringResource(R.string.manage))
                                    }
                                    DropdownMenu(menu, { menu = false }) {
                                        DropdownMenuItem(text = { Text(stringResource(R.string.edit)) },
                                            onClick = { menu = false; editing = index })
                                        DropdownMenuItem(text = { Text(stringResource(if (profile.pinned) R.string.unpin else R.string.pin)) },
                                            onClick = {
                                                menu = false
                                                save(items.toMutableList().apply { set(index, profile.copy(pinned = !profile.pinned)) })
                                            })
                                        for (step in listOf(-1, 1)) {
                                            val target = index + step
                                            DropdownMenuItem(text = { Text(stringResource(
                                                if (step < 0) R.string.earlier else R.string.later)) },
                                                enabled = items.getOrNull(target)?.pinned == profile.pinned, onClick = {
                                                    menu = false
                                                    save(items.toMutableList().apply { add(target, removeAt(index)) })
                                                })
                                        }
                                        DropdownMenuItem(text = { Text(stringResource(R.string.delete), color = colors.error) },
                                            onClick = { menu = false; deleting = index })
                                    }
                                }
                            }
                        }
                    }
                    if (pair.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    store.recent(slot)?.let {
        Text(stringResource(R.string.recent, it.label), Modifier.padding(start = 8.dp, top = 6.dp),
            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    editing?.let { index ->
        val original = items.getOrNull(index) ?: store.recent(slot)?.copy(pinned = false) ?: Profile.from(card)
        var value by remember(index, slot) { mutableStateOf(original) }
        val duplicate = items.withIndex().any { it.index != index && it.value.copy(pinned = value.pinned) == value }
        AlertDialog(onDismissRequest = { editing = null },
            title = { Text(stringResource(if (index == items.size) R.string.add_profile else R.string.edit)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ProfileFields(value, original = original) { value = it }
                    Text(stringResource(when {
                        duplicate -> R.string.duplicate
                        !value.valid -> R.string.invalid
                        else -> R.string.profile_fields
                    }), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(enabled = value.valid && !duplicate, onClick = {
                    save(items.toMutableList().apply { if (index == size) add(value) else set(index, value) })
                    editing = null
                }) { Text(stringResource(R.string.store)) }
            },
            dismissButton = { TextButton({ editing = null }) { Text(stringResource(R.string.cancel)) } })
    }
    deleting?.let { index ->
        AlertDialog(onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_question, items[index].label)) },
            confirmButton = { TextButton({
                save(items.toMutableList().apply { removeAt(index) })
                deleting = null
            }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ deleting = null }) { Text(stringResource(R.string.cancel)) } })
    }
}
