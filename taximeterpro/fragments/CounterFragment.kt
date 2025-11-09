package com.example.taximeterpro.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.taximeterpro.R
import com.example.taximeterpro.utils.PermissionsHelper
import com.example.taximeterpro.viewmodel.TripViewModel
import com.google.android.material.button.MaterialButton
import pub.devrel.easypermissions.AppSettingsDialog
import pub.devrel.easypermissions.EasyPermissions

class CounterFragment : Fragment(), EasyPermissions.PermissionCallbacks {

    private lateinit var tvTarifDisplay: TextView
    private lateinit var tvDistanceDisplay: TextView
    private lateinit var tvTimeDisplay: TextView
    private lateinit var btnStartStop: MaterialButton

    private lateinit var tripViewModel: TripViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.calculat_trafic_layout, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialiser le ViewModel partagé
        tripViewModel = ViewModelProvider(requireActivity()).get(TripViewModel::class.java)

        tvTarifDisplay = view.findViewById(R.id.tvTarifDisplay)
        tvDistanceDisplay = view.findViewById(R.id.tvDistanceDisplay)
        tvTimeDisplay = view.findViewById(R.id.tvTimeDisplay)
        btnStartStop = view.findViewById(R.id.btnStartStop)

        checkAndRequestPermissions()
        observeViewModel()

        btnStartStop.setOnClickListener {
            if (PermissionsHelper.hasAllPermissions(requireContext())) {
                if (tripViewModel.isTracking.value == true) {
                    tripViewModel.stopTrip()
                } else {
                    tripViewModel.startTrip()
                }
            } else {
                PermissionsHelper.requestAllPermissions(requireActivity())
            }
        }
    }

    private fun checkAndRequestPermissions() {
        if (!PermissionsHelper.hasAllPermissions(requireContext())) {
            PermissionsHelper.requestAllPermissions(requireActivity())
        }
    }

    private fun observeViewModel() {
        tripViewModel.isTracking.observe(viewLifecycleOwner) { isTracking ->
            updateButtonUI(isTracking)
        }

        tripViewModel.distance.observe(viewLifecycleOwner) { distance ->
            tvDistanceDisplay.text = String.format("%.1f", distance)
        }

        tripViewModel.elapsedTime.observe(viewLifecycleOwner) { seconds ->
            val minutes = seconds / 60
            val secs = seconds % 60
            tvTimeDisplay.text = String.format("%02d:%02d", minutes, secs)
        }

        tripViewModel.tarif.observe(viewLifecycleOwner) { tarif ->
            tvTarifDisplay.text = String.format("%.2f", tarif)
        }
    }

    private fun updateButtonUI(isRunning: Boolean) {
        btnStartStop.text = if (isRunning) "CLOSE" else "OPEN"
    }

    // Permissions callbacks
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    override fun onPermissionsGranted(requestCode: Int, perms: MutableList<String>) {
        // Rien à faire ici
    }

    override fun onPermissionsDenied(requestCode: Int, perms: MutableList<String>) {
        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms)) {
            AppSettingsDialog.Builder(this)
                .setTitle("Permissions requises")
                .setRationale("Cette application nécessite certaines permissions pour fonctionner. Veuillez les activer dans les paramètres.")
                .setPositiveButton("Paramètres")
                .setNegativeButton("Annuler")
                .build()
                .show()
        }
    }
}
