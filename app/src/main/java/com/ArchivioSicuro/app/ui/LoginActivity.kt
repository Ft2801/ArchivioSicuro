package com.archiviosicuro.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import com.archiviosicuro.app.ArchivioApp
import com.archiviosicuro.app.R
import com.archiviosicuro.app.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var app: ArchivioApp

    override fun onCreate(savedInstanceState: Bundle?) {
        app = application as ArchivioApp
        if (app.preferencesManager.isDarkTheme()) {
            setTheme(R.style.Theme_ArchivioSicuro_Dark)
        } else {
            setTheme(R.style.Theme_ArchivioSicuro_Light)
        }
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else false
        }

        binding.btnLogin.setOnClickListener { attemptLogin() }
    }

    private fun attemptLogin() {
        val password = binding.etPassword.text.toString()
        if (app.preferencesManager.checkPassword(password)) {
            app.isAuthenticated = true
            app.lastForegroundTime = System.currentTimeMillis() // ← aggiungi questa riga
            binding.tvError.visibility = View.GONE
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        } else {
            binding.tvError.text = getString(R.string.wrong_password)
            binding.tvError.visibility = View.VISIBLE
            binding.etPassword.text?.clear()
        }
    }
}