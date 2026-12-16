package com.hexaro.sandboxid.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.hexaro.sandboxid.model.CustomField
import com.hexaro.sandboxid.model.Persona
import com.hexaro.sandboxid.model.PersonaPreset
import com.hexaro.sandboxid.model.PersonaRegion
import com.hexaro.sandboxid.model.PersonaStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class VaultDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    private val json = Json { ignoreUnknownKeys = true }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE personas (
                id TEXT PRIMARY KEY,
                service_name TEXT NOT NULL,
                package_name TEXT NOT NULL,
                tags_json TEXT NOT NULL,
                preset TEXT NOT NULL,
                region TEXT NOT NULL,
                status TEXT NOT NULL,
                full_name TEXT NOT NULL,
                display_name TEXT NOT NULL,
                email TEXT NOT NULL,
                username TEXT NOT NULL,
                password TEXT NOT NULL,
                totp_secret TEXT NOT NULL,
                birthday TEXT NOT NULL,
                bio TEXT NOT NULL,
                company TEXT NOT NULL,
                role TEXT NOT NULL,
                street_address TEXT NOT NULL,
                city TEXT NOT NULL,
                postal_code TEXT NOT NULL,
                phone TEXT NOT NULL,
                trial_expires_at INTEGER,
                notes TEXT NOT NULL,
                custom_fields_json TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_personas_status ON personas(status)")
        db.execSQL("CREATE INDEX idx_personas_package ON personas(package_name)")
        db.execSQL(
            """
            CREATE TABLE used_aliases (
                email TEXT PRIMARY KEY,
                username TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial version 1
    }

    fun upsertPersona(persona: Persona) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put("id", persona.id)
                put("service_name", persona.serviceName)
                put("package_name", persona.packageName)
                put("tags_json", json.encodeToString(persona.tags))
                put("preset", persona.preset.name)
                put("region", persona.region.name)
                put("status", persona.status.name)
                put("full_name", persona.fullName)
                put("display_name", persona.displayName)
                put("email", persona.email)
                put("username", persona.username)
                put("password", persona.password)
                put("totp_secret", persona.totpSecret)
                put("birthday", persona.birthday)
                put("bio", persona.bio)
                put("company", persona.company)
                put("role", persona.role)
                put("street_address", persona.streetAddress)
                put("city", persona.city)
                put("postal_code", persona.postalCode)
                put("phone", persona.phone)
                if (persona.trialExpiresAt != null) put("trial_expires_at", persona.trialExpiresAt) else putNull("trial_expires_at")
                put("notes", persona.notes)
                put("custom_fields_json", json.encodeToString(persona.customFields))
                put("created_at", persona.createdAt)
                put("updated_at", persona.updatedAt)
            }
            db.insertWithOnConflict("personas", null, values, SQLiteDatabase.CONFLICT_REPLACE)

            if (persona.email.isNotBlank()) {
                val aliasValues = ContentValues().apply {
                    put("email", persona.email.lowercase())
                    put("username", persona.username.lowercase())
                    put("created_at", persona.createdAt)
                }
                db.insertWithOnConflict("used_aliases", null, aliasValues, SQLiteDatabase.CONFLICT_IGNORE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deletePersona(id: String) {
        writableDatabase.delete("personas", "id = ?", arrayOf(id))
    }

    fun getAllPersonas(): List<Persona> {
        val list = mutableListOf<Persona>()
        readableDatabase.rawQuery("SELECT * FROM personas ORDER BY updated_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val tagsStr = c.getString(c.getColumnIndexOrThrow("tags_json"))
                val customStr = c.getString(c.getColumnIndexOrThrow("custom_fields_json"))
                val trialIdx = c.getColumnIndexOrThrow("trial_expires_at")
                val trialExpires = if (c.isNull(trialIdx)) null else c.getLong(trialIdx)
                list += Persona(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    serviceName = c.getString(c.getColumnIndexOrThrow("service_name")),
                    packageName = c.getString(c.getColumnIndexOrThrow("package_name")),
                    tags = runCatching { json.decodeFromString<List<String>>(tagsStr) }.getOrDefault(emptyList()),
                    preset = runCatching { PersonaPreset.valueOf(c.getString(c.getColumnIndexOrThrow("preset"))) }.getOrDefault(PersonaPreset.SOCIAL),
                    region = runCatching { PersonaRegion.valueOf(c.getString(c.getColumnIndexOrThrow("region"))) }.getOrDefault(PersonaRegion.NG),
                    status = runCatching { PersonaStatus.valueOf(c.getString(c.getColumnIndexOrThrow("status"))) }.getOrDefault(PersonaStatus.ACTIVE),
                    fullName = c.getString(c.getColumnIndexOrThrow("full_name")),
                    displayName = c.getString(c.getColumnIndexOrThrow("display_name")),
                    email = c.getString(c.getColumnIndexOrThrow("email")),
                    username = c.getString(c.getColumnIndexOrThrow("username")),
                    password = c.getString(c.getColumnIndexOrThrow("password")),
                    totpSecret = c.getString(c.getColumnIndexOrThrow("totp_secret")),
                    birthday = c.getString(c.getColumnIndexOrThrow("birthday")),
                    bio = c.getString(c.getColumnIndexOrThrow("bio")),
                    company = c.getString(c.getColumnIndexOrThrow("company")),
                    role = c.getString(c.getColumnIndexOrThrow("role")),
                    streetAddress = c.getString(c.getColumnIndexOrThrow("street_address")),
                    city = c.getString(c.getColumnIndexOrThrow("city")),
                    postalCode = c.getString(c.getColumnIndexOrThrow("postal_code")),
                    phone = c.getString(c.getColumnIndexOrThrow("phone")),
                    trialExpiresAt = trialExpires,
                    notes = c.getString(c.getColumnIndexOrThrow("notes")),
                    customFields = runCatching { json.decodeFromString<List<CustomField>>(customStr) }.getOrDefault(emptyList()),
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                    updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                )
            }
        }
        return list
    }

    fun getAllUsedEmails(): Set<String> {
        val set = HashSet<String>()
        readableDatabase.rawQuery("SELECT email FROM used_aliases", null).use { c ->
            while (c.moveToNext()) set += c.getString(0).lowercase()
        }
        return set
    }

    fun getAllUsedUsernames(): Set<String> {
        val set = HashSet<String>()
        readableDatabase.rawQuery("SELECT username FROM used_aliases", null).use { c ->
            while (c.moveToNext()) set += c.getString(0).lowercase()
        }
        return set
    }

    fun recordUsedEmail(email: String, username: String = "") {
        val values = ContentValues().apply {
            put("email", email.lowercase())
            put("username", username.lowercase())
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("used_aliases", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    companion object {
        private const val DB_NAME = "sandboxid_vault.db"
        private const val DB_VERSION = 1
    }
}
