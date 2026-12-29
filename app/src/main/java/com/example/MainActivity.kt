package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.AbuGhalyRepository
import com.example.data.Product
import com.example.ui.CatalogViewModel
import com.example.ui.screens.BulkPriceScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProductEditorSheet
import com.example.ui.screens.QuickPriceEditSheet
import com.example.ui.screens.SummaryAccountScreen
import com.example.ui.theme.AbuGhalyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    CATALOG(R.string.nav_catalog, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "nav_catalog"),
    PRICING(R.string.nav_pricing, Icons.Rounded.PriceChange, Icons.Outlined.PriceChange, "nav_pricing"),
    HISTORY(R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    SUMMARY(R.string.nav_summary, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_summary"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AbuGhalyTheme {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUser = user,
                onSignedOut = { currentUser = null },
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUser: FirebaseUser,
    onSignedOut: () -> Unit,
) {
    val uid = currentUser.uid
    val vm: CatalogViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CatalogViewModel(AbuGhalyRepository(db), uid)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val productsState by vm.productsState.collectAsStateWithLifecycle()
    val filteredProducts by vm.filteredProducts.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val historyState by vm.historyState.collectAsStateWithLifecycle()
    val preferences by vm.preferencesState.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.CATALOG) }
    var editorProduct by remember { mutableStateOf<Product?>(null) }
    var showProductEditor by remember { mutableStateOf(false) }
    var quickPriceProduct by remember { mutableStateOf<Product?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentTab != AppTab.CATALOG) {
        BackHandler { currentTab = AppTab.CATALOG }
    }

    AbuGhalyTheme(darkTheme = preferences.darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (currentTab == AppTab.CATALOG) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editorProduct = null
                                showProductEditor = true
                            },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text(stringResource(R.string.add_product)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_product_fab"),
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.titleRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.titleRes)) },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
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
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.titleRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.titleRes)) },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val contentModifier = Modifier.widthIn(max = 840.dp)
                        when (currentTab) {
                            AppTab.CATALOG -> CatalogScreen(
                                productsState = productsState,
                                filteredProducts = filteredProducts,
                                filterState = filterState,
                                shopName = preferences.shopName,
                                currency = preferences.currency,
                                isBusy = isBusy,
                                onSearchChange = vm::updateSearchQuery,
                                onCategorySelect = vm::selectCategory,
                                onAvailabilitySelect = vm::selectAvailability,
                                onSortSelect = vm::selectSort,
                                onClearFilters = vm::clearFilters,
                                onSeedStarter = vm::seedStarterCatalog,
                                onAddProductClick = {
                                    editorProduct = null
                                    showProductEditor = true
                                },
                                onEditProductClick = { prod ->
                                    editorProduct = prod
                                    showProductEditor = true
                                },
                                onQuickPriceClick = { prod -> quickPriceProduct = prod },
                                onStepPrice = { prod, next ->
                                    vm.updatePriceQuick(prod, next, "تعديل سريع")
                                },
                                onToggleAvailability = vm::toggleAvailability,
                                modifier = contentModifier,
                            )

                            AppTab.PRICING -> BulkPriceScreen(
                                productsState = productsState,
                                currency = preferences.currency,
                                isBusy = isBusy,
                                computeAdjustedPrice = vm::computeAdjustedPrice,
                                onApplyBulkUpdate = { updates, mode, note ->
                                    vm.applyBulkPriceUpdate(updates, mode, note)
                                },
                                onQuickSavePrice = { prod, price, note ->
                                    vm.updatePriceQuick(prod, price, note)
                                },
                                onSeedStarter = vm::seedStarterCatalog,
                                modifier = contentModifier,
                            )

                            AppTab.HISTORY -> HistoryScreen(
                                historyState = historyState,
                                currency = preferences.currency,
                                onDeleteEntry = vm::deleteHistoryEntry,
                                modifier = contentModifier,
                            )

                            AppTab.SUMMARY -> SummaryAccountScreen(
                                productsState = productsState,
                                preferences = preferences,
                                userEmail = currentUser.email,
                                userDisplayName = currentUser.displayName,
                                isBusy = isBusy,
                                onToggleDarkTheme = vm::toggleDarkTheme,
                                onSavePreferences = { name, curr, phone ->
                                    vm.savePreferences(name, curr, phone, preferences.darkTheme)
                                },
                                onSignOut = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut,
                                    )
                                },
                                onMessage = { msg ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }

            if (showProductEditor) {
                ProductEditorSheet(
                    editingProduct = editorProduct,
                    currency = preferences.currency,
                    isBusy = isBusy,
                    onDismiss = { showProductEditor = false },
                    onSave = { input ->
                        val target = editorProduct
                        if (target == null) {
                            vm.addProduct(input) { showProductEditor = false }
                        } else {
                            vm.updateProduct(target, input) { showProductEditor = false }
                        }
                    },
                    onDelete = { prod ->
                        vm.deleteProduct(prod) { showProductEditor = false }
                    },
                )
            }

            val priceTarget = quickPriceProduct
            if (priceTarget != null) {
                QuickPriceEditSheet(
                    product = priceTarget,
                    currency = preferences.currency,
                    isBusy = isBusy,
                    onDismiss = { quickPriceProduct = null },
                    onConfirm = { newPrice, note ->
                        vm.updatePriceQuick(priceTarget, newPrice, note) {
                            quickPriceProduct = null
                        }
                    },
                )
            }
        }
    }
}
