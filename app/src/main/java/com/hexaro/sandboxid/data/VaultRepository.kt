package com.hexaro.sandboxid.data

import android.content.Context
import com.hexaro.sandboxid.model.HexVaultBackup
import com.hexaro.sandboxid.model.Persona
import com.hexaro.sandboxid.model.PersonaStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VaultRepository private constructor(context: Context) {
    private val db = VaultDatabase(context)
    private val _personas = MutableStateFlow(db.getAllPersonas())
    val personas: StateFlow<List<Persona>> = _personas.asStateFlow()

    fun refresh() {
        _personas.value = db.getAllPersonas()
    }

    fun savePersona(persona: Persona) {
        db.upsertPersona(persona.copy(updatedAt = System.currentTimeMillis()))
        refresh()
    }

    fun setBurned(id: String, burned: Boolean) {
        val target = _personas.value.firstOrNull { it.id == id } ?: return
        val newStatus = if (burned) PersonaStatus.BURNED else PersonaStatus.ACTIVE
        db.upsertPersona(target.copy(status = newStatus, updatedAt = System.currentTimeMillis()))
        refresh()
    }

    fun deletePersona(id: String) {
        db.deletePersona(id)
        refresh()
    }

    fun isEmailUsed(email: String): Boolean {
        val lower = email.lowercase()
        return db.getAllUsedEmails().contains(lower) ||
            _personas.value.any { it.email.equals(lower, ignoreCase = true) }
    }

    fun isHandleUsed(handle: String): Boolean {
        val lower = handle.lowercase()
        return db.getAllUsedUsernames().contains(lower) ||
            _personas.value.any { it.username.equals(lower, ignoreCase = true) }
    }

    fun activePersonasForPackageOrAll(packageName: String?): List<Persona> {
        val active = db.getAllPersonas().filter { it.status == PersonaStatus.ACTIVE }
        if (packageName.isNullOrBlank()) return active
        val exact = active.filter {
            it.packageName.equals(packageName, ignoreCase = true) ||
                packageName.contains(it.serviceName, ignoreCase = true) && it.serviceName.isNotBlank()
        }
        val others = active.filterNot { it in exact }
        return exact + others
    }

    fun exportBackup(): HexVaultBackup {
        return HexVaultBackup(
            personas = db.getAllPersonas(),
            usedEmails = db.getAllUsedEmails().sorted()
        )
    }

    fun importBackup(backup: HexVaultBackup, replaceExisting: Boolean = false) {
        if (replaceExisting) {
            db.getAllPersonas().forEach { db.deletePersona(it.id) }
        }
        backup.usedEmails.forEach { db.recordUsedEmail(it) }
        backup.personas.forEach { db.upsertPersona(it) }
        refresh()
    }

    companion object {
        @Volatile
        private var instance: VaultRepository? = null

        fun getInstance(context: Context): VaultRepository {
            return instance ?: synchronized(this) {
                instance ?: VaultRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
