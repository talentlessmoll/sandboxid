package com.hexaro.sandboxid

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.hexaro.sandboxid.ui.GeneratorScreen
import com.hexaro.sandboxid.ui.MainViewModel
import com.hexaro.sandboxid.ui.SettingsScreen
import com.hexaro.sandboxid.ui.VaultScreen
import com.hexaro.sandboxid.ui.theme.SandboxIDTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }

        setContent {
            SandboxIDTheme {
                val personas by viewModel.personas.collectAsState()
                val scratchpad by viewModel.scratchpad.collectAsState()
                val statusMsg by viewModel.statusMessage.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }
                var tab by remember { mutableIntStateOf(0) }
                var pendingPassword by remember { mutableStateOf("") }

                val exportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/octet-stream")
                ) { uri ->
                    if (uri != null && pendingPassword.isNotBlank()) {
                        viewModel.exportVault(uri, pendingPassword)
                        pendingPassword = ""
                    }
                }

                val importLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null && pendingPassword.isNotBlank()) {
                        viewModel.importVault(uri, pendingPassword)
                        pendingPassword = ""
                    }
                }

                LaunchedEffect(statusMsg) {
                    statusMsg?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearMessage()
                    }
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = tab == 0,
                                onClick = { tab = 0 },
                                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                                label = { Text("Generate") }
                            )
                            NavigationBarItem(
                                selected = tab == 1,
                                onClick = { tab = 1 },
                                icon = { Icon(Icons.Default.FolderShared, contentDescription = null) },
                                label = { Text("Vault") }
                            )
                            NavigationBarItem(
                                selected = tab == 2,
                                onClick = { tab = 2 },
                                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                label = { Text("Tools") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (tab) {
                            0 -> GeneratorScreen(persona = scratchpad, viewModel = viewModel)
                            1 -> VaultScreen(personas = personas, viewModel = viewModel)
                            2 -> SettingsScreen(
                                personas = personas,
                                onRequestExport = { pw ->
                                    pendingPassword = pw
                                    exportLauncher.launch("sandboxid-backup.hexvault")
                                },
                                onRequestImport = { pw ->
                                    pendingPassword = pw
                                    importLauncher.launch(arrayOf("*/*"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
