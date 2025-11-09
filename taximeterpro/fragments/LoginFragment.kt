package com.example.taximeterpro.fragments

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.taximeterpro.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream

class DriverProfileFragment : Fragment() {

    private lateinit var sharedPreferences: SharedPreferences

    // Vues Login
    private lateinit var etNom: TextInputEditText
    private lateinit var etPrenom: TextInputEditText
    private lateinit var etAge: TextInputEditText
    private lateinit var etPermis: TextInputEditText
    private lateinit var etMatricule: TextInputEditText
    private lateinit var btnSave: MaterialButton
    private lateinit var ivProfilePicLogin: ImageView

    // Vues Profil
    private lateinit var profileCard: View
    private lateinit var loginCard: View
    private lateinit var ivQrCode: ImageView
    private lateinit var ivProfilePicProfile: ImageView
    private lateinit var tvDriverName: TextView
    private lateinit var tvDriverAge: TextView
    private lateinit var tvDriverLicense: TextView
    private lateinit var tvDriverMatricule: TextView
    private lateinit var btnLogout: MaterialButton

    private var selectedImageBitmap: Bitmap? = null

    // Launcher pour sélectionner une image
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = MediaStore.Images.Media.getBitmap(
                    requireActivity().contentResolver,
                    it
                )
                selectedImageBitmap = bitmap
                ivProfilePicLogin.setImageBitmap(bitmap)
                Toast.makeText(
                    requireContext(),
                    "Photo sélectionnée",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(
                    requireContext(),
                    "Erreur lors du chargement de l'image",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Launcher pour demander la permission
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            openImagePicker()
        } else {
            Toast.makeText(
                requireContext(),
                "Permission refusée",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.profile_fragment_layout, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedPreferences = requireContext().getSharedPreferences("DriverProfile", Context.MODE_PRIVATE)

        // Initialisation des vues Login
        etNom = view.findViewById(R.id.etNom)
        etPrenom = view.findViewById(R.id.etPrenom)
        etAge = view.findViewById(R.id.etAge)
        etPermis = view.findViewById(R.id.etPermis)
        etMatricule = view.findViewById(R.id.etMatricule)
        btnSave = view.findViewById(R.id.btnSave)
        loginCard = view.findViewById(R.id.loginCard)
        ivProfilePicLogin = view.findViewById(R.id.ivProfilePicLogin)

        // Initialisation des vues Profil
        profileCard = view.findViewById(R.id.profileCard)
        ivQrCode = view.findViewById(R.id.ivQrCode)
        ivProfilePicProfile = view.findViewById(R.id.ivProfilePicProfile)
        tvDriverName = view.findViewById(R.id.tvDriverName)
        tvDriverAge = view.findViewById(R.id.tvDriverAge)
        tvDriverLicense = view.findViewById(R.id.tvDriverLicense)
        tvDriverMatricule = view.findViewById(R.id.tvDriverMatricule)
        btnLogout = view.findViewById(R.id.btnLogout)

        // Vérifier si un profil existe
        checkLoginStatus()

        // Clic sur l'image pour sélectionner une photo (Login)
        ivProfilePicLogin.setOnClickListener {
            checkPermissionAndPickImage()
        }

        // Bouton Enregistrer
        btnSave.setOnClickListener {
            saveDriverProfile()
        }

        // Bouton Déconnexion
        btnLogout.setOnClickListener {
            logout()
        }
    }

    private fun checkPermissionAndPickImage() {
        // Pour Android 13+ (API 33+), utiliser READ_MEDIA_IMAGES
        val permission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                permission
            ) == PackageManager.PERMISSION_GRANTED -> {
                openImagePicker()
            }
            shouldShowRequestPermissionRationale(permission) -> {
                Toast.makeText(
                    requireContext(),
                    "Permission nécessaire pour accéder aux photos",
                    Toast.LENGTH_LONG
                ).show()
                requestPermissionLauncher.launch(permission)
            }
            else -> {
                requestPermissionLauncher.launch(permission)
            }
        }
    }

    private fun openImagePicker() {
        pickImageLauncher.launch("image/*")
    }

    private fun checkLoginStatus() {
        val isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false)

        if (isLoggedIn) {
            showProfile()
        } else {
            showLogin()
        }
    }

    private fun saveDriverProfile() {
        val nom = etNom.text.toString().trim()
        val prenom = etPrenom.text.toString().trim()
        val age = etAge.text.toString().trim()
        val permis = etPermis.text.toString().trim()
        val matricule = etMatricule.text.toString().trim()

        if (nom.isEmpty() || prenom.isEmpty() || age.isEmpty() || permis.isEmpty() || matricule.isEmpty()) {
            Toast.makeText(
                requireContext(),
                getString(R.string.fill_all_fields),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Sauvegarder dans SharedPreferences
        val editor = sharedPreferences.edit()
        editor.putString("nom", nom)
        editor.putString("prenom", prenom)
        editor.putString("age", age)
        editor.putString("permis", permis)
        editor.putString("matricule", matricule)
        editor.putBoolean("isLoggedIn", true)

        // Sauvegarder l'image en Base64 si sélectionnée
        selectedImageBitmap?.let { bitmap ->
            val imageString = bitmapToBase64(bitmap)
            editor.putString("profile_image", imageString)
        }

        editor.apply()

        Toast.makeText(
            requireContext(),
            getString(R.string.profile_saved),
            Toast.LENGTH_SHORT
        ).show()
        showProfile()
    }

    private fun showLogin() {
        loginCard.visibility = View.VISIBLE
        profileCard.visibility = View.GONE

        // Réinitialiser l'image
        ivProfilePicLogin.setImageResource(R.drawable.ic_driver)
        selectedImageBitmap = null
    }

    private fun showProfile() {
        loginCard.visibility = View.GONE
        profileCard.visibility = View.VISIBLE

        // Récupérer les données
        val nom = sharedPreferences.getString("nom", "") ?: ""
        val prenom = sharedPreferences.getString("prenom", "") ?: ""
        val age = sharedPreferences.getString("age", "") ?: ""
        val permis = sharedPreferences.getString("permis", "") ?: ""
        val matricule = sharedPreferences.getString("matricule", "") ?: ""

        // Afficher les informations
        tvDriverName.text = "$prenom $nom"
        tvDriverAge.text = "$age ${getString(R.string.driver_age).lowercase()}"
        tvDriverLicense.text = permis
        tvDriverMatricule.text = "${getString(R.string.matricule)}: $matricule"

        // Charger l'image de profil
        val imageString = sharedPreferences.getString("profile_image", null)
        if (imageString != null) {
            val bitmap = base64ToBitmap(imageString)
            ivProfilePicProfile.setImageBitmap(bitmap)
        } else {
            ivProfilePicProfile.setImageResource(R.drawable.ic_driver)
        }

        // Générer le QR Code
        generateQRCode(nom, prenom, age, permis, matricule)
    }

    private fun generateQRCode(nom: String, prenom: String, age: String, permis: String, matricule: String) {
        val driverInfo = """
            ${getString(R.string.last_name)}: $nom
            ${getString(R.string.first_name)}: $prenom
            ${getString(R.string.driver_age)}: $age
            ${getString(R.string.driver_license)}: $permis
            ${getString(R.string.matricule)}: $matricule
        """.trimIndent()

        try {
            val bitmap = encodeToQrCode(driverInfo, 150, 150)
            ivQrCode.setImageBitmap(bitmap)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                requireContext(),
                getString(R.string.qr_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun encodeToQrCode(text: String, width: Int, height: Int): Bitmap {
        val bitMatrix: BitMatrix = MultiFormatWriter().encode(
            text,
            BarcodeFormat.QR_CODE,
            width,
            height
        )

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        for (x in 0 until width) {
            for (y in 0 until height) {
                bitmap.setPixel(
                    x, y, if (bitMatrix[x, y])
                        Color.BLACK
                    else
                        Color.WHITE
                )
            }
        }
        return bitmap
    }

    // Convertir Bitmap en Base64 pour stockage
    private fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }

    // Convertir Base64 en Bitmap
    private fun base64ToBitmap(base64String: String): Bitmap {
        val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    }

    private fun logout() {
        val editor = sharedPreferences.edit()
        editor.clear()
        editor.apply()

        Toast.makeText(
            requireContext(),
            getString(R.string.logout_success),
            Toast.LENGTH_SHORT
        ).show()
        showLogin()
    }
}