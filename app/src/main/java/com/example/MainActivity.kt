package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CafeRepository
import com.example.data.ImageQrUtils
import com.example.data.signOutUser
import com.example.ui.components.GoogleMapsReviewDialog
import com.example.ui.screens.AdminLiveBookingsTab
import com.example.ui.screens.AdminLoggerAndRevenueTab
import com.example.ui.screens.AdminSettingsTab
import com.example.ui.screens.AdminStationControlTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingCheckoutSheet
import com.example.ui.screens.CafeMenuPlaceholderScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.MyBookingsScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NexusArenaTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceContainer
import com.example.ui.viewmodel.CafeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexusArenaTheme {
                NexusArenaApp()
            }
        }
    }
}

private enum class CustomerTab(val label: String, val icon: ImageVector) {
    ARENA("Arena", Icons.Filled.SportsEsports),
    BOOKINGS("My Slots", Icons.Filled.ConfirmationNumber),
    CAFE("Cafe Menu", Icons.Filled.LocalCafe),
}

private enum class AdminTab(val label: String, val icon: ImageVector) {
    BOOKINGS("Bookings", Icons.Filled.ReceiptLong),
    STATIONS("Stations", Icons.Filled.Tune),
    REVENUE("Logger & ₹", Icons.Filled.Analytics),
    SETTINGS("Settings", Icons.Filled.Settings),
}

@Composable
private fun NexusArenaApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var requestedAdminPortal by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                requestedAdminPortal = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { adminRequested ->
                requestedAdminPortal = adminRequested
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedCafeShell(
                uid = uid,
                email = user.email ?: "player@gmail.com",
                displayName = user.displayName ?: (user.email?.substringBefore("@") ?: "Player"),
                photoUrl = user.photoUrl?.toString(),
                emailVerified = user.isEmailVerified,
                requestedAdminPortal = requestedAdminPortal,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCafeShell(
    uid: String,
    email: String,
    displayName: String,
    photoUrl: String?,
    emailVerified: Boolean,
    requestedAdminPortal: Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CafeViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CafeViewModel(
                    repository = CafeRepository(db),
                    currentUserId = uid,
                    currentUserEmail = email,
                    currentUserName = displayName,
                    currentUserPhotoUrl = photoUrl,
                    emailVerified = emailVerified,
                    requestedAdminPortal = requestedAdminPortal,
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isAdminMode by viewModel.isAdminMode.collectAsStateWithLifecycle()
    val cafeConfig by viewModel.cafeConfig.collectAsStateWithLifecycle()
    val stationsState by viewModel.stationsState.collectAsStateWithLifecycle()
    val myBookingsState by viewModel.myBookingsState.collectAsStateWithLifecycle()
    val adminBookingsState by viewModel.adminBookingsState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val revenueSummary by viewModel.revenueSummary.collectAsStateWithLifecycle()
    val nowEpochMs by viewModel.nowEpochMs.collectAsStateWithLifecycle()
    val checkoutDraft by viewModel.checkoutDraft.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val pendingReviewBooking by viewModel.pendingReviewBooking.collectAsStateWithLifecycle()

    var customerTab by remember { mutableStateOf(CustomerTab.ARENA) }
    var adminTab by remember { mutableStateOf(AdminTab.BOOKINGS) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Back navigation handler for secondary tabs and Admin Mode
    BackHandler(enabled = isAdminMode || customerTab != CustomerTab.ARENA) {
        when {
            isAdminMode && adminTab != AdminTab.BOOKINGS -> adminTab = AdminTab.BOOKINGS
            isAdminMode -> viewModel.toggleAdminMode(false)
            customerTab != CustomerTab.ARENA -> customerTab = CustomerTab.ARENA
        }
    }

    val openMapsReview: () -> Unit = {
        val launched = ImageQrUtils.launchSafeExternalUrl(context, cafeConfig.googleMapsReviewUrl)
        if (!launched) {
            viewModel.showMessage("Configure a valid Google Maps Review URL in Admin Settings.")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBackground,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianSurface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isAdminMode) Icons.Filled.Dashboard else Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = if (isAdminMode) NeonMagenta else ElectricCyan,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isAdminMode) "OWNER ADMIN PANEL" else cafeConfig.cafeName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    actions = {
                        if (isAdmin) {
                            Surface(
                                onClick = { viewModel.toggleAdminMode(!isAdminMode) },
                                shape = RoundedCornerShape(50),
                                color = if (isAdminMode) ElectricCyan.copy(alpha = 0.18f) else NeonMagenta.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, if (isAdminMode) ElectricCyan else NeonMagenta),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("toggle_admin_mode_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isAdminMode) Icons.Filled.SportsEsports else Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = if (isAdminMode) ElectricCyan else NeonMagenta,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isAdminMode) "Player" else "Admin",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isAdminMode) ElectricCyan else NeonMagenta,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { signOutUser(credentialManager, scope) },
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign Out",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        if (isAdminMode) {
                            AdminTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = adminTab == tab,
                                    onClick = { adminTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonMagenta,
                                        selectedTextColor = NeonMagenta,
                                        indicatorColor = NeonMagenta.copy(alpha = 0.18f),
                                    ),
                                )
                            }
                        } else {
                            CustomerTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = customerTab == tab,
                                    onClick = { customerTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("customer_tab_${tab.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    ),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = ObsidianSurfaceContainer,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        if (isAdminMode) {
                            AdminTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = adminTab == tab,
                                    onClick = { adminTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                )
                            }
                        } else {
                            CustomerTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = customerTab == tab,
                                    onClick = { customerTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        if (isAdminMode) {
                            when (adminTab) {
                                AdminTab.BOOKINGS -> AdminLiveBookingsTab(
                                    bookingsState = adminBookingsState,
                                    nowEpochMs = nowEpochMs,
                                    onApproveBooking = viewModel::approveBooking,
                                    onCompleteBooking = viewModel::completeBooking,
                                    onRejectBooking = viewModel::rejectBooking,
                                )

                                AdminTab.STATIONS -> AdminStationControlTab(
                                    stationsState = stationsState,
                                    nowEpochMs = nowEpochMs,
                                    onSetStatus = { station, st -> viewModel.setStationStatus(station, st) },
                                    onExtendTimer = viewModel::extendStationTimer,
                                    onSeedInventory = viewModel::seedInventoryNow,
                                )

                                AdminTab.REVENUE -> AdminLoggerAndRevenueTab(
                                    cafeConfig = cafeConfig,
                                    revenueSummary = revenueSummary,
                                    activityLogsState = activityLogsState,
                                    onLogTekkenCoins = viewModel::logTekkenCoinPack,
                                    onLogBoardGame = viewModel::logBoardGameMatch,
                                )

                                AdminTab.SETTINGS -> AdminSettingsTab(
                                    cafeConfig = cafeConfig,
                                    isSaving = isMutating,
                                    onSaveConfig = viewModel::saveCafeSettings,
                                    onShowMessage = viewModel::showMessage,
                                )
                            }
                        } else {
                            when (customerTab) {
                                CustomerTab.ARENA -> CustomerHomeScreen(
                                    cafeConfig = cafeConfig,
                                    stationsState = stationsState,
                                    nowEpochMs = nowEpochMs,
                                    onBookStation = viewModel::openStationCheckout,
                                    onBuyTekkenCoins = { packs -> viewModel.openTekkenCoinsCheckout(packs, cafeConfig) },
                                    onBookBoardGame = { name, id, code ->
                                        viewModel.openBoardGameCheckout(name, id, code, cafeConfig)
                                    },
                                    onOpenGoogleMapsReview = openMapsReview,
                                )

                                CustomerTab.BOOKINGS -> MyBookingsScreen(
                                    bookingsState = myBookingsState,
                                    nowEpochMs = nowEpochMs,
                                    onSubmitUtr = viewModel::submitUtrForExistingBooking,
                                    onCancelBooking = viewModel::cancelMyBooking,
                                    onOpenGoogleMapsReview = openMapsReview,
                                )

                                CustomerTab.CAFE -> CafeMenuPlaceholderScreen(
                                    cafeConfig = cafeConfig,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // UPI Checkout Modal Bottom Sheet
    val activeDraft = checkoutDraft
    if (activeDraft != null) {
        BookingCheckoutSheet(
            draft = activeDraft,
            cafeConfig = cafeConfig,
            isSubmitting = isMutating,
            onDismiss = viewModel::closeCheckout,
            onShowMessage = viewModel::showMessage,
            onConfirmBooking = { slotLabel, durationHours, quantity, paymentMethod, utr ->
                viewModel.submitBooking(
                    draft = activeDraft,
                    slotLabel = slotLabel,
                    durationHours = durationHours,
                    quantity = quantity,
                    paymentMethod = paymentMethod,
                    utrReference = utr,
                    onSuccess = { customerTab = CustomerTab.BOOKINGS },
                )
            },
        )
    }

    // Automatic Google Maps Review Prompt Modal when a booking completes
    val reviewBooking = pendingReviewBooking
    if (reviewBooking != null && !isAdminMode) {
        GoogleMapsReviewDialog(
            booking = reviewBooking,
            cafeName = cafeConfig.cafeName,
            onRateNow = {
                viewModel.acknowledgeReviewPrompt(reviewBooking.id)
                openMapsReview()
            },
            onDismiss = {
                viewModel.acknowledgeReviewPrompt(reviewBooking.id)
            },
        )
    }
}
