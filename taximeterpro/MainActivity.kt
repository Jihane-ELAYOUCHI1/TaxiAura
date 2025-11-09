package com.example.taximeterpro

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.util.*

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Charger la langue sauvegardée (langue par défaut: anglais)
        loadLocale()

        // Cacher l'ActionBar si présente
        supportActionBar?.hide()

        // Cacher la Status Bar
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN

        setContentView(R.layout.activity_main)

        try {
            val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

            // Récupérer le NavHostFragment
            val navHostFragment = supportFragmentManager
                .findFragmentById(R.id.nav_host_fragment) as? NavHostFragment

            if (navHostFragment != null) {
                val navController = navHostFragment.navController
                bottomNav.setupWithNavController(navController)
            } else {
                Log.e("MainActivity", "NavHostFragment not found!")
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Error setting up navigation", e)
            e.printStackTrace()
        }
    }

    private fun loadLocale() {
        val sharedPreferences = getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
        // Langue par défaut: anglais
        val language = sharedPreferences.getString("app_language", "en") ?: "en"

        val locale = Locale(language)
        Locale.setDefault(locale)

        val config = Configuration()
        config.setLocale(locale)

        baseContext.resources.updateConfiguration(
            config,
            baseContext.resources.displayMetrics
        )
    }

    override fun attachBaseContext(newBase: Context?) {
        val sharedPreferences = newBase?.getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
        // Langue par défaut: anglais
        val language = sharedPreferences?.getString("app_language", "en") ?: "en"

        val locale = Locale(language)
        Locale.setDefault(locale)

        val config = Configuration(newBase?.resources?.configuration)
        config.setLocale(locale)

        val context = newBase?.createConfigurationContext(config)
        super.attachBaseContext(context)
    }
}