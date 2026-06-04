package com.example.ui.screens

import android.content.Context
import com.example.ui.KashtaKalaViewModel
import com.example.ui.KashtaKalaViewModelFactory
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

enum class AppTab(
    val title: String, 
    val iconFilled: androidx.compose.ui.graphics.vector.ImageVector, 
    val iconOutlined: androidx.compose.ui.graphics.vector.ImageVector
) {
    CATALOG("Catalog", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    ESTIMATOR("Estimator", Icons.Filled.SquareFoot, Icons.Outlined.SquareFoot),
    QUOTES("Quotes", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    PORTFOLIO("Portfolio", Icons.Filled.Handyman, Icons.Outlined.Handyman)
}

@Composable
fun DashboardScreen(
    viewModel: KashtaKalaViewModel,
    modifier: Modifier = Modifier
) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    
    // Safety check session PIN challenge
    val appPinCode by viewModel.appPinCode.collectAsStateWithLifecycle()
    var pinAuthenticated by remember { mutableStateOf(appPinCode == null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    // Synchronize pin state if deleted
    LaunchedEffect(appPinCode) {
        if (appPinCode == null) {
            pinAuthenticated = true
        }
    }

    if (!isLoggedIn) {
        AuthScreen(viewModel = viewModel, modifier = modifier)
        return
    }

    if (appPinCode != null && !pinAuthenticated) {
        // Safe Keypad lock overlay
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "App PIN Lock Active",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Please enter the configuration 4-digit code to resume work.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { 
                        if (it.length <= 4) pinInput = it
                        pinError = false
                    },
                    label = { Text("4-Digit Access PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(180.dp).testTag("pin_lock_input")
                )

                if (pinError) {
                    Text(
                        text = "Incorrect access code. Try again.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (pinInput == appPinCode) {
                            pinAuthenticated = true
                        } else {
                            pinError = true
                            pinInput = ""
                        }
                    },
                    modifier = Modifier.width(180.dp).testTag("pin_unlock_submit")
                ) {
                    Text("Unlock")
                }
            }
        }
        return
    }

    var selectedTab by remember { mutableStateOf(AppTab.CATALOG) }
    var showProfileScreen by remember { mutableStateOf(false) }
    var activePaymentQuote by remember { mutableStateOf<Quote?>(null) }
    
    // Shared state between Catalog & Estimator
    var activeLengthFt by remember { mutableStateOf("6.0") }
    var activeWidthFt by remember { mutableStateOf("3.0") }
    var activeThicknessIn by remember { mutableStateOf("2.0") }
    var activeQty by remember { mutableStateOf("1") }
    var activeWoodType by remember { mutableStateOf(WOOD_TYPES[0]) }
    var activeDesignName by remember { mutableStateOf("Custom Board Wood") }
    
    // Shared reference to navigate instantly
    val loadPresetIntoEstimator: (DesignItem) -> Unit = { item ->
        activeLengthFt = item.standardLengthFt.toString()
        activeWidthFt = item.standardWidthFt.toString()
        activeThicknessIn = item.standardThicknessIn.toString()
        activeQty = "1"
        activeDesignName = item.name
        selectedTab = AppTab.ESTIMATOR
        showProfileScreen = false
        activePaymentQuote = null
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (!showProfileScreen && activePaymentQuote == null) {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                ) {
                    AppTab.values().forEach { tab ->
                        val isSelected = selectedTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) tab.iconFilled else tab.iconOutlined,
                                    contentDescription = tab.title
                                )
                            },
                            label = { Text(tab.title, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header bar
            LargeHeaderSection(
                viewModel = viewModel,
                isProfileOpen = showProfileScreen,
                onProfileToggle = { 
                    showProfileScreen = !showProfileScreen
                    activePaymentQuote = null 
                }
            )

            if (activePaymentQuote != null) {
                PaymentScreen(
                    viewModel = viewModel,
                    quote = activePaymentQuote!!,
                    onPaymentSuccess = {
                        // Success update
                    },
                    onBack = { activePaymentQuote = null },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (showProfileScreen) {
                ProfileScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Main Content area with animated transitions
                AnimatedContent(
                    targetState = selectedTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220, delayMillis = 90)) togetherWith fadeOut(animationSpec = tween(90))
                    },
                    label = "tab_transition"
                ) { targetTab ->
                    when (targetTab) {
                        AppTab.CATALOG -> {
                            CatalogTab(
                                viewModel = viewModel,
                                onEstimatePreset = loadPresetIntoEstimator
                            )
                        }
                        AppTab.ESTIMATOR -> {
                            EstimatorTab(
                                viewModel = viewModel,
                                lengthFt = activeLengthFt,
                                widthFt = activeWidthFt,
                                thicknessIn = activeThicknessIn,
                                qty = activeQty,
                                selectedWood = activeWoodType,
                                designPresetLabel = activeDesignName,
                                onLengthChange = { activeLengthFt = it },
                                onWidthChange = { activeWidthFt = it },
                                onThicknessChange = { activeThicknessIn = it },
                                onQtyChange = { activeQty = it },
                                onWoodChange = { activeWoodType = it },
                                onDesignLabelChange = { activeDesignName = it },
                                onNavigateToQuotes = { selectedTab = AppTab.QUOTES }
                            )
                        }
                        AppTab.QUOTES -> {
                            QuotesTab(
                                viewModel = viewModel,
                                estimatorLength = activeLengthFt.toDoubleOrNull() ?: 0.0,
                                estimatorWidth = activeWidthFt.toDoubleOrNull() ?: 0.0,
                                estimatorThickness = activeThicknessIn.toDoubleOrNull() ?: 0.0,
                                estimatorQty = activeQty.toIntOrNull() ?: 1,
                                estimatorWood = activeWoodType,
                                estimatorDesignName = activeDesignName,
                                onPayQuote = { activePaymentQuote = it }
                            )
                        }
                        AppTab.PORTFOLIO -> {
                            PortfolioTab(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LargeHeaderSection(
    viewModel: KashtaKalaViewModel,
    isProfileOpen: Boolean = false,
    onProfileToggle: () -> Unit = {}
) {
    val isDark by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Handyman,
                        contentDescription = "Kashta-Kala Logo",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Kashta-Kala",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Secured Wood Artisan Sales & Estimation",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { viewModel.toggleDarkMode() },
                    modifier = Modifier.testTag("theme_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = "Toggle Dark Mode",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                
                if (isLoggedIn) {
                    IconButton(
                        onClick = onProfileToggle,
                        modifier = Modifier.testTag("profile_top_btn")
                    ) {
                        Icon(
                            imageVector = if (isProfileOpen) Icons.Filled.Home else Icons.Filled.AccountCircle,
                            contentDescription = "View Profile Security",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// ======================== TAB 1: DESIGN CATALOG ========================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogTab(
    viewModel: KashtaKalaViewModel,
    onEstimatePreset: (DesignItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val favoritedIds by viewModel.favoritedDesignIds.collectAsStateWithLifecycle()

    val categories = listOf("All", "Sofa", "Bed", "Cabinet")

    val filteredDesigns = PRELOADED_DESIGNS.filter { item ->
        val matchesSearch = item.name.contains(searchQuery, ignoreCase = true) || 
                            item.description.contains(searchQuery, ignoreCase = true)
        val matchesCat = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCat
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Modern Designs Portfolio",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
            Text(
                text = "Pre-loaded high-end architectural concepts to show customers. Tap 'Estimate Wood' to auto-calculate raw materials instantly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input"),
                placeholder = { Text("Search catalog items...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        if (filteredDesigns.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No designs match your criteria",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredDesigns) { design ->
                val isFav = favoritedIds.contains(design.id)
                DesignCatalogCard(
                    design = design,
                    isFavorite = isFav,
                    onFavoriteToggle = { viewModel.toggleFavorite(design.id) },
                    onEstimate = { onEstimatePreset(design) }
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun DesignCatalogCard(
    design: DesignItem,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onEstimate: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catalog_card_${design.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Image(
                    painter = painterResource(id = design.imageResId),
                    contentDescription = design.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SuggestionChip(
                        onClick = {},
                        label = { Text(design.category, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        )
                    )
                    
                    IconButton(
                        onClick = onFavoriteToggle,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier.size(36.dp).testTag("fav_btn_${design.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = design.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.SquareFoot,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Dimensions: ${design.standardLengthFt}ft × ${design.standardWidthFt}ft × ${design.standardThicknessIn}in",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = design.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DIFFICULTY RANK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = design.difficulty,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = when (design.difficulty) {
                                "Hard" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                    
                    Button(
                        onClick = onEstimate,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("estimate_preset_btn_${design.id}")
                    ) {
                        Icon(Icons.Filled.SquareFoot, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Estimate Wood")
                    }
                }
            }
        }
    }
}

// ======================== TAB 2: WOOD ESTIMATOR ========================

@Composable
fun EstimatorTab(
    viewModel: KashtaKalaViewModel,
    lengthFt: String,
    widthFt: String,
    thicknessIn: String,
    qty: String,
    selectedWood: WoodType,
    designPresetLabel: String,
    onLengthChange: (String) -> Unit,
    onWidthChange: (String) -> Unit,
    onThicknessChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onWoodChange: (WoodType) -> Unit,
    onDesignLabelChange: (String) -> Unit,
    onNavigateToQuotes: () -> Unit
) {
    val lVal = lengthFt.toDoubleOrNull() ?: 0.0
    val wVal = widthFt.toDoubleOrNull() ?: 0.0
    val tVal = thicknessIn.toDoubleOrNull() ?: 0.0
    val qVal = qty.toIntOrNull() ?: 1

    val sft = viewModel.calculateSft(lVal, wVal, qVal)
    val cft = viewModel.calculateCft(lVal, wVal, tVal, qVal)
    val materialCost = viewModel.estimateWoodCost(cft, selectedWood.ratePerCft)
    
    val indianCurrencyFormat = DecimalFormat("##,##,###.00")
    val cftFormat = DecimalFormat("0.00")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Material Math Estimator",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
            Text(
                text = "Enter dimensions below. The app uses standard commercial thickness conversion to dynamically compute board footage and costs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (designPresetLabel != "Custom Board Wood") {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Using Dimensions Preset:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = designPresetLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        IconButton(onClick = { onDesignLabelChange("Custom Board Wood") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear preset")
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "1. BOARD DIMENSIONS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = lengthFt,
                            onValueChange = { onLengthChange(it) },
                            label = { Text("Length (ft)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("length_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = widthFt,
                            onValueChange = { onWidthChange(it) },
                            label = { Text("Width (ft)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("width_input"),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = thicknessIn,
                            onValueChange = { onThicknessChange(it) },
                            label = { Text("Thickness (in)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("thickness_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = qty,
                            onValueChange = { onQtyChange(it) },
                            label = { Text("Quantity") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qty_input"),
                            singleLine = true
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "2. WOOD MATERIAL SELECTION",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    WOOD_TYPES.forEach { wood ->
                        val isSelected = wood.name == selectedWood.name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent)
                                .clickable { onWoodChange(wood) }
                                .padding(10.dp)
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onWoodChange(wood) },
                                modifier = Modifier.testTag("radio_wood_${wood.name.lowercase().replace(" ", "_")}")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = wood.name,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "(${wood.localName})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                Text(
                                    text = wood.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "₹${wood.ratePerCft.toInt()}",
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "/CFT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ESTIMATED TOTALS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "₹${indianCurrencyFormat.format(materialCost)}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "Timber & Lumber Raw Cost (INR)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(90.dp, 45.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "3D Plank File",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${cftFormat.format(sft)} SFT",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Surface Area",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${cftFormat.format(cft)} CFT",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Wood Volume",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "₹${selectedWood.ratePerCft.toInt()}/cft",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Base Rate Used",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = onNavigateToQuotes,
                        modifier = Modifier.fillMaxWidth().testTag("navigate_invoice_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Bid Quote Screen", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CARPENTRY MATH FORMULA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "1. SFT (Square Feet) = Length(ft) × Width(ft) × Qty\n" +
                               "2. CFT (Cubic Feet) = Area(SFT) × Thickness(inches) ÷ 12",
                        style = MaterialTheme.typography.labelSmall,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ======================== TAB 3: PRICE QUOTE ========================

@Composable
fun QuotesTab(
    viewModel: KashtaKalaViewModel,
    estimatorLength: Double,
    estimatorWidth: Double,
    estimatorThickness: Double,
    estimatorQty: Int,
    estimatorWood: WoodType,
    estimatorDesignName: String,
    onPayQuote: (Quote) -> Unit
) {
    val quotesList by viewModel.allQuotes.collectAsStateWithLifecycle()
    val paidQuoteIds by viewModel.paidQuoteIds.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var clientName by remember { mutableStateOf("") }
    var projectName by remember { mutableStateOf("") }
    var laborCostInput by remember { mutableStateOf("") }
    var hardwareCostInput by remember { mutableStateOf("") }

    val cft = viewModel.calculateCft(estimatorLength, estimatorWidth, estimatorThickness, estimatorQty)
    val sft = viewModel.calculateSft(estimatorLength, estimatorWidth, estimatorQty)
    val calculatedMaterialCost = viewModel.estimateWoodCost(cft, estimatorWood.ratePerCft)

    val laborCost = laborCostInput.toDoubleOrNull() ?: 0.0
    val hardwareCost = hardwareCostInput.toDoubleOrNull() ?: 0.0
    val totalEstimatedPrice = calculatedMaterialCost + laborCost + hardwareCost

    val fmt = DecimalFormat("##,##,###.00")
    val cftFmt = DecimalFormat("0.00")

    var isAddingQuote by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Professional Quotes",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Review saved quotes or build new custom bids to send directly to your customers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Button(
                    onClick = { isAddingQuote = !isAddingQuote },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (isAddingQuote) Icons.Filled.Close else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isAddingQuote) "Cancel" else "New Quote")
                }
            }
        }

        if (isAddingQuote) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("add_quote_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "A. DESIGN SPECIFICATIONS & SOURCE",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(modifier = Modifier.padding(bottom = 12.dp)) {
                            Column {
                                Text(
                                    text = "Current Estimator Plank: $estimatorDesignName ($estimatorQty Pcs)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Timber: ${estimatorWood.name} | SFT: ${cftFmt.format(sft)} | CFT: ${cftFmt.format(cft)} | Raw Wood: ₹${fmt.format(calculatedMaterialCost)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Text(
                            text = "B. PROJECT DETAILS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        OutlinedTextField(
                            value = clientName,
                            onValueChange = { clientName = it },
                            label = { Text("Client Name") },
                            placeholder = { Text("e.g. Anand Kumar") },
                            modifier = Modifier.fillMaxWidth().testTag("quote_client_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = projectName,
                            onValueChange = { projectName = it },
                            label = { Text("Project / Item Name") },
                            placeholder = { Text("e.g. Teak Wood Dining Table") },
                            modifier = Modifier.fillMaxWidth().testTag("quote_project_input"),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "C. ADDITIONAL FEES & CHARGES",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = laborCostInput,
                                onValueChange = { laborCostInput = it },
                                label = { Text("Labor Craft Fee (₹)") },
                                placeholder = { Text("e.g. 5000") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("quote_labor_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = hardwareCostInput,
                                onValueChange = { hardwareCostInput = it },
                                label = { Text("Hardware Fittings (₹)") },
                                placeholder = { Text("e.g. 2500") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("quote_hardware_input"),
                                singleLine = true
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "ESTIMATED TOTAL CONSOLE PRICE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "₹${fmt.format(totalEstimatedPrice)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.saveQuote(
                                    clientName = clientName,
                                    projectName = projectName,
                                    designName = estimatorDesignName,
                                    woodType = estimatorWood.name,
                                    lengthFt = estimatorLength,
                                    widthFt = estimatorWidth,
                                    thicknessIn = estimatorThickness,
                                    quantity = estimatorQty,
                                    calculatedSft = sft,
                                    calculatedCft = cft,
                                    materialCost = calculatedMaterialCost,
                                    laborCost = laborCost,
                                    hardwareCost = hardwareCost,
                                    totalCost = totalEstimatedPrice
                                )
                                clientName = ""
                                projectName = ""
                                laborCostInput = ""
                                hardwareCostInput = ""
                                isAddingQuote = false
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_quote_submit_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.Done, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock & Record Quote in Ledger", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Carpentry Estimates Ledger",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (quotesList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ledger is currently empty.\nUse the 'Estimator' or click 'New Quote'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(quotesList) { quote ->
                val isPaid = paidQuoteIds.contains(quote.id)
                QuoteLedgerItem(
                    quote = quote,
                    isPaid = isPaid,
                    onPayClick = { onPayQuote(quote) },
                    onDelete = { viewModel.deleteQuote(quote) },
                    onShare = {
                        val shareText = buildString {
                            appendLine("🔨 KASHTA-KALA CONTRACT ESTIMATE 🔨")
                            appendLine("=================================")
                            appendLine("Client: ${quote.clientName}")
                            appendLine("Project: ${quote.projectName}")
                            appendLine("Material: ${quote.woodType}")
                            appendLine("Planks: ${quote.quantity} pcs (${quote.lengthFeet}ft × ${quote.widthFeet}ft × ${quote.thicknessInches}in)")
                            appendLine("Volume: ${cftFmt.format(quote.calculatedCft)} CFT")
                            appendLine("---------------------------------")
                            appendLine("1. Lumber timber value: ₹${fmt.format(quote.materialCost)}")
                            appendLine("2. Labor Craftsmanship: ₹${fmt.format(quote.laborCost)}")
                            appendLine("3. Hardwares/Fittings: ₹${fmt.format(quote.hardwareCost)}")
                            appendLine("=================================")
                            appendLine("FINAL BID PRICE: ₹${fmt.format(quote.totalCost)}")
                            appendLine("=================================")
                            appendLine("Issued via Kashta-Kala Digital Assist.")
                        }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Share Contract Proposal")
                        context.startActivity(shareIntent)
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun QuoteLedgerItem(
    quote: Quote,
    isPaid: Boolean,
    onPayClick: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    val dateString = formatter.format(Date(quote.timestamp))

    val money = DecimalFormat("##,##,###.00")
    val decimal = DecimalFormat("0.00")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quote_item_${quote.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = quote.clientName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isPaid) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "PAID ✔",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Text(
                        text = quote.projectName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${money.format(quote.totalCost)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${decimal.format(quote.calculatedCft)} CFT | ${quote.woodType}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("expand_quote_btn_${quote.id}")
                ) {
                    Text(if (expanded) "Hide Details" else "Expand details")
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = "MEASUREMENT BREAKDOWN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• Area: ${quote.lengthFeet}ft × ${quote.widthFeet}ft × ${quote.quantity} = ${decimal.format(quote.calculatedSft)} SFT\n" +
                               "• Volume: ${decimal.format(quote.calculatedSft)} SFT × ${quote.thicknessInches}in ÷ 12 = ${decimal.format(quote.calculatedCft)} CFT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "VALUATION REPORT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1. Raw Timber Wood value:", style = MaterialTheme.typography.bodySmall)
                        Text("₹${money.format(quote.materialCost)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("2. Labor Craftsmanship Guild Fee:", style = MaterialTheme.typography.bodySmall)
                        Text("₹${money.format(quote.laborCost)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("3. Hardware & Fasteners Value:", style = MaterialTheme.typography.bodySmall)
                        Text("₹${money.format(quote.hardwareCost)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("CONSOLIDATED PRICE:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text("₹${money.format(quote.totalCost)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier.weight(1f).testTag("delete_quote_btn_${quote.id}"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }

                        if (!isPaid) {
                            Button(
                                onClick = onPayClick,
                                modifier = Modifier.weight(1f).testTag("pay_quote_btn_${quote.id}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pay Now")
                            }
                        } else {
                            Button(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier.weight(1f).testTag("paid_disabled_btn_${quote.id}"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Paid")
                            }
                        }
                        
                        Button(
                            onClick = onShare,
                            modifier = Modifier.weight(1.2f).testTag("share_quote_btn_${quote.id}"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Send Contract")
                        }
                    }
                }
            }
        }
    }
}

// ======================== TAB 4: MY PORTFOLIO ========================

@Composable
fun PortfolioTab(viewModel: KashtaKalaViewModel) {
    val portfolios by viewModel.allPortfolios.collectAsStateWithLifecycle()
    var isAddingPortfolio by remember { mutableStateOf(false) }

    var projName by remember { mutableStateOf("") }
    var cliName by remember { mutableStateOf("") }
    var wdType by remember { mutableStateOf("Teak Wood") }
    var cstVal by remember { mutableStateOf("") }
    var descNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Finished Works",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "A virtual portfolio of your premium woodwork completed recently. Swipe dynamically as credentials for walking customers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { isAddingPortfolio = !isAddingPortfolio },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (isAddingPortfolio) Icons.Filled.Close else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isAddingPortfolio) "Discard" else "Add Work")
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${portfolios.size + 3}", 
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Projects Delivered",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    Divider(modifier = Modifier.height(30.dp).width(1.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Licensed",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Artisan Badge",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        if (isAddingPortfolio) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("add_portfolio_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "REGISTER COMPLETED CLIENT DELIVERABLE",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = projName,
                            onValueChange = { projName = it },
                            label = { Text("Project Title (e.g. Traditional Mandir Door)") },
                            modifier = Modifier.fillMaxWidth().testTag("port_title_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cliName,
                            onValueChange = { cliName = it },
                            label = { Text("Client Name (e.g. Verma Family)") },
                            modifier = Modifier.fillMaxWidth().testTag("port_client_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = wdType,
                                onValueChange = { wdType = it },
                                label = { Text("Wood Variety") },
                                modifier = Modifier.weight(1f).testTag("port_wood_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = cstVal,
                                onValueChange = { cstVal = it },
                                label = { Text("Contract Cost (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("port_cost_input"),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = descNote,
                            onValueChange = { descNote = it },
                            label = { Text("Craft details (e.g. PU Polish finish, blind joints)") },
                            modifier = Modifier.fillMaxWidth().testTag("port_desc_input"),
                            minLines = 2
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Button(
                            onClick = {
                                viewModel.addPortfolioItem(
                                    projectName = projName,
                                    clientName = cliName,
                                    woodType = wdType,
                                    cost = cstVal.toDoubleOrNull() ?: 0.0,
                                    description = descNote
                                )
                                projName = ""
                                cliName = ""
                                wdType = "Teak Wood"
                                cstVal = ""
                                descNote = ""
                                isAddingPortfolio = false
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_portfolio_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.Done, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Publish to Showcase", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Artisan Digital Showcase",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (portfolios.isNotEmpty()) {
            items(portfolios) { item ->
                PortfolioShowcaseCard(
                    title = item.projectName,
                    clientName = item.clientName,
                    woodType = item.woodType,
                    cost = item.cost,
                    description = item.description,
                    customResId = R.drawable.img_workshop_banner_1780554345770, 
                    onDelete = { viewModel.deletePortfolio(item) },
                    showDelete = true
                )
            }
        }

        item {
            PortfolioShowcaseCard(
                title = "Traditional Hand-carved Ornate Entrance Door",
                clientName = "Gaurav Singhal, JP Nagar",
                woodType = "Teak Wood (Ságon)",
                cost = 78000.0,
                description = "Handworked 4-inch depth timber carrying standard sunburst relief engraving. Fastened with tight blind joints and finished in triple-coat wet glass polyurethane.",
                customResId = R.drawable.img_workshop_banner_1780554345770,
                showDelete = false
            )
        }

        item {
            PortfolioShowcaseCard(
                title = "Minimalist Floating Walnut Platform Bed",
                clientName = "Ananya Nair, Indiranagar",
                woodType = "Premium Black Walnut",
                cost = 55000.0,
                description = "Platform bed showing high-end finger-joint joinery, hidden side shelves, and an angled timber headboard context. Protected in organic beeswax smudge.",
                customResId = R.drawable.img_bed_design_1780554316706,
                showDelete = false
            )
        }

        item {
            PortfolioShowcaseCard(
                title = "Luxury Indian Teakwood Modular Sofa Frame",
                clientName = "Colonel Sharma, Cantonment",
                woodType = "Nilambur Teakwood",
                cost = 135000.0,
                description = "Heavy density structural couch carrying custom side cabinets and pegged supports. High density custom cushion fittings bundled.",
                customResId = R.drawable.img_sofa_design_1780554300970,
                showDelete = false
            )
        }

        item {
            Spacer(modifier = Modifier.padding(16.dp))
        }
    }
}

@Composable
fun PortfolioShowcaseCard(
    title: String,
    clientName: String,
    woodType: String,
    cost: Double,
    description: String,
    customResId: Int,
    onDelete: () -> Unit = {},
    showDelete: Boolean = false
) {
    val df = DecimalFormat("##,##,###")
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Image(
                painter = painterResource(id = customResId),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Client: $clientName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "₹${df.format(cost)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                SuggestionChip(
                    onClick = {},
                    label = { Text("Wood: $woodType", fontSize = 11.sp) }
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )

                if (showDelete) {
                    Spacer(modifier = Modifier.height(12.dp))
                    IconButton(
                        onClick = onDelete,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier.align(Alignment.End).testTag("delete_portfolio_item_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Completed Work",
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}
