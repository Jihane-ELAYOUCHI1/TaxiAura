package com.example.taximeterpro.utils

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import pub.devrel.easypermissions.EasyPermissions

object PermissionsHelper {

    const val LOCATION_PERMISSION_REQUEST_CODE = 100
    const val NOTIFICATION_PERMISSION_REQUEST_CODE = 101
    const val LOCATION_SETTINGS_REQUEST_CODE = 102

    /**
     * Vérifie si les permissions de localisation sont accordées
     */
    fun hasLocationPermissions(context: Context): Boolean {
        return EasyPermissions.hasPermissions(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    /**
     * Vérifie si la permission de notification est accordée (Android 13+)
     */
    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            EasyPermissions.hasPermissions(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true // Pas besoin de permission sur les versions antérieures
        }
    }

    /**
     * Vérifie si toutes les permissions sont accordées
     */
    fun hasAllPermissions(context: Context): Boolean {
        return hasLocationPermissions(context) && hasNotificationPermission(context)
    }

    /**
     * Demande les permissions de localisation avec EasyPermissions
     */
    fun requestLocationPermissions(activity: FragmentActivity) {
        EasyPermissions.requestPermissions(
            activity,
            "Cette application nécessite l'accès à votre localisation pour suivre vos trajets et calculer les tarifs. Veuillez autoriser l'accès à la localisation.",
            LOCATION_PERMISSION_REQUEST_CODE,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    /**
     * Demande la permission de notification avec EasyPermissions (Android 13+)
     */
    fun requestNotificationPermission(activity: FragmentActivity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            EasyPermissions.requestPermissions(
                activity,
                "Cette application nécessite la permission d'envoyer des notifications pour vous informer de la fin de vos courses.",
                NOTIFICATION_PERMISSION_REQUEST_CODE,
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    /**
     * Demande toutes les permissions nécessaires
     */
    fun requestAllPermissions(activity: FragmentActivity) {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        // Ajouter la permission de notification si nécessaire
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        EasyPermissions.requestPermissions(
            activity,
            "Cette application nécessite plusieurs permissions pour fonctionner correctement :\n" +
                    "• Localisation : pour suivre vos trajets\n" +
                    "• Notifications : pour vous informer de la fin des courses",
            LOCATION_PERMISSION_REQUEST_CODE,
            *permissions.toTypedArray()
        )
    }

    /**
     * Affiche un dialogue pour rediriger vers les paramètres de l'application
     */
    fun showSettingsDialog(context: Context) {
        AlertDialog.Builder(context)
            .setTitle("Permissions requises")
            .setMessage("Les permissions de localisation sont nécessaires pour que l'application fonctionne correctement. Veuillez les activer dans les paramètres de l'application.")
            .setPositiveButton("Aller aux paramètres") { _, _ ->
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
            .setNegativeButton("Annuler", null)
            .setCancelable(false)
            .show()
    }

    /**
     * Vérifie si l'utilisateur a refusé définitivement une permission
     */
    fun isPermissionPermanentlyDenied(activity: FragmentActivity, permission: String): Boolean {
        return EasyPermissions.permissionPermanentlyDenied(activity, permission)
    }

    /**
     * Vérifie si les services de localisation sont activés et demande leur activation si nécessaire
     */
    fun checkAndPromptLocationServices(
        context: Context,
        onLocationSettingsSatisfied: () -> Unit,
        onResolutionRequired: (ResolvableApiException) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val locationRequest = LocationRequest.create().apply {
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
            interval = 2000
            fastestInterval = 1000
        }

        val settingsRequest = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)
            .setAlwaysShow(true)
            .build()

        val settingsClient = LocationServices.getSettingsClient(context)

        settingsClient.checkLocationSettings(settingsRequest)
            .addOnSuccessListener {
                // Les paramètres de localisation sont satisfaisants
                onLocationSettingsSatisfied()
            }
            .addOnFailureListener { exception ->
                if (exception is ResolvableApiException) {
                    // Les paramètres de localisation ne sont pas satisfaisants, mais peuvent être corrigés
                    onResolutionRequired(exception)
                } else {
                    // Erreur non récupérable
                    onFailure(exception)
                }
            }
    }

    /**
     * Ouvre les paramètres de l'application
     */
    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}