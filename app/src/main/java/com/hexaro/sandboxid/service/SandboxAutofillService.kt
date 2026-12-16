package com.hexaro.sandboxid.service

import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Intent
import android.os.Build
import android.os.CancellationSignal
import android.os.Parcelable
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.SaveRequest
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import com.hexaro.sandboxid.core.PersonaGenerator
import com.hexaro.sandboxid.data.VaultRepository
import com.hexaro.sandboxid.model.Persona
import com.hexaro.sandboxid.model.PersonaPreset

data class ParsedFields(
    val emailId: AutofillId? = null,
    val usernameId: AutofillId? = null,
    val passwordId: AutofillId? = null,
    val nameId: AutofillId? = null
) {
    fun hasAny(): Boolean = emailId != null || usernameId != null || passwordId != null
}

class SandboxAutofillService : AutofillService() {

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val structure = request.fillContexts.lastOrNull()?.structure ?: run {
            callback.onSuccess(null)
            return
        }

        val fields = parseStructure(structure)
        if (!fields.hasAny()) {
            callback.onSuccess(null)
            return
        }

        val targetPackage = structure.activityComponent?.packageName.orEmpty()
        val repo = VaultRepository.getInstance(this)
        val personas = repo.activePersonasForPackageOrAll(targetPackage).take(8)

        val responseBuilder = FillResponse.Builder()

        // 1. "Generate & Fill New @hexaro.name.ng" dataset
        val genPresentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "✦ Generate & Fill New @hexaro.name.ng")
        }
        val genIntent = Intent(this, AutofillGenerateActivity::class.java).apply {
            putExtra(AutofillGenerateActivity.EXTRA_PACKAGE, targetPackage)
            fields.emailId?.let { putExtra(AutofillGenerateActivity.EXTRA_EMAIL_ID, it as Parcelable) }
            fields.usernameId?.let { putExtra(AutofillGenerateActivity.EXTRA_USERNAME_ID, it as Parcelable) }
            fields.passwordId?.let { putExtra(AutofillGenerateActivity.EXTRA_PASSWORD_ID, it as Parcelable) }
            fields.nameId?.let { putExtra(AutofillGenerateActivity.EXTRA_NAME_ID, it as Parcelable) }
        }
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val genPi = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            genIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
        )
        val genDataset = Dataset.Builder(genPresentation).apply {
            fields.emailId?.let { setValue(it, null) }
            fields.usernameId?.let { setValue(it, null) }
            fields.passwordId?.let { setValue(it, null) }
            fields.nameId?.let { setValue(it, null) }
            setAuthentication(genPi.intentSender)
        }.build()
        responseBuilder.addDataset(genDataset)

        // 2. Existing saved active personas
        personas.forEach { persona ->
            buildDatasetForPersona(persona, fields)?.let { responseBuilder.addDataset(it) }
        }

        // 3. Offer SaveInfo for manual signups
        val saveIds = listOfNotNull(fields.emailId, fields.usernameId, fields.passwordId).toTypedArray()
        if (saveIds.isNotEmpty() && fields.passwordId != null) {
            responseBuilder.setSaveInfo(
                SaveInfo.Builder(
                    SaveInfo.SAVE_DATA_TYPE_PASSWORD or SaveInfo.SAVE_DATA_TYPE_EMAIL_ADDRESS,
                    saveIds
                ).build()
            )
        }

        callback.onSuccess(responseBuilder.build())
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess()
            return
        }
        val values = extractValues(structure)
        val email = values.email.orEmpty()
        val username = values.username.orEmpty()
        val password = values.password.orEmpty()
        if (email.isBlank() && username.isBlank()) {
            callback.onSuccess()
            return
        }
        val pkg = structure.activityComponent?.packageName.orEmpty()
        val repo = VaultRepository.getInstance(this)
        val existing = repo.personas.value.firstOrNull {
            (email.isNotBlank() && it.email.equals(email, ignoreCase = true)) ||
                (pkg.isNotBlank() && it.packageName == pkg && it.username == username)
        }
        if (existing != null) {
            repo.savePersona(existing.copy(password = password.ifBlank { existing.password }))
        } else {
            val base = PersonaGenerator.generatePersona(
                preset = PersonaPreset.MINIMAL,
                serviceName = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                packageName = pkg,
                isEmailUsed = { repo.isEmailUsed(it) },
                isHandleUsed = { repo.isHandleUsed(it) }
            )
            repo.savePersona(
                base.copy(
                    email = email.ifBlank { base.email },
                    username = username.ifBlank { base.username },
                    password = password.ifBlank { base.password }
                )
            )
        }
        callback.onSuccess()
    }

    private fun buildDatasetForPersona(persona: Persona, fields: ParsedFields): Dataset? {
        val title = buildString {
            append(persona.serviceName.ifBlank { "SandboxID" })
            append(" • ")
            append(persona.email.ifBlank { persona.username })
        }
        val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, title)
        }
        val builder = Dataset.Builder(presentation)
        var hasValue = false
        fields.emailId?.let {
            if (persona.email.isNotBlank()) {
                builder.setValue(it, AutofillValue.forText(persona.email))
                hasValue = true
            }
        }
        fields.usernameId?.let {
            val userVal = persona.username.ifBlank { persona.email }
            if (userVal.isNotBlank()) {
                builder.setValue(it, AutofillValue.forText(userVal))
                hasValue = true
            }
        }
        fields.passwordId?.let {
            if (persona.password.isNotBlank()) {
                builder.setValue(it, AutofillValue.forText(persona.password))
                hasValue = true
            }
        }
        fields.nameId?.let {
            if (persona.fullName.isNotBlank()) {
                builder.setValue(it, AutofillValue.forText(persona.fullName))
            }
        }
        return if (hasValue) builder.build() else null
    }

    private fun parseStructure(structure: AssistStructure): ParsedFields {
        var emailId: AutofillId? = null
        var usernameId: AutofillId? = null
        var passwordId: AutofillId? = null
        var nameId: AutofillId? = null

        fun visit(node: AssistStructure.ViewNode) {
            val id = node.autofillId
            if (id != null && node.autofillType != View.AUTOFILL_TYPE_NONE) {
                val hints = node.autofillHints?.map { it.lowercase() }.orEmpty()
                val hintText = listOfNotNull(node.hint, node.idEntry, node.text?.toString())
                    .joinToString(" ")
                    .lowercase()
                val inputType = node.inputType
                val isPasswordInput = (inputType and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT &&
                    ((inputType and InputType.TYPE_MASK_VARIATION) in listOf(
                        InputType.TYPE_TEXT_VARIATION_PASSWORD,
                        InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                        InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    ))
                val isEmailInput = (inputType and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT &&
                    ((inputType and InputType.TYPE_MASK_VARIATION) in listOf(
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                        InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                    ))

                when {
                    View.AUTOFILL_HINT_PASSWORD in hints || isPasswordInput || "password" in hintText || "pass" in hintText -> {
                        if (passwordId == null) passwordId = id
                    }
                    View.AUTOFILL_HINT_EMAIL_ADDRESS in hints || isEmailInput || "email" in hintText || "e-mail" in hintText -> {
                        if (emailId == null) emailId = id
                    }
                    View.AUTOFILL_HINT_USERNAME in hints || "username" in hintText || "handle" in hintText || "login" in hintText -> {
                        if (usernameId == null) usernameId = id
                    }
                    View.AUTOFILL_HINT_NAME in hints || "full name" in hintText || "fullname" in hintText -> {
                        if (nameId == null) nameId = id
                    }
                }
            }
            for (i in 0 until node.childCount) {
                visit(node.getChildAt(i))
            }
        }

        for (i in 0 until structure.windowNodeCount) {
            visit(structure.getWindowNodeAt(i).rootViewNode)
        }
        return ParsedFields(emailId, usernameId, passwordId, nameId)
    }

    private data class ExtractedValues(
        val email: String? = null,
        val username: String? = null,
        val password: String? = null
    )

    private fun extractValues(structure: AssistStructure): ExtractedValues {
        var email: String? = null
        var username: String? = null
        var password: String? = null

        fun visit(node: AssistStructure.ViewNode) {
            val valText = node.autofillValue?.takeIf { it.isText }?.textValue?.toString()
            if (!valText.isNullOrBlank()) {
                val hints = node.autofillHints?.map { it.lowercase() }.orEmpty()
                val hintText = listOfNotNull(node.hint, node.idEntry).joinToString(" ").lowercase()
                when {
                    View.AUTOFILL_HINT_PASSWORD in hints || "pass" in hintText -> password = valText
                    View.AUTOFILL_HINT_EMAIL_ADDRESS in hints || "@" in valText || "email" in hintText -> email = valText
                    View.AUTOFILL_HINT_USERNAME in hints || "user" in hintText -> username = valText
                }
            }
            for (i in 0 until node.childCount) visit(node.getChildAt(i))
        }

        for (i in 0 until structure.windowNodeCount) {
            visit(structure.getWindowNodeAt(i).rootViewNode)
        }
        return ExtractedValues(email, username, password)
    }
}
