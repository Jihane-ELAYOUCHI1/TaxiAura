package com.example.taximeterpro

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

class LanguageDialogFragment : DialogFragment() {

    private val languages = arrayOf("English", "Français", "العربية")
    private val languageCodes = arrayOf("en", "fr", "ar")

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val currentLanguage = LocaleHelper.getLanguage(requireContext())
        val currentIndex = languageCodes.indexOf(currentLanguage)

        return AlertDialog.Builder(requireContext())
            .setTitle("Select Language / Choisir la langue / اختر اللغة")
            .setSingleChoiceItems(languages, currentIndex) { dialog, which ->
                val selectedLanguage = languageCodes[which]

                // Sauvegarder et appliquer la langue
                LocaleHelper.setLocale(requireContext(), selectedLanguage)

                // Redémarrer l'activité pour appliquer les changements
                val intent = requireActivity().intent
                requireActivity().finish()
                startActivity(intent)

                dialog.dismiss()
            }
            .setNegativeButton("Cancel / Annuler / إلغاء") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
    }
}