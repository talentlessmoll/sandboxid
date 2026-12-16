package com.hexaro.sandboxid.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.hexaro.sandboxid.model.PersonaStatus
import com.hexaro.sandboxid.service.CopyHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultScreen(
    personas: List<Persona>,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Active, 1 = Burned
    var query by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var epochSec by remember { mutableStateOf(System.currentTimeMillis() / 1000L) }

    LaunchedEffect(Unit) {
        while (true) {
            epochSec = System.currentTimeMillis() / 1000L
            delay(1000L)
        }
    }

    val statusFilter = if (selectedTab == 0) PersonaStatus.ACTIVE else PersonaStatus.BURNED
    val tabPersonas = personas.filter { it.status == statusFilter }
    val allTags = remember(tabPersonas) {
        tabPersonas.flatMap { it.tags + listOfNotNull(it.serviceName.takeIf { s -> s.isNotBlank() }) }
            .distinct()
            .sorted()
    }

    val filtered = tabPersonas.filter { p ->
        val matchesTag = selectedTag == null ||
            p.serviceName.equals(selectedTag, ignoreCase = true) ||
            p.tags.any { it.equals(selectedTag, ignoreCase = true) }
        val q = query.trim()
        val matchesQuery = q.isBlank() ||
            p.serviceName.contains(q, ignoreCase = true) ||
            p.email.contains(q, ignoreCase = true) ||
            p.username.contains(q, ignoreCase = true) ||
            p.fullName.contains(q, ignoreCase = true) ||
            p.tags.any { it.contains(q, ignoreCase = true) }
        matchesTag && matchesQuery
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0; selectedTag = null },
                text = { Text("Active (${personas.count { it.status == PersonaStatus.ACTIVE }})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1; selectedTag = null },
                text = { Text("Burned (${personas.count { it.status == PersonaStatus.BURNED }})") }
            )
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search service, email, handle, tag...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (allTags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTag == null,
                        onClick = { selectedTag = null },
                        label = { Text("All") }
                    )
                    allTags.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) null else tag },
                            label = { Text(tag) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (selectedTab == 0) "No active sandbox identities yet." else "No burned identities.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { p ->
                    val expanded = expandedId == p.id
                    PersonaVaultCard(
                        persona = p,
                        expanded = expanded,
                        epochSec = epochSec,
                        onToggleExpand = { expandedId = if (expanded) null else p.id },
                        onPinCopyBar = { viewModel.pinCopyBar(context, p) },
                        onToggleBurn = { viewModel.toggleBurned(p.id, p.status == PersonaStatus.ACTIVE) },
                        onDelete = { viewModel.deletePersona(p.id) }
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun PersonaVaultCard(
    persona: Persona,
    expanded: Boolean,
    epochSec: Long,
    onToggleExpand: () -> Unit,
    onPinCopyBar: () -> Unit,
    onToggleBurn: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val totp = TotpGenerator.generate(persona.totpSecret, epochSec)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth().clickable { onToggleExpand() }
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = persona.serviceName.ifBlank { persona.preset.label },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = persona.email,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
                IconButton(onClick = { CopyHelper.copy(context, "Email", persona.email) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Email")
                }
            }

            if (persona.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    persona.tags.forEach { tag ->
                        AssistChip(onClick = {}, label = { Text(tag, style = MaterialTheme.typography.labelSmall) })
                    }
                }
            }

            if (totp != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "2FA: ${totp.code} (${totp.secondsRemaining}s)",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { CopyHelper.copy(context, "2FA Code", totp.code) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy 2FA")
                    }
                }
            }

            if (expanded) {
                if (persona.username.isNotBlank()) {
                    CopyRerollRow("Handle", persona.username, mono = true, onCopy = { CopyHelper.copy(context, "Handle", persona.username) })
                }
                if (persona.password.isNotBlank()) {
                    CopyRerollRow("Password", persona.password, mono = true, onCopy = { CopyHelper.copy(context, "Password", persona.password) })
                }
                if (persona.fullName.isNotBlank()) {
                    CopyRerollRow("Name", persona.fullName, onCopy = { CopyHelper.copy(context, "Name", persona.fullName) })
                }
                if (persona.streetAddress.isNotBlank()) {
                    val addr = "${persona.streetAddress}, ${persona.city} ${persona.postalCode}"
                    CopyRerollRow("Address", addr, onCopy = { CopyHelper.copy(context, "Address", addr) })
                }
                if (persona.phone.isNotBlank()) {
                    CopyRerollRow("Phone", persona.phone, mono = true, onCopy = { CopyHelper.copy(context, "Phone", persona.phone) })
                }
                if (persona.bio.isNotBlank()) {
                    CopyRerollRow("Bio", persona.bio, onCopy = { CopyHelper.copy(context, "Bio", persona.bio) })
                }
                persona.trialExpiresAt?.let { exp ->
                    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(exp))
                    Text("Trial expires: $fmt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                persona.customFields.forEach { cf ->
                    CopyRerollRow(cf.key, cf.value, onCopy = { CopyHelper.copy(context, cf.key, cf.value) })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onPinCopyBar, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Bar")
                    }
                    OutlinedButton(onClick = onToggleBurn, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (persona.status == PersonaStatus.ACTIVE) Icons.Default.LocalFireDepartment else Icons.Default.Restore,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (persona.status == PersonaStatus.ACTIVE) "Burn" else "Restore")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }
}
