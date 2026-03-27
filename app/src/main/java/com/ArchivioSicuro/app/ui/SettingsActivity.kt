package com.archiviosicuro.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var app: ArchivioApp

    override fun onCreate(savedInstanceState: Bundle?) {
        app = application as ArchivioApp
        if (app.preferencesManager.isDarkTheme()) setTheme(R.style.Theme_ArchivioSicuro_Dark)
        else setTheme(R.style.Theme_ArchivioSicuro_Light)
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.navigationIcon?.setTint(getColor(R.color.on_primary))

        binding.switchTheme.isChecked = app.preferencesManager.isDarkTheme()
        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            app.preferencesManager.setDarkTheme(isChecked)
            app.isAuthenticated = true
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }

        binding.btnChangePwd.setOnClickListener {
            val current = binding.etCurrentPwd.text.toString()
            val newPwd = binding.etNewPwd.text.toString()
            val confirm = binding.etConfirmPwd.text.toString()
            binding.tilCurrentPwd.error = null
            binding.tilNewPwd.error = null
            binding.tilConfirmPwd.error = null

            when {
                !app.preferencesManager.checkPassword(current) -> {
                    binding.tilCurrentPwd.error = getString(R.string.wrong_current_password)
                }
                newPwd.length < 4 -> {
                    binding.tilNewPwd.error = "Minimo 4 caratteri"
                }
                newPwd != confirm -> {
                    binding.tilConfirmPwd.error = getString(R.string.passwords_dont_match)
                }
                else -> {
                    app.preferencesManager.setPassword(newPwd)
                    Toast.makeText(this, R.string.password_changed, Toast.LENGTH_SHORT).show()
                    binding.etCurrentPwd.text?.clear()
                    binding.etNewPwd.text?.clear()
                    binding.etConfirmPwd.text?.clear()
                }
            }
        }

        binding.btnBackup.setOnClickListener {
            Toast.makeText(this, "Backup archivio in sviluppo", Toast.LENGTH_SHORT).show()
        }
        binding.btnRestore.setOnClickListener {
            Toast.makeText(this, "Ripristino archivio in sviluppo", Toast.LENGTH_SHORT).show()
        }
    }
}