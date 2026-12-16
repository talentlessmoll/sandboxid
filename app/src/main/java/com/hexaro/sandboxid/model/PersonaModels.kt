package com.hexaro.sandboxid.model

import kotlinx.serialization.Serializable

@Serializable
enum class PersonaPreset(val label: String) {
    SOCIAL("Social Media"),
    SAAS("Dev / SaaS / Trial"),
    SHOPPING("Shopping / Form"),
    MINIMAL("Minimal / Quick")
}

@Serializable
enum class PersonaRegion(val label: String, val code: String) {
    NG("Nigeria", "NG"),
    US("United States", "US"),
    UK("United Kingdom", "UK"),
    CA("Canada", "CA"),
    DE("Germany", "DE")
}

@Serializable
enum class PersonaStatus {
    ACTIVE,
    BURNED
}

@Serializable
data class CustomField(
    val key: String,
    val value: String
)

@Serializable
data class Persona(
    val id: String,
    val serviceName: String = "",
    val packageName: String = "",
    val tags: List<String> = emptyList(),
    val preset: PersonaPreset = PersonaPreset.SOCIAL,
    val region: PersonaRegion = PersonaRegion.NG,
    val status: PersonaStatus = PersonaStatus.ACTIVE,
    val fullName: String = "",
    val displayName: String = "",
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val totpSecret: String = "",
    val birthday: String = "",
    val bio: String = "",
    val company: String = "",
    val role: String = "",
    val streetAddress: String = "",
    val city: String = "",
    val postalCode: String = "",
    val phone: String = "",
    val trialExpiresAt: Long? = null,
    val notes: String = "",
    val customFields: List<CustomField> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class HexVaultBackup(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val personas: List<Persona>,
    val usedEmails: List<String>
)
