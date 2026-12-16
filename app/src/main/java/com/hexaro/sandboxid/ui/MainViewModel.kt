package com.hexaro.sandboxid.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hexaro.sandboxid.core.HexVaultCrypto
import com.hexaro.sandboxid.core.PersonaGenerator
import com.hexaro.sandboxid.data.VaultRepository
import com.hexaro.sandboxid.model.CustomField
import com.hexaro.sandboxid.model.Persona
import com.hexaro.sandboxid.model.PersonaPreset
import com.hexaro.sandboxid.service.CopyHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = VaultRepository.getInstance(application)
    val personas: StateFlow<List<Persona>> = repo.personas

    private val _scratchpad = MutableStateFlow(createFreshScratchpad(PersonaPreset.SOCIAL))
    val scratchpad: StateFlow<Persona> = _scratchpad.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private fun createFreshScratchpad(preset: PersonaPreset): Persona {
        return PersonaGenerator.generatePersona(
            preset = preset,
            isEmailUsed = { repo.isEmailUsed(it) },
            isHandleUsed = { repo.isHandleUsed(it) }
        )
    }

    fun selectPreset(preset: PersonaPreset) {
        val current = _scratchpad.value
        val fresh = createFreshScratchpad(preset)
        _scratchpad.value = fresh.copy(
            serviceName = current.serviceName,
            tags = current.tags.filter { it !in PersonaPreset.entries.map { p -> p.label } } + preset.label
        )
    }

    fun rerollAll() {
        val current = _scratchpad.value
        val fresh = createFreshScratchpad(current.preset)
        _scratchpad.value = fresh.copy(
            serviceName = current.serviceName,
            tags = current.tags
        )
    }

    fun rerollEmail() {
        val current = _scratchpad.value
        val parts = current.fullName.split(" ", limit = 2)
        val first = parts.getOrElse(0) { "alex" }
        val last = parts.getOrElse(1) { "cole" }
        val newEmail = PersonaGenerator.generateUniqueEmail(first, last) { repo.isEmailUsed(it) }
        _scratchpad.value = current.copy(email = newEmail)
    }

    fun rerollHandle() {
        val current = _scratchpad.value
        val parts = current.fullName.split(" ", limit = 2)
        val first = parts.getOrElse(0) { "user" }
        val last = parts.getOrElse(1) { "id" }
        val newHandle = PersonaGenerator.generateUniqueHandle(first, last) { repo.isHandleUsed(it) }
        _scratchpad.value = current.copy(username = newHandle)
    }

    fun rerollPassword() {
        val current = _scratchpad.value
        val len = if (current.preset == PersonaPreset.SAAS) 20 else 16
        _scratchpad.value = current.copy(password = PersonaGenerator.generatePassword(len))
    }

    fun updateScratchpad(transform: (Persona) -> Persona) {
        _scratchpad.value = transform(_scratchpad.value)
    }

    fun setTrialDays(days: Int?) {
        val expires = days?.let { System.currentTimeMillis() + TimeUnit.DAYS.toMillis(it.toLong()) }
        _scratchpad.value = _scratchpad.value.copy(trialExpiresAt = expires)
    }

    fun addCustomField(key: String, value: String) {
        if (key.isBlank() || value.isBlank()) return
        val current = _scratchpad.value
        _scratchpad.value = current.copy(customFields = current.customFields + CustomField(key.trim(), value.trim()))
    }

    fun removeCustomField(index: Int) {
        val current = _scratchpad.value
        val updated = current.customFields.toMutableList().also {
            if (index in it.indices) it.removeAt(index)
        }
        _scratchpad.value = current.copy(customFields = updated)
    }

    fun saveScratchpad(pinCopyBar: Boolean = false) {
        val toSave = _scratchpad.value
        repo.savePersona(toSave)
        if (pinCopyBar) {
            CopyHelper.showCopyBarNotification(getApplication(), toSave)
        }
        _statusMessage.value = "Saved ${toSave.email} to Vault"
        _scratchpad.value = createFreshScratchpad(toSave.preset)
    }

    fun toggleBurned(id: String, burned: Boolean) {
        repo.setBurned(id, burned)
    }

    fun deletePersona(id: String) {
        repo.deletePersona(id)
    }

    fun updateExistingPersona(persona: Persona) {
        repo.savePersona(persona)
    }

    fun pinCopyBar(context: Context, persona: Persona) {
        CopyHelper.showCopyBarNotification(context, persona)
    }

    fun exportVault(uri: Uri, password: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val backup = repo.exportBackup()
                    val encrypted = HexVaultCrypto.encryptBackup(backup, password)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(encrypted.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output file")
                    backup.personas.size
                }
            }
            _statusMessage.value = result.fold(
                onSuccess = { count -> "Exported $count personas to .hexvault" },
                onFailure = { err -> "Export failed: ${err.message}" }
            )
        }
    }

    fun importVault(uri: Uri, password: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("Cannot open .hexvault file")
                    val backup = HexVaultCrypto.decryptBackup(raw, password)
                    repo.importBackup(backup, replaceExisting = false)
                    backup.personas.size
                }
            }
            _statusMessage.value = result.fold(
                onSuccess = { count -> "Imported $count personas from .hexvault" },
                onFailure = { err -> "Import failed: ${err.message}" }
            )
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }
}
