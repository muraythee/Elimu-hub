package com.example.data.firebase

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = checkCurrentConnectivity()
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentConnectivity()
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            _isOnline.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }

    init {
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
            _isOnline.value = true
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        return try {
            val network = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun unregister() {
        try {
            connectivityManager.unregisterNetworkCallback(callback)
        } catch (_: Exception) {
            // Ignore if already unregistered
        }
    }
}

class RuralPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var dataSaverEnabled: Boolean
        get() = prefs.getBoolean(KEY_DATA_SAVER, false)
        set(value) = prefs.edit().putBoolean(KEY_DATA_SAVER, value).apply()

    var autoCacheTextbooks: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CACHE_BOOKS, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CACHE_BOOKS, value).apply()

    var lastSyncedEpochMs: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    var colorPalette: String
        get() = prefs.getString(KEY_COLOR_PALETTE, "DYNAMIC") ?: "DYNAMIC"
        set(value) = prefs.edit().putString(KEY_COLOR_PALETTE, value).apply()

    var rainbowAutoShift: Boolean
        get() = prefs.getBoolean(KEY_RAINBOW_AUTO_SHIFT, true)
        set(value) = prefs.edit().putBoolean(KEY_RAINBOW_AUTO_SHIFT, value).apply()

    var rainbowHue: Float
        get() = prefs.getFloat(KEY_RAINBOW_HUE, 200f).coerceIn(0f, 360f)
        set(value) = prefs.edit().putFloat(KEY_RAINBOW_HUE, value.coerceIn(0f, 360f)).apply()

    var lastSchoolName: String
        get() = prefs.getString(KEY_LAST_SCHOOL_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_SCHOOL_NAME, value.trim().replace(Regex("\\s+"), " ").take(120)).apply()

    var lastContactHint: String
        get() = prefs.getString(KEY_LAST_CONTACT_HINT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_CONTACT_HINT, value.trim().take(120)).apply()

    fun getSentSmsKeys(term: String, year: String): Set<String> =
        prefs.getStringSet("${KEY_SENT_SMS}_${term}_$year", emptySet())?.toSet() ?: emptySet()

    fun markSmsSent(studentId: String, term: String, year: String) {
        val k = "${KEY_SENT_SMS}_${term}_$year"
        val current = (prefs.getStringSet(k, emptySet()) ?: emptySet()).toMutableSet()
        current.add(studentId)
        prefs.edit().putStringSet(k, current).apply()
    }

    fun clearSmsSent(studentId: String, term: String, year: String) {
        val k = "${KEY_SENT_SMS}_${term}_$year"
        val current = (prefs.getStringSet(k, emptySet()) ?: emptySet()).toMutableSet()
        current.remove(studentId)
        prefs.edit().putStringSet(k, current).apply()
    }

    companion object {
        private const val PREFS_NAME = "elimuhub_rural_prefs"
        private const val KEY_DATA_SAVER = "data_saver_enabled"
        private const val KEY_AUTO_CACHE_BOOKS = "auto_cache_textbooks"
        private const val KEY_LAST_SYNC = "last_synced_epoch_ms"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_COLOR_PALETTE = "color_palette"
        private const val KEY_RAINBOW_AUTO_SHIFT = "rainbow_auto_shift"
        private const val KEY_RAINBOW_HUE = "rainbow_hue"
        private const val KEY_LAST_SCHOOL_NAME = "last_school_name"
        private const val KEY_LAST_CONTACT_HINT = "last_contact_hint"
        private const val KEY_SENT_SMS = "sent_sms_students"
    }
}

