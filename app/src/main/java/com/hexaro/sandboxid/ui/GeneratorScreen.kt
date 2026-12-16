package com.hexaro.sandboxid.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hexaro.sandboxid.core.TotpGenerator
import com.hexaro.sandboxid.model.Persona
import com.hexaro.sandboxid.model.PersonaPreset
import com.hexaro.sandboxid.service.CopyHelper
import kotlinx.coroutines.delay

@Composable
fun GeneratorScreen(
    persona: Persona,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var tagsInput by remember(persona.id) { mutableStateOf(persona.tags.joinToString(", ")) }
    var customKey by remember { mutableStateOf("") }
    var customVal by remember { mutableStateOf("") }
    var epochSec by remember { mutableStateOf(System.currentTimeMillis() / 1000L) }

    LaunchedEffect(persona.totpSecret) {
        if (persona.totpSecret.isNotBlank()) {
            while (true) {
                epochSec = System.currentTimeMillis() / 1000L
                delay(1000L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Scratchpad Generator", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Region: ${persona.region.label} • @hexaro.name.ng", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { viewModel.rerollAll() }) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Reroll")
            }
        }

        // Preset selector
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PersonaPreset.entries.forEach { preset ->
                FilterChip(
                    selected = persona.preset == preset,
                    onClick = { viewModel.selectPreset(preset) },
                    label = { Text(preset.label) }
                )
            }
        }

        // Core Credentials Card
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CopyRerollRow(
                    label = "Email",
                    value = persona.email,
                    mono = true,
                    onCopy = { CopyHelper.copy(context, "Email", persona.email) },
                    onReroll = { viewModel.rerollEmail() }
                )
                CopyRerollRow(
                    label = "Handle",
                    value = persona.username,
                    mono = true,
                    onCopy = { CopyHelper.copy(context, "Handle", persona.username) },
                    onReroll = { viewModel.rerollHandle() }
                )
                CopyRerollRow(
                    label = "Password",
                    value = persona.password,
                    mono = true,
                    onCopy = { CopyHelper.copy(context, "Password", persona.password) },
                    onReroll = { viewModel.rerollPassword() }
                )

                if (persona.fullName.isNotBlank()) {
                    CopyRerollRow(
                        label = "Full Name",
                        value = persona.fullName,
                        onCopy = { CopyHelper.copy(context, "Full Name", persona.fullName) }
                    )
                }
                if (persona.birthday.isNotBlank()) {
                    CopyRerollRow(
                        label = "Birthday",
                        value = persona.birthday,
                        onCopy = { CopyHelper.copy(context, "Birthday", persona.birthday) }
                    )
                }
                if (persona.bio.isNotBlank()) {
                    CopyRerollRow(
                        label = "Bio",
                        value = persona.bio,
                        onCopy = { CopyHelper.copy(context, "Bio", persona.bio) }
                    )
                }
                if (persona.company.isNotBlank()) {
                    CopyRerollRow(
                        label = "Company / Role",
                        value = "${persona.company} — ${persona.role}",
                        onCopy = { CopyHelper.copy(context, "Company", persona.company) }
                    )
                }
                if (persona.streetAddress.isNotBlank()) {
                    val addr = "${persona.streetAddress}, ${persona.city} ${persona.postalCode}"
                    CopyRerollRow(
                        label = "Address",
                        value = addr,
                        onCopy = { CopyHelper.copy(context, "Address", addr) }
                    )
                }
                if (persona.phone.isNotBlank()) {
                    CopyRerollRow(
                        label = "Phone",
                        value = persona.phone,
                        mono = true,
                        onCopy = { CopyHelper.copy(context, "Phone", persona.phone) }
                    )
                }
            }
        }

        // Service & Tags
        OutlinedTextField(
            value = persona.serviceName,
            onValueChange = { v -> viewModel.updateScratchpad { it.copy(serviceName = v) } },
            label = { Text("Used For / Service (e.g. Instagram, Vercel, Cursor)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = tagsInput,
            onValueChange = { v ->
                tagsInput = v
                val parsed = v.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                viewModel.updateScratchpad { it.copy(tags = parsed) }
            },
            label = { Text("Tags (comma-separated for filtering)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // 2FA TOTP Secret
        OutlinedTextField(
            value = persona.totpSecret,
            onValueChange = { v -> viewModel.updateScratchpad { it.copy(totpSecret = v) } },
            label = { Text("2FA TOTP Secret or otpauth:// URI (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        val totp = TotpGenerator.generate(persona.totpSecret, epochSec)
        if (totp != null) {
            CopyRerollRow(
                label = "Live 2FA (${totp.secondsRemaining}s)",
                value = totp.code,
                mono = true,
                onCopy = { CopyHelper.copy(context, "2FA Code", totp.code) }
            )
        }

        // Trial Expiry Quick Chips
        Text("Trial Expiry Reminder", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 14, 30).forEach { days ->
                FilterChip(
                    selected = persona.trialExpiresAt != null,
                    onClick = { viewModel.setTrialDays(days) },
                    label = { Text("${days}d") }
                )
            }
            if (persona.trialExpiresAt != null) {
                FilterChip(
                    selected = false,
                    onClick = { viewModel.setTrialDays(null) },
                    label = { Text("Clear") }
                )
            }
        }

        // Custom Fields
        Text("Custom Fields", style = MaterialTheme.typography.labelLarge)
        persona.customFields.forEachIndexed { idx, cf ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("${cf.key}: ${cf.value}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = { CopyHelper.copy(context, cf.key, cf.value) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                }
                IconButton(onClick = { viewModel.removeCustomField(idx) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = customKey,
                onValueChange = { customKey = it },
                label = { Text("Key") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = customVal,
                onValueChange = { customVal = it },
                label = { Text("Value") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                viewModel.addCustomField(customKey, customVal)
                customKey = ""
                customVal = ""
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Field")
            }
        }

        // Save Actions
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { viewModel.saveScratchpad(pinCopyBar = false) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Save to Vault")
            }
            OutlinedButton(
                onClick = { viewModel.saveScratchpad(pinCopyBar = true) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Save + Copy Bar")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun CopyRerollRow(
    label: String,
    value: String,
    mono: Boolean = false,
    onCopy: () -> Unit,
    onReroll: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default
            )
        }
        if (onReroll != null) {
            IconButton(onClick = onReroll) {
                Icon(Icons.Default.Refresh, contentDescription = "Reroll $label")
            }
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label")
        }
    }
}
