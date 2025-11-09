package com.example.taximeterpro.fragments

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.taximeterpro.R
import com.example.taximeterpro.utils.PermissionsHelper
import com.example.taximeterpro.viewmodel.TripViewModel
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import pub.devrel.easypermissions.AppSettingsDialog
import pub.devrel.easypermissions.EasyPermissions

class MapFragment : Fragment(), OnMapReadyCallback, EasyPermissions.PermissionCallbacks {

    private var mMap: GoogleMap? = null
    private lateinit var tvMapDistance: TextView
    private lateinit var tvMapTime: TextView
    private lateinit var btnMapStartStop: MaterialButton
    private lateinit var fabCenterPosition: FloatingActionButton

    private lateinit var tripViewModel: TripViewModel
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private var lastLocation: Location? = null
    private val pathPoints = mutableListOf<LatLng>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.current_position_layout, container, false)
        Log.d("MapFragment", "onCreateView - Layout inflated")
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("MapFragment", "onViewCreated - Initialisation des vues")

        // Initialiser le ViewModel partagé
        tripViewModel = ViewModelProvider(requireActivity()).get(TripViewModel::class.java)

        // Initialiser le client de localisation
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        // Initialiser les vues
        try {
            tvMapDistance = view.findViewById(R.id.tvMapDistance)
            tvMapTime = view.findViewById(R.id.tvMapTime)
            btnMapStartStop = view.findViewById(R.id.btnMapStartStop)
            fabCenterPosition = view.findViewById(R.id.fabCenterPosition)
            Log.d("MapFragment", "Toutes les vues initialisées avec succès")
        } catch (e: Exception) {
            Log.e("MapFragment", "Erreur lors de l'initialisation des vues", e)
        }

        setupLocationCallback()
        setupMap()
        observeViewModel()
        checkPermissions()

        btnMapStartStop.setOnClickListener {
            if (PermissionsHelper.hasLocationPermissions(requireContext())) {
                if (tripViewModel.isTracking.value == true) {
                    stopTracking()
                } else {
                    startTracking()
                }
            } else {
                PermissionsHelper.requestLocationPermissions(requireActivity())
            }
        }

        fabCenterPosition.setOnClickListener {
            centerOnCurrentLocation()
        }
    }

    private fun checkPermissions() {
        if (!PermissionsHelper.hasLocationPermissions(requireContext())) {
            Log.w("MapFragment", "Permissions de localisation non accordées")
            Toast.makeText(
                requireContext(),
                "Permissions de localisation requises",
                Toast.LENGTH_LONG
            ).show()
        } else {
            Log.d("MapFragment", "Permissions de localisation OK")
        }
    }

    private fun setupMap() {
        try {
            Log.d("MapFragment", "Début setupMap")

            // Méthode 1 : Essayer avec childFragmentManager
            val mapFragment = childFragmentManager
                .findFragmentById(R.id.map) as? SupportMapFragment

            if (mapFragment != null) {
                Log.d("MapFragment", "SupportMapFragment trouvé avec childFragmentManager")
                mapFragment.getMapAsync(this)
            } else {
                Log.e("MapFragment", "SupportMapFragment est null avec childFragmentManager")

                // Méthode 2 : Créer manuellement le fragment
                Log.d("MapFragment", "Tentative de création manuelle du SupportMapFragment")
                val newMapFragment = SupportMapFragment.newInstance()
                childFragmentManager.beginTransaction()
                    .replace(R.id.map, newMapFragment)
                    .commit()
                newMapFragment.getMapAsync(this)
                Log.d("MapFragment", "SupportMapFragment créé manuellement")
            }
        } catch (e: Exception) {
            Log.e("MapFragment", "Erreur critique lors de l'initialisation de la carte", e)
            e.printStackTrace()
            Toast.makeText(requireContext(), "Erreur carte: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    Log.d("MapFragment", "Nouvelle position: ${location.latitude}, ${location.longitude}")
                    updateLocation(location)
                }
            }
        }
    }

    private fun observeViewModel() {
        tripViewModel.isTracking.observe(viewLifecycleOwner) { isTracking ->
            Log.d("MapFragment", "isTracking changé: $isTracking")
            updateButtonUI(isTracking)
            if (isTracking) {
                startLocationUpdates()
            } else {
                stopLocationUpdates()
            }
        }

        tripViewModel.distance.observe(viewLifecycleOwner) { distance ->
            tvMapDistance.text = String.format("%.2f", distance)
        }

        tripViewModel.elapsedTime.observe(viewLifecycleOwner) { seconds ->
            val minutes = seconds / 60
            val secs = seconds % 60
            tvMapTime.text = String.format("%02d:%02d", minutes, secs)
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        Log.d("MapFragment", "✅ onMapReady appelé - LA CARTE EST PRÊTE!")
        mMap = googleMap

        try {
            // Configuration de la carte
            mMap?.uiSettings?.apply {
                isZoomControlsEnabled = true
                isCompassEnabled = true
                isMyLocationButtonEnabled = false
                isRotateGesturesEnabled = true
                isScrollGesturesEnabled = true
                isZoomGesturesEnabled = true
            }

            Log.d("MapFragment", "Configuration UI de la carte terminée")

            if (PermissionsHelper.hasLocationPermissions(requireContext())) {
                Log.d("MapFragment", "Permissions OK - Activation de la localisation")
                enableMyLocation()
                centerOnCurrentLocation()
            } else {
                Log.w("MapFragment", "Pas de permissions - Centrage sur Casablanca")
                centerOnDefaultLocation()
            }

            Toast.makeText(requireContext(), "✅ Carte chargée avec succès", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("MapFragment", "Erreur dans onMapReady", e)
            e.printStackTrace()
            Toast.makeText(requireContext(), "Erreur config carte: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun enableMyLocation() {
        try {
            if (ActivityCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                mMap?.isMyLocationEnabled = true
                Log.d("MapFragment", "Ma localisation activée sur la carte")
            } else {
                Log.w("MapFragment", "Permission ACCESS_FINE_LOCATION non accordée")
            }
        } catch (e: SecurityException) {
            Log.e("MapFragment", "SecurityException lors de l'activation de la localisation", e)
        }
    }

    private fun startTracking() {
        pathPoints.clear()
        lastLocation = null
        mMap?.clear()
        tripViewModel.startTrip()
        Toast.makeText(requireContext(), "Trajet démarré", Toast.LENGTH_SHORT).show()
        Log.d("MapFragment", "Tracking démarré")
    }

    private fun stopTracking() {
        tripViewModel.stopTrip()
        Toast.makeText(requireContext(), "Trajet arrêté", Toast.LENGTH_SHORT).show()
        Log.d("MapFragment", "Tracking arrêté")
    }

    private fun updateButtonUI(isTracking: Boolean) {
        if (isTracking) {
            btnMapStartStop.text = "Close"
            btnMapStartStop.backgroundTintList =
                ColorStateList.valueOf(resources.getColor(android.R.color.background_dark, null))
        } else {
            btnMapStartStop.text = "Open"
            btnMapStartStop.backgroundTintList =
                ColorStateList.valueOf(resources.getColor(R.color.background_dark, null))
        }
    }

    private fun startLocationUpdates() {
        if (!PermissionsHelper.hasLocationPermissions(requireContext())) {
            Log.w("MapFragment", "Impossible de démarrer les mises à jour: pas de permissions")
            return
        }

        val locationRequest = LocationRequest.create().apply {
            interval = 2000 // Mise à jour toutes les 2 secondes
            fastestInterval = 1000 // Minimum 1 seconde
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
            smallestDisplacement = 5f // Minimum 5 mètres de déplacement
        }

        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
            Log.d("MapFragment", "Mises à jour de localisation démarrées")
        }
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        Log.d("MapFragment", "Mises à jour de localisation arrêtées")
    }

    private fun updateLocation(location: Location) {
        val currentLatLng = LatLng(location.latitude, location.longitude)

        // Calculer la distance si nous avons une position précédente
        lastLocation?.let { last ->
            val distance = last.distanceTo(location) / 1000.0 // en km
            if (distance > 0.001) { // Ignorer les très petits mouvements (< 1m)
                tripViewModel.addDistance(distance)
            }
        }

        lastLocation = location

        // Ajouter le point au chemin
        pathPoints.add(currentLatLng)

        // Dessiner le trajet sur la carte
        if (pathPoints.size > 1) {
            mMap?.clear()
            mMap?.addPolyline(
                PolylineOptions()
                    .addAll(pathPoints)
                    .color(resources.getColor(R.color.taxi_yellow, null))
                    .width(12f)
            )

            // Ajouter un marqueur à la position actuelle
            mMap?.addMarker(
                MarkerOptions()
                    .position(currentLatLng)
                    .title("Position actuelle")
            )
        }

        // Centrer la caméra sur la position actuelle
        mMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 17f))
    }

    private fun centerOnCurrentLocation() {
        Log.d("MapFragment", "Tentative de centrage sur la position actuelle")
        if (PermissionsHelper.hasLocationPermissions(requireContext())) {
            if (ActivityCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        val currentLatLng = LatLng(it.latitude, it.longitude)
                        mMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 17f))
                        Log.d("MapFragment", "Carte centrée sur: ${it.latitude}, ${it.longitude}")
                    } ?: run {
                        Log.w("MapFragment", "Dernière localisation null")
                        centerOnDefaultLocation()
                    }
                }.addOnFailureListener { e ->
                    Log.e("MapFragment", "Erreur récupération localisation", e)
                    centerOnDefaultLocation()
                }
            }
        } else {
            Log.w("MapFragment", "Pas de permissions pour centrer")
            centerOnDefaultLocation()
        }
    }

    private fun centerOnDefaultLocation() {
        // Casablanca par défaut
        val casablanca = LatLng(33.5731, -7.5898)
        mMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(casablanca, 14f))
        Log.d("MapFragment", "Carte centrée sur Casablanca (défaut)")
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    override fun onPermissionsGranted(requestCode: Int, perms: MutableList<String>) {
        Log.d("MapFragment", "✅ Permissions accordées: $perms")
        enableMyLocation()
        centerOnCurrentLocation()
        Toast.makeText(requireContext(), "Permissions accordées", Toast.LENGTH_SHORT).show()
    }

    override fun onPermissionsDenied(requestCode: Int, perms: MutableList<String>) {
        Log.w("MapFragment", "❌ Permissions refusées: $perms")

        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms)) {
            AppSettingsDialog.Builder(this)
                .setTitle("Permissions requises")
                .setRationale("Cette application nécessite l'accès à votre localisation. Veuillez activer les permissions dans les paramètres.")
                .setPositiveButton("Paramètres")
                .setNegativeButton("Annuler")
                .build()
                .show()
        } else {
            Toast.makeText(
                requireContext(),
                "Permissions de localisation refusées",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onPause() {
        super.onPause()
        if (tripViewModel.isTracking.value != true) {
            stopLocationUpdates()
        }
        Log.d("MapFragment", "Fragment en pause")
    }

    override fun onResume() {
        super.onResume()
        if (tripViewModel.isTracking.value == true) {
            startLocationUpdates()
        }
        Log.d("MapFragment", "Fragment repris")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopLocationUpdates()
        Log.d("MapFragment", "Vue du fragment détruite")
    }
}