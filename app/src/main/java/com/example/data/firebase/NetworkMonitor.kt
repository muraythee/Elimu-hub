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

    fun saveSignupDraft(draft: SignupDraft) {
        prefs.edit()
            .putBoolean(KEY_DRAFT_ACTIVE, true)
            .putBoolean(KEY_DRAFT_AUTO_SUBMIT, draft.autoSubmit)
            .putString(KEY_DRAFT_NAME, draft.displayName.trim().take(80))
            .putString(KEY_DRAFT_SCHOOL_NAME, draft.schoolName.trim().replace(Regex("\\s+"), " ").take(120))
            .putString(KEY_DRAFT_COUNTY, draft.county.trim().take(60))
            .putString(KEY_DRAFT_SCHOOL_CATEGORY, draft.schoolCategory)
            .putString(KEY_DRAFT_PHONE, draft.contactPhone.trim().take(40))
            .putString(KEY_DRAFT_EMAIL, draft.contactEmail.trim().take(120))
            .putString(KEY_DRAFT_ROLE, draft.workspaceRole)
            .putStringSet(KEY_DRAFT_SECONDARY_ROLES, draft.secondaryRoles.toSet())
            .putString(KEY_DRAFT_TERM, draft.currentTerm)
            .putString(KEY_DRAFT_YEAR, draft.academicYear.trim().take(10).ifBlank { "2026" })
            .putString(KEY_DRAFT_JOIN_CODE, draft.joinSchoolCode.trim().uppercase().take(24))
            .putBoolean(KEY_DRAFT_PRELOAD_SAMPLE, draft.preloadSample)
            .apply()
    }

    fun loadSignupDraft(): SignupDraft? {
        if (!prefs.getBoolean(KEY_DRAFT_ACTIVE, false)) return null
        return SignupDraft(
            displayName = prefs.getString(KEY_DRAFT_NAME, "") ?: "",
            schoolName = prefs.getString(KEY_DRAFT_SCHOOL_NAME, "") ?: "",
            county = prefs.getString(KEY_DRAFT_COUNTY, "Nakuru") ?: "Nakuru",
            schoolCategory = prefs.getString(KEY_DRAFT_SCHOOL_CATEGORY, "COMPREHENSIVE") ?: "COMPREHENSIVE",
            contactPhone = prefs.getString(KEY_DRAFT_PHONE, "") ?: "",
            contactEmail = prefs.getString(KEY_DRAFT_EMAIL, "") ?: "",
            workspaceRole = prefs.getString(KEY_DRAFT_ROLE, "PRINCIPAL") ?: "PRINCIPAL",
            secondaryRoles = prefs.getStringSet(KEY_DRAFT_SECONDARY_ROLES, emptySet())?.toList() ?: emptyList(),
            currentTerm = prefs.getString(KEY_DRAFT_TERM, "Term 1") ?: "Term 1",
            academicYear = prefs.getString(KEY_DRAFT_YEAR, "2026") ?: "2026",
            joinSchoolCode = prefs.getString(KEY_DRAFT_JOIN_CODE, "") ?: "",
            preloadSample = prefs.getBoolean(KEY_DRAFT_PRELOAD_SAMPLE, true),
            autoSubmit = prefs.getBoolean(KEY_DRAFT_AUTO_SUBMIT, false)
        )
    }

    fun clearSignupDraft() {
        prefs.edit()
            .remove(KEY_DRAFT_ACTIVE)
            .remove(KEY_DRAFT_AUTO_SUBMIT)
            .remove(KEY_DRAFT_NAME)
            .remove(KEY_DRAFT_SCHOOL_NAME)
            .remove(KEY_DRAFT_COUNTY)
            .remove(KEY_DRAFT_SCHOOL_CATEGORY)
            .remove(KEY_DRAFT_PHONE)
            .remove(KEY_DRAFT_EMAIL)
            .remove(KEY_DRAFT_ROLE)
            .remove(KEY_DRAFT_SECONDARY_ROLES)
            .remove(KEY_DRAFT_TERM)
            .remove(KEY_DRAFT_YEAR)
            .remove(KEY_DRAFT_JOIN_CODE)
            .remove(KEY_DRAFT_PRELOAD_SAMPLE)
            .apply()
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
        private const val KEY_DRAFT_ACTIVE = "signup_draft_active"
        private const val KEY_DRAFT_AUTO_SUBMIT = "signup_draft_auto_submit"
        private const val KEY_DRAFT_NAME = "signup_draft_name"
        private const val KEY_DRAFT_SCHOOL_NAME = "signup_draft_school_name"
        private const val KEY_DRAFT_COUNTY = "signup_draft_county"
        private const val KEY_DRAFT_SCHOOL_CATEGORY = "signup_draft_school_category"
        private const val KEY_DRAFT_PHONE = "signup_draft_phone"
        private const val KEY_DRAFT_EMAIL = "signup_draft_email"
        private const val KEY_DRAFT_ROLE = "signup_draft_role"
        private const val KEY_DRAFT_SECONDARY_ROLES = "signup_draft_secondary_roles"
        private const val KEY_DRAFT_TERM = "signup_draft_term"
        private const val KEY_DRAFT_YEAR = "signup_draft_year"
        private const val KEY_DRAFT_JOIN_CODE = "signup_draft_join_code"
        private const val KEY_DRAFT_PRELOAD_SAMPLE = "signup_draft_preload_sample"
    }
}

data class SignupDraft(
    val displayName: String = "",
    val schoolName: String = "",
    val county: String = "Nakuru",
    val schoolCategory: String = "COMPREHENSIVE",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val workspaceRole: String = "PRINCIPAL",
    val secondaryRoles: List<String> = emptyList(),
    val currentTerm: String = "Term 1",
    val academicYear: String = "2026",
    val joinSchoolCode: String = "",
    val preloadSample: Boolean = true,
    val autoSubmit: Boolean = false
)

