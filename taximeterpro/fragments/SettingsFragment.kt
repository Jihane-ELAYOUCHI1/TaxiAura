package com.example.taximeterpro.fragments

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.taximeterpro.MainActivity
import com.example.taximeterpro.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.*

class SettingsFragment : Fragment() {

    private lateinit var switchNotifications: SwitchMaterial
    private lateinit var btnLogout: MaterialButton
    private lateinit var layoutLanguage: LinearLayout
    private lateinit var layoutProfile: LinearLayout
    private lateinit var tvDriverNameDisplay: TextView
    private lateinit var ivDriverPhoto: ImageView
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var profilePreferences: SharedPreferences

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_edit_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedPreferences = requireContext().getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
        profilePreferences = requireContext().getSharedPreferences("DriverProfile", Context.MODE_PRIVATE)

        switchNotifications = view.findViewById(R.id.switchNotifications)
        btnLogout = view.findViewById(R.id.btnLogout)
        layoutLanguage = view.findViewById(R.id.layoutLanguage)
        layoutProfile = view.findViewById(R.id.layoutProfile)
        tvDriverNameDisplay = view.findViewById(R.id.tvDriverNameDisplay)
        ivDriverPhoto = view.findViewById(R.id.ivDriverPhoto)

        // Charger et afficher le nom et la photo du chauffeur
        loadDriverProfile()

        // Charger l'état des notifications
        val notificationsEnabled = sharedPreferences.getBoolean("notifications_enabled", true)
        switchNotifications.isChecked = notificationsEnabled

        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("notifications_enabled", isChecked).apply()
            val message = if (isChecked)
                getString(R.string.notifications_enabled)
            else
                getString(R.string.notifications_disabled)
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }

        layoutLanguage.setOnClickListener {
            showLanguageDialog()
        }

        layoutProfile.setOnClickListener {
            // Navigation vers le fragment de profil
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.nav_host_fragment, DriverProfileFragment())
                .addToBackStack(null)
                .commit()
        }

        btnLogout.setOnClickListener {
            logout()
        }
    }

    override fun onResume() {
        super.onResume()
        // Recharger le profil quand on revient sur ce fragment
        loadDriverProfile()
    }

    private fun loadDriverProfile() {
        val isLoggedIn = profilePreferences.getBoolean("isLoggedIn", false)

        if (isLoggedIn) {
            val prenom = profilePreferences.getString("prenom", "") ?: ""
            val nom = profilePreferences.getString("nom", "") ?: ""
            val fullName = "$prenom $nom".trim()

            // Afficher le nom
            tvDriverNameDisplay.text = if (fullName.isNotEmpty()) {
                fullName
            } else {
                getString(R.string.driver_name_default)
            }

            // Charger et afficher la photo
            val imageString = profilePreferences.getString("profile_image", null)
            if (imageString != null && imageString.isNotEmpty()) {
                try {
                    val bitmap = base64ToBitmap(imageString)
                    ivDriverPhoto.setImageBitmap(bitmap)
                } catch (e: Exception) {
                    e.printStackTrace()
                    ivDriverPhoto.setImageResource(R.drawable.ic_driver)
                }
            } else {
                ivDriverPhoto.setImageResource(R.drawable.ic_driver)
            }
        } else {
            tvDriverNameDisplay.text = getString(R.string.driver_name_default)
            ivDriverPhoto.setImageResource(R.drawable.ic_driver)
        }
    }

    // Convertir Base64 en Bitmap
    private fun base64ToBitmap(base64String: String): Bitmap {
        val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    }

    private fun showLanguageDialog() {
        val languages = arrayOf(
            getString(R.string.language_english),
            getString(R.string.language_french),
            getString(R.string.language_arabic)
        )
        val languageCodes = arrayOf("en", "fr", "ar")

        val currentLanguage = sharedPreferences.getString("app_language", "en") ?: "en"
        val currentIndex = languageCodes.indexOf(currentLanguage)

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.choose_language))
            .setSingleChoiceItems(languages, currentIndex) { dialog, which ->
                val selectedLanguage = languageCodes[which]

                if (selectedLanguage != currentLanguage) {
                    // Sauvegarder la langue sélectionnée
                    sharedPreferences.edit().putString("app_language", selectedLanguage).apply()

                    // Changer la langue de l'application
                    setLocale(selectedLanguage)

                    Toast.makeText(
                        requireContext(),
                        "${getString(R.string.language_changed)}: ${languages[which]}",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Redémarrer l'activité pour appliquer les changements
                    dialog.dismiss()
                    restartActivity()
                } else {
                    dialog.dismiss()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun setLocale(languageCode: String) {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)

        val config = Configuration()
        config.setLocale(locale)

        requireContext().resources.updateConfiguration(
            config,
            requireContext().resources.displayMetrics
        )
    }

    private fun restartActivity() {
        val intent = Intent(requireContext(), MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }

    private fun logout() {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.logout_title))
            .setMessage(getString(R.string.logout_confirmation))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                // Effacer les données du profil
                profilePreferences.edit().clear().apply()

                Toast.makeText(
                    requireContext(),
                    getString(R.string.logout_success),
                    Toast.LENGTH_SHORT
                ).show()

                // Mettre à jour l'affichage
                loadDriverProfile()

                // Navigation vers le fragment de login
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.nav_host_fragment, DriverProfileFragment())
                    .commit()
            }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }
}