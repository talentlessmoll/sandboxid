package com.hexaro.sandboxid.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.autofill.AutofillManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.hexaro.sandboxid.model.Persona
import com.hexaro.sandboxid.model.PersonaStatus

@Composable
fun SettingsScreen(
    personas: List<Persona>,
    onRequestExport: (password: String) -> Unit,
    onRequestImport: (password: String) -> Unit
) {
    val context = LocalContext.current
    val autofillMgr = remember { context.getSystemService(AutofillManager::class.java) }
    val isAutofillEnabled = autofillMgr?.hasEnabledAutofillServices() == true

    var showPasswordDialog by remember { mutableStateOf<String?>(null) } // "export" or "import"
    var vaultPassword by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Autofill & Vault Backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // Stats
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Vault Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Active Identities: ${personas.count { it.status == PersonaStatus.ACTIVE }}")
                Text("Burned Identities: ${personas.count { it.status == PersonaStatus.BURNED }}")
                Text("Domain: @hexaro.name.ng (collision guard active)")
            }
        }

        // Autofill Card
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Android AutofillService", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (isAutofillEnabled) {
                        "Enabled — SandboxID can generate & fill new @hexaro.name.ng accounts or existing logins."
                    } else {
                        "Not set as default. Enable SandboxID in Android Autofill Settings to use Generate & Fill inside apps and browsers."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = {
                    val intent = Intent("android.settings.REQUEST_SET_DEFAULT_AUTOFILL_SERVICE").apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                }) {
                    Icon(Icons.Default.Key, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAutofillEnabled) "Autofill Settings" else "Enable SandboxID Autofill")
                }
            }
        }

        // .hexvault Encrypted Backup Card
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Encrypted .hexvault Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Export or restore all personas and used-alias history in a password-encrypted AES-256-GCM .hexvault file.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { vaultPassword = ""; showPasswordDialog = "export" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = { vaultPassword = ""; showPasswordDialog = "import" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Import")
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    if (showPasswordDialog != null) {
        val mode = showPasswordDialog!!
        AlertDialog(
            onDismissRequest = { showPasswordDialog = null },
            title = { Text(if (mode == "export") "Encrypt .hexvault Backup" else "Decrypt .hexvault Backup") },
            text = {
                OutlinedTextField(
                    value = vaultPassword,
                    onValueChange = { vaultPassword = it },
                    label = { Text("Backup Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = vaultPassword.isNotBlank(),
                    onClick = {
                        val pw = vaultPassword
                        showPasswordDialog = null
                        if (mode == "export") onRequestExport(pw) else onRequestImport(pw)
                    }
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
