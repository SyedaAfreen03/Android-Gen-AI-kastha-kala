package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class KashtaKalaViewModel(
    application: Application,
    private val repository: QuoteRepository
) : AndroidViewModel(application) {

    // SharedPreferences for Catalog Favorites
    private val sharedPrefs = application.getSharedPreferences("kashta_kala_prefs", Context.MODE_PRIVATE)

    // Flow for favorites
    private val _favoritedDesignIds = MutableStateFlow<Set<String>>(emptySet())
    val favoritedDesignIds: StateFlow<Set<String>> = _favoritedDesignIds.asStateFlow()

    // Persistent dark mode state
    private val _isDarkMode = MutableStateFlow(sharedPrefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleDarkMode() {
        val nextVal = !_isDarkMode.value
        _isDarkMode.value = nextVal
        sharedPrefs.edit().putBoolean("dark_mode", nextVal).apply()
    }

    // --- NEW SECURITY & USER SESSIONS FLOWS ---
    private val _currentUserEmail = MutableStateFlow<String?>(sharedPrefs.getString("logged_in_user_email", null))
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    private val _currentUserName = MutableStateFlow<String?>(sharedPrefs.getString("logged_in_user_name", null))
    val currentUserName: StateFlow<String?> = _currentUserName.asStateFlow()

    private val _currentUserRole = MutableStateFlow<String?>(sharedPrefs.getString("logged_in_user_role", null))
    val currentUserRole: StateFlow<String?> = _currentUserRole.asStateFlow()

    private val _currentUserPhone = MutableStateFlow<String?>(sharedPrefs.getString("logged_in_user_phone", null))
    val currentUserPhone: StateFlow<String?> = _currentUserPhone.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(sharedPrefs.getBoolean("is_logged_in", false))
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // Security Features Configuration
    private val _isBiometricEnabled = MutableStateFlow(sharedPrefs.getBoolean("biometric_enabled", false))
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isTwoFactorEnabled = MutableStateFlow(sharedPrefs.getBoolean("two_factor_enabled", false))
    val isTwoFactorEnabled: StateFlow<Boolean> = _isTwoFactorEnabled.asStateFlow()

    private val _isDbEncrypted = MutableStateFlow(sharedPrefs.getBoolean("db_encrypted", true))
    val isDbEncrypted: StateFlow<Boolean> = _isDbEncrypted.asStateFlow()

    private val _appPinCode = MutableStateFlow<String?>(sharedPrefs.getString("app_pin_code", null))
    val appPinCode: StateFlow<String?> = _appPinCode.asStateFlow()

    private val _taxRate = MutableStateFlow(sharedPrefs.getFloat("tax_rate", 12.0f).toDouble())
    val taxRate: StateFlow<Double> = _taxRate.asStateFlow()

    // Temporary active generated OTP code for 2FA
    private val _generatedOtp = MutableStateFlow<String?>(null)
    val generatedOtp: StateFlow<String?> = _generatedOtp.asStateFlow()

    // Track which Quotes have been Paid via e-payments
    private val _paidQuoteIds = MutableStateFlow<Set<Int>>(emptySet())
    val paidQuoteIds: StateFlow<Set<Int>> = _paidQuoteIds.asStateFlow()

    init {
        loadFavorites()
        loadPaidQuotes()
        // Default admin user if empty to facilitate instant checkout/testing
        if (sharedPrefs.getString("user_pass_admin@kashtakala.com", null) == null) {
            registerUser(
                name = "Harish Kumar",
                email = "admin@kashtakala.com",
                password = "Password@123",
                phone = "+91 98765 43210",
                securityAnswer = "Fluffy",
                role = "Senior Woodcraft Artisan"
            )
        }
    }

    private fun loadPaidQuotes() {
        val paidSet = sharedPrefs.getStringSet("paid_quotes_ids", emptySet()) ?: emptySet()
        _paidQuoteIds.value = paidSet.mapNotNull { it.toIntOrNull() }.toSet()
    }

    // Process secure login
    fun loginUser(email: String, password: String): Triple<Boolean, String?, Boolean> {
        val emailQuery = email.trim().lowercase()
        val savedPassKey = "user_pass_$emailQuery"
        val savedPass = sharedPrefs.getString(savedPassKey, null)

        if (savedPass == null) {
            return Triple(false, "User accounts with this email do not exist. Please Sign Up.", false)
        }
        if (savedPass != password) {
            return Triple(false, "Invalid password credentials. Please try again.", false)
        }

        // Check if 2FA is turned on
        if (_isTwoFactorEnabled.value) {
            // Generate a secure 6 digit numeric code
            val randomOtp = (100000..999999).random().toString()
            _generatedOtp.value = randomOtp
            return Triple(true, "OTP_VERIFICATION_REQUIRED", true)
        }

        // Establish session instantly
        completeLoginSession(emailQuery)
        return Triple(true, "Successfully logged in!", false)
    }

    fun completeLoginSession(email: String) {
        val emailQuery = email.trim().lowercase()
        val name = sharedPrefs.getString("user_name_$emailQuery", "Anonymous Artisan")
        val role = sharedPrefs.getString("user_role_$emailQuery", "Junior Woodworker")
        val phone = sharedPrefs.getString("user_phone_$emailQuery", "+91 00000 00000")

        _currentUserName.value = name
        _currentUserEmail.value = emailQuery
        _currentUserRole.value = role
        _currentUserPhone.value = phone
        _isLoggedIn.value = true

        sharedPrefs.edit()
            .putString("logged_in_user_email", emailQuery)
            .putString("logged_in_user_name", name)
            .putString("logged_in_user_role", role)
            .putString("logged_in_user_phone", phone)
            .putBoolean("is_logged_in", true)
            .apply()
    }

    // Verification of 2FA
    fun verifyOtp(email: String, otpInput: String): Boolean {
        if (_generatedOtp.value != null && _generatedOtp.value == otpInput.trim()) {
            completeLoginSession(email)
            _generatedOtp.value = null
            return true
        }
        return false
    }

    // Register simple user securely
    fun registerUser(
        name: String,
        email: String,
        password: String,
        phone: String,
        securityAnswer: String,
        role: String
    ): Pair<Boolean, String> {
        val emailQuery = email.trim().lowercase()
        if (emailQuery.isBlank() || password.length < 6) {
            return Pair(false, "Invalid registration input. Password must be at least 6 characters long.")
        }

        if (sharedPrefs.contains("user_pass_$emailQuery")) {
            return Pair(false, "An account with this email address is already registered.")
        }

        sharedPrefs.edit()
            .putString("user_pass_$emailQuery", password)
            .putString("user_name_$emailQuery", name.ifBlank { "Unregistered Wood Artisan" })
            .putString("user_phone_$emailQuery", phone.ifBlank { "+91 99999 88888" })
            .putString("user_answer_$emailQuery", securityAnswer.trim().lowercase())
            .putString("user_role_$emailQuery", role.ifBlank { "Apprentice Woodcarver" })
            .apply()

        return Pair(true, "Account created successfully!")
    }

    // Set secure PIN lock or password
    fun setAppPinCode(pin: String?) {
        _appPinCode.value = pin
        if (pin != null) {
            sharedPrefs.edit().putString("app_pin_code", pin).apply()
        } else {
            sharedPrefs.edit().remove("app_pin_code").apply()
        }
    }

    // Password recovery
    fun checkSecurityAnswer(email: String, answerInput: String): Boolean {
        val emailQuery = email.trim().lowercase()
        val savedAnswer = sharedPrefs.getString("user_answer_$emailQuery", "") ?: ""
        return savedAnswer.isNotEmpty() && savedAnswer == answerInput.trim().lowercase()
    }

    fun resetPassword(email: String, newPass: String): Boolean {
        val emailQuery = email.trim().lowercase()
        if (sharedPrefs.contains("user_pass_$emailQuery")) {
            sharedPrefs.edit().putString("user_pass_$emailQuery", newPass).apply()
            return true
        }
        return false
    }

    // Session settings update
    fun updateProfile(name: String, phone: String, role: String) {
        val email = _currentUserEmail.value ?: return
        sharedPrefs.edit()
            .putString("user_name_$email", name)
            .putString("user_phone_$email", phone)
            .putString("user_role_$email", role)
            .apply()
        // Reload current data
        completeLoginSession(email)
    }

    fun logout() {
        _isLoggedIn.value = false
        _currentUserEmail.value = null
        _currentUserName.value = null
        _currentUserRole.value = null
        _currentUserPhone.value = null
        _generatedOtp.value = null

        sharedPrefs.edit()
            .remove("logged_in_user_email")
            .remove("logged_in_user_name")
            .remove("logged_in_user_role")
            .remove("logged_in_user_phone")
            .putBoolean("is_logged_in", false)
            .apply()
    }

    // Security configurations
    fun setBiometricToggle(enabled: Boolean) {
        _isBiometricEnabled.value = enabled
        sharedPrefs.edit().putBoolean("biometric_enabled", enabled).apply()
    }

    fun setTwoFactorToggle(enabled: Boolean) {
        _isTwoFactorEnabled.value = enabled
        sharedPrefs.edit().putBoolean("two_factor_enabled", enabled).apply()
    }

    fun setDbEncryptedToggle(enabled: Boolean) {
        _isDbEncrypted.value = enabled
        sharedPrefs.edit().putBoolean("db_encrypted", enabled).apply()
    }

    fun updateTaxRate(rate: Double) {
        _taxRate.value = rate
        sharedPrefs.edit().putFloat("tax_rate", rate.toFloat()).apply()
    }

    // E-Payments checkout registration
    fun markQuoteAsPaid(quoteId: Int) {
        val current = _paidQuoteIds.value.toMutableSet()
        current.add(quoteId)
        _paidQuoteIds.value = current
        val strSet = current.map { it.toString() }.toSet()
        sharedPrefs.edit().putStringSet("paid_quotes_ids", strSet).apply()
    }

    // Quotes logic from Room
    val allQuotes: StateFlow<List<Quote>> = repository.allItemsFlowIfAvailable()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private fun QuoteRepository.allItemsFlowIfAvailable(): Flow<List<Quote>> = this.allQuotes

    // Portfolios logically from Room
    val allPortfolios: StateFlow<List<Portfolio>> = repository.allPortfolios
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        loadFavorites()
    }

    private fun loadFavorites() {
        val favs = sharedPrefs.getStringSet("favorites", emptySet()) ?: emptySet()
        _favoritedDesignIds.value = favs.toSet()
    }

    fun toggleFavorite(designId: String) {
        val current = _favoritedDesignIds.value.toMutableSet()
        if (current.contains(designId)) {
            current.remove(designId)
        } else {
            current.add(designId)
        }
        _favoritedDesignIds.value = current
        sharedPrefs.edit().putStringSet("favorites", current).apply()
    }

    // Material Estimator Logic
    fun calculateSft(lengthFt: Double, widthFt: Double, quantity: Int): Double {
        return lengthFt * widthFt * quantity
    }

    fun calculateCft(lengthFt: Double, widthFt: Double, thicknessIn: Double, quantity: Int): Double {
        return (lengthFt * widthFt * (thicknessIn / 12.0)) * quantity
    }

    fun estimateWoodCost(cft: Double, ratePerCft: Double): Double {
        return cft * ratePerCft
    }

    // Insert Quote
    fun saveQuote(
        clientName: String,
        projectName: String,
        designName: String,
        woodType: String,
        lengthFt: Double,
        widthFt: Double,
        thicknessIn: Double,
        quantity: Int,
        calculatedSft: Double,
        calculatedCft: Double,
        materialCost: Double,
        laborCost: Double,
        hardwareCost: Double,
        totalCost: Double
    ) {
        viewModelScope.launch {
            val quote = Quote(
                clientName = clientName.ifBlank { "Walk-in Customer" },
                projectName = projectName.ifBlank { "Custom Project" },
                designName = designName,
                woodType = woodType,
                lengthFeet = lengthFt,
                widthFeet = widthFt,
                thicknessInches = thicknessIn,
                quantity = quantity,
                calculatedSft = calculatedSft,
                calculatedCft = calculatedCft,
                materialCost = materialCost,
                laborCost = laborCost,
                hardwareCost = hardwareCost,
                totalCost = totalCost
            )
            repository.insertQuote(quote)
        }
    }

    fun deleteQuote(quote: Quote) {
        viewModelScope.launch {
            repository.deleteQuote(quote)
        }
    }

    // Add Portfolio
    fun addPortfolioItem(
        projectName: String,
        clientName: String,
        woodType: String,
        cost: Double,
        description: String,
        customImageUri: String? = null
    ) {
        viewModelScope.launch {
            val portfolio = Portfolio(
                projectName = projectName.ifBlank { "Furnishing Project" },
                clientName = clientName.ifBlank { "Local Resident" },
                woodType = woodType,
                cost = cost,
                description = description.ifBlank { "Custom wood craftsmanship completed to standard." },
                imageResName = if (customImageUri == null) "ic_workshop_banner" else null,
                customImageUri = customImageUri
            )
            repository.insertPortfolio(portfolio)
        }
    }

    fun deletePortfolio(portfolio: Portfolio) {
        viewModelScope.launch {
            repository.deletePortfolio(portfolio)
        }
    }
}

class KashtaKalaViewModelFactory(
    private val application: Application,
    private val repository: QuoteRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(KashtaKalaViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return KashtaKalaViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
