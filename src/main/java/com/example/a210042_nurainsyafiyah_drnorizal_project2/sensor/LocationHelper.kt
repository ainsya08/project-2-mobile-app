
package com.example.a210042_nurainsyafiyah_drnorizal_project2.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LocationHelper(private val context: Context) {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun getLocation(): Location? =
        suspendCancellableCoroutine { cont ->

            if (!hasPermission()) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            client.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { location ->
                if (cont.isActive) {
                    cont.resume(location)
                }
            }.addOnFailureListener {
                if (cont.isActive) {
                    cont.resume(null)
                }
            }
        }
}
