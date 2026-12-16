package com.hexaro.sandboxid.service

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.autofill.Dataset
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import com.hexaro.sandboxid.core.PersonaGenerator
import com.hexaro.sandboxid.data.VaultRepository
import com.hexaro.sandboxid.model.PersonaPreset

class AutofillGenerateActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pkg = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val emailId = parcelableExtra<AutofillId>(EXTRA_EMAIL_ID)
        val usernameId = parcelableExtra<AutofillId>(EXTRA_USERNAME_ID)
        val passwordId = parcelableExtra<AutofillId>(EXTRA_PASSWORD_ID)
        val nameId = parcelableExtra<AutofillId>(EXTRA_NAME_ID)

        val repo = VaultRepository.getInstance(this)
        val serviceLabel = pkg.substringAfterLast('.')
            .takeIf { it.isNotBlank() }
            ?.replaceFirstChar { it.uppercase() }
            ?: "Web / App"

        val persona = PersonaGenerator.generatePersona(
            preset = PersonaPreset.SOCIAL,
            serviceName = serviceLabel,
            packageName = pkg,
            tags = listOf("Autofill", serviceLabel),
            isEmailUsed = { repo.isEmailUsed(it) },
            isHandleUsed = { repo.isHandleUsed(it) }
        )
        repo.savePersona(persona)

        val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "${persona.serviceName} • ${persona.email}")
        }
        val datasetBuilder = Dataset.Builder(presentation)
        emailId?.let { datasetBuilder.setValue(it, AutofillValue.forText(persona.email)) }
        usernameId?.let { datasetBuilder.setValue(it, AutofillValue.forText(persona.username)) }
        passwordId?.let { datasetBuilder.setValue(it, AutofillValue.forText(persona.password)) }
        nameId?.let { datasetBuilder.setValue(it, AutofillValue.forText(persona.fullName)) }

        val reply = Intent().apply {
            putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, datasetBuilder.build())
        }
        setResult(RESULT_OK, reply)
        finish()
    }

    @Suppress("DEPRECATION")
    private inline fun <reified T> parcelableExtra(key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(key, T::class.java)
        } else {
            intent.getParcelableExtra(key)
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_EMAIL_ID = "extra_email_id"
        const val EXTRA_USERNAME_ID = "extra_username_id"
        const val EXTRA_PASSWORD_ID = "extra_password_id"
        const val EXTRA_NAME_ID = "extra_name_id"
    }
}
