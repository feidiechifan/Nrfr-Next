package com.github.nrfr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import com.github.nrfr.manager.PermissionMode
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.nrfr.R

@Composable
fun ShizukuNotReadyScreen(access: com.github.nrfr.AccessState, settings: () -> Unit) {
    val root = access.mode == PermissionMode.Root
    Page(stringResource(R.string.app_name), home = true, settings = settings, actions = {
        PermissionSelector(access.mode, access.busy, access::select)
    }) {
        if (access.busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.loading), Modifier.padding(vertical = 18.dp))
            return@Page
        }
        PermissionNotice(
            title = stringResource(R.string.permission),
            message = stringResource(access.failure ?: R.string.permission_help),
            retry = stringResource(if (root) R.string.use_root else R.string.retry_shizuku),
            onRetry = { access.refresh(true) },
            alternative = stringResource(if (root) R.string.compat else R.string.use_root),
            onSwitch = { access.select(if (root) PermissionMode.Shizuku else PermissionMode.Root) }
        )
    }
}

@Composable
internal fun PermissionSelector(mode: PermissionMode, busy: Boolean, onMode: (PermissionMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = !busy,
            colors = ButtonDefaults.textButtonColors(containerColor = colors.surface)) {
            if (LocalConfiguration.current.screenWidthDp / LocalConfiguration.current.fontScale > 350)
                Icon(Icons.Default.Lock, stringResource(R.string.permission), Modifier.size(16.dp))
            Text(mode.name, Modifier.padding(start = 6.dp))
            Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            listOf(PermissionMode.Root, PermissionMode.Shizuku).forEach { option ->
                DropdownMenuItem(text = { Text(option.name) }, onClick = {
                    expanded = false
                    if (mode != option) onMode(option)
                })
            }
        }
    }
}

@Composable
internal fun PermissionNotice(
    title: String,
    message: String,
    retry: String,
    onRetry: () -> Unit,
    alternative: String?,
    onSwitch: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(if (miui) 20.dp else 28.dp),
        color = (if (miui) colors.surface else colors.primaryContainer).homeSurface(),
        contentColor = colors.onSurface
    ) {
        Column(Modifier.fillMaxWidth().padding(if (miui) 18.dp else 22.dp),
            verticalArrangement = Arrangement.spacedBy(if (miui) 10.dp else 12.dp)) {
            if (miui) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Lock, null, Modifier.size(20.dp), tint = colors.primary)
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Icon(Icons.Default.Lock, null, Modifier.size(32.dp), tint = colors.primary)
                Text(title, style = MaterialTheme.typography.headlineSmall)
            }
            Text(message, style = MaterialTheme.typography.bodyLarge)
        }
    }
    Spacer(Modifier.height(if (miui) 14.dp else 18.dp))
    Action(retry, Modifier.fillMaxWidth(), onClick = onRetry)
    if (alternative != null) {
        Spacer(Modifier.height(10.dp))
        Action(alternative, Modifier.fillMaxWidth(), secondary = true, onClick = onSwitch)
    }
}
