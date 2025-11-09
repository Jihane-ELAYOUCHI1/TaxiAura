package com.example.taximeterpro.viewmodel

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.taximeterpro.utils.NotificationHelper

class TripViewModel(application: Application) : AndroidViewModel(application) {

    private val notificationHelper = NotificationHelper(application)

    private val _isTracking = MutableLiveData<Boolean>(false)
    val isTracking: LiveData<Boolean> = _isTracking

    private val _distance = MutableLiveData<Double>(0.0)
    val distance: LiveData<Double> = _distance

    private val _elapsedTime = MutableLiveData<Int>(0)
    val elapsedTime: LiveData<Int> = _elapsedTime

    private val _tarif = MutableLiveData<Double>(0.0)
    val tarif: LiveData<Double> = _tarif

    // Tarifs configurables
    private val TARIF_BASE = 2.5
    private val TARIF_PAR_KM = 1.5
    private val TARIF_PAR_MINUTE = 0.5

    private val timerHandler = Handler(Looper.getMainLooper())
    private lateinit var timerRunnable: Runnable
    private var notificationUpdateCounter = 0

    init {
        setupTimer()
    }

    private fun setupTimer() {
        timerRunnable = object : Runnable {
            override fun run() {
                if (_isTracking.value == true) {
                    _elapsedTime.value = (_elapsedTime.value ?: 0) + 1
                    updateTarif()

                    // Mettre à jour la notification en cours toutes les 10 secondes
                    notificationUpdateCounter++
                    if (notificationUpdateCounter >= 10) {
                        notificationUpdateCounter = 0
                        sendOngoingNotification()
                    }

                    timerHandler.postDelayed(this, 1000)
                }
            }
        }
    }

    fun startTrip() {
        if (_isTracking.value == false) {
            _isTracking.value = true
            _distance.value = 0.0
            _elapsedTime.value = 0
            _tarif.value = TARIF_BASE
            notificationUpdateCounter = 0
            timerHandler.post(timerRunnable)
            sendOngoingNotification()
        }
    }

    fun stopTrip() {
        _isTracking.value = false
        timerHandler.removeCallbacks(timerRunnable)

        // Annuler la notification en cours
        notificationHelper.cancelOngoingNotification()

        // Envoyer la notification de fin de course
        val finalTarif = _tarif.value ?: TARIF_BASE
        val finalDistance = _distance.value ?: 0.0
        val finalTimeMinutes = (_elapsedTime.value ?: 0) / 60

        notificationHelper.sendTripEndNotification(finalTarif, finalDistance, finalTimeMinutes)
    }

    fun addDistance(distanceKm: Double) {
        _distance.value = (_distance.value ?: 0.0) + distanceKm
        updateTarif()
    }

    private fun updateTarif() {
        val currentDistance = _distance.value ?: 0.0
        val currentSeconds = _elapsedTime.value ?: 0
        val currentMinutes = currentSeconds / 60.0

        val calculatedTarif = TARIF_BASE +
                (currentDistance * TARIF_PAR_KM) +
                (currentMinutes * TARIF_PAR_MINUTE)

        _tarif.value = calculatedTarif
    }

    private fun sendOngoingNotification() {
        val currentTarif = _tarif.value ?: TARIF_BASE
        val currentDistance = _distance.value ?: 0.0
        val currentTimeMinutes = (_elapsedTime.value ?: 0) / 60

        notificationHelper.sendOngoingTripNotification(currentTarif, currentDistance, currentTimeMinutes)
    }

    fun getTarifDetails(): Triple<Double, Double, Double> {
        return Triple(TARIF_BASE, TARIF_PAR_KM, TARIF_PAR_MINUTE)
    }

    override fun onCleared() {
        super.onCleared()
        timerHandler.removeCallbacks(timerRunnable)
        notificationHelper.cancelOngoingNotification()
    }
}