package org.fossify.phone.activities

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.widget.doAfterTextChanged
import org.fossify.phone.R
import org.fossify.phone.helpers.AutoAnswerPolicy
import org.fossify.phone.helpers.AutoAnswerSettings

class AutoAnswerSettingsActivity : SimpleActivity() {
    private lateinit var preferences: AutoAnswerSettings
    private lateinit var toggle: SwitchCompat
    private lateinit var status: TextView
    private lateinit var numberInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = AutoAnswerSettings(this)
        val padding = (20 * resources.displayMetrics.density).toInt()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }
        val scroll = ScrollView(this).apply { addView(content) }
        setContentView(scroll)
        setupEdgeToEdge(padTopSystem = listOf(content), padBottomSystem = listOf(scroll))
        fun label(resource: Int) = TextView(this).apply {
            setText(resource)
            textSize = 18f
            setPadding(0, padding / 2, 0, padding / 2)
            content.addView(this)
        }
        label(R.string.auto_answer_title).textSize = 24f
        label(R.string.auto_answer_description)
        numberInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_PHONE
            setText(preferences.number)
            setHint(R.string.auto_answer_number)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        }
        content.addView(numberInput)
        content.addView(Button(this).apply {
            setText(R.string.auto_answer_save)
            setOnClickListener {
                val raw = numberInput.text.toString()
                val normalized = AutoAnswerPolicy.normalize(raw)
                if (raw.isNotBlank() && normalized == null) {
                    numberInput.error = getString(R.string.auto_answer_invalid_number)
                } else {
                    preferences.saveNumber(normalized.orEmpty())
                    numberInput.setText(preferences.number)
                    refresh()
                }
            }
        })
        toggle = SwitchCompat(this).apply {
            setText(R.string.auto_answer_enabled)
            setPadding(0, padding, 0, padding)
            setOnCheckedChangeListener { _, checked -> preferences.enabled = checked }
        }
        content.addView(toggle)
        numberInput.doAfterTextChanged {
            preferences.enabled = false
            toggle.isChecked = false
            toggle.isEnabled = false
        }
        status = label(R.string.auto_answer_status_none)
        content.addView(Button(this).apply {
            setText(R.string.auto_answer_default_apps)
            setOnClickListener { startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
        })
        label(R.string.auto_answer_restore)
        content.addView(Button(this).apply {
            setText(R.string.auto_answer_back)
            setOnClickListener { finish() }
        })
    }

    override fun onResume() {
        super.onResume()
        if (::toggle.isInitialized) refresh()
    }

    private fun refresh() {
        val roleHeld = Build.VERSION.SDK_INT >= 34 &&
            getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)
        toggle.isEnabled = roleHeld && AutoAnswerPolicy.normalize(preferences.number) != null &&
            AutoAnswerPolicy.normalize(numberInput.text.toString()) == preferences.number
        toggle.isChecked = preferences.enabled
        status.setText(if (!roleHeld) R.string.auto_answer_need_role else when (preferences.lastResult) {
            "answered" -> R.string.auto_answer_status_answered
            "speaker" -> R.string.auto_answer_status_speaker
            "failed" -> R.string.auto_answer_status_failed
            else -> R.string.auto_answer_status_none
        })
    }
}
