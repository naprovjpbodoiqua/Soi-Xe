package com.namanh.soxe.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class CapturedLocation(
    val latitude: Double,
    val longitude: Double,
    val addressLabel: String
)

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): CapturedLocation? = withContext(Dispatchers.IO) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var best: Location? = null
        for (p in providers) {
            val loc = runCatching {
                if (lm.isProviderEnabled(p)) lm.getLastKnownLocation(p) else null
            }.getOrNull()
            if (loc != null && (best == null || loc.time > best.time)) {
                best = loc
            }
        }

        val finalLoc = best ?: return@withContext null
        val address = resolveAddress(context, finalLoc.latitude, finalLoc.longitude)
        CapturedLocation(
            latitude = finalLoc.latitude,
            longitude = finalLoc.longitude,
            addressLabel = address
        )
    }

    @Suppress("DEPRECATION")
    suspend fun resolveAddressPublic(context: Context, lat: Double, lng: Double): String =
        withContext(Dispatchers.IO) { resolveAddress(context, lat, lng) }

    @Suppress("DEPRECATION")
    private fun resolveAddress(context: Context, lat: Double, lng: Double): String {
        return runCatching {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val results = geocoder.getFromLocation(lat, lng, 1)
            val addr = results?.firstOrNull()
            if (addr != null) {
                val fullLine = (addr.getAddressLine(0) ?: "")
                    .replace(Regex(",?\\s*(Việt Nam|Vietnam)\\s*$", RegexOption.IGNORE_CASE), "")
                    .replace(Regex(",?\\s*\\d{5,6}\\s*$"), "")
                    .trim()
                    .trimEnd(',')
                if (fullLine.isNotBlank()) {
                    fullLine
                } else {
                    val streetPart = listOfNotNull(
                        addr.subThoroughfare ?: addr.featureName?.takeIf { it != addr.thoroughfare },
                        addr.thoroughfare
                    ).distinct().joinToString(" ").trim().ifBlank { null }

                    listOfNotNull(
                        streetPart,
                        addr.subLocality,
                        addr.subAdminArea,
                        addr.adminArea
                    ).distinct().joinToString(", ")
                }
            } else {
                ""
            }
        }.getOrDefault("").ifBlank {
            String.format(Locale.US, "%.5f, %.5f", lat, lng)
        }
    }

    fun openInGoogleMaps(
        context: Context,
        latitude: Double?,
        longitude: Double?,
        queryLabel: String
    ) {
        val uri = if (latitude != null && longitude != null) {
            val encoded = Uri.encode(queryLabel.ifBlank { "Vị trí đã lưu" })
            Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encoded)")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(queryLabel)}")
        }

        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val webFallback = if (latitude != null && longitude != null) {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        } else {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(queryLabel)}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        }

        runCatching {
            when {
                mapIntent.resolveActivity(context.packageManager) != null -> context.startActivity(mapIntent)
                fallbackIntent.resolveActivity(context.packageManager) != null -> context.startActivity(fallbackIntent)
                else -> context.startActivity(webFallback)
            }
        }
    }
}
