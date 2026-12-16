package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLanguage
import com.example.core.EnglishCopy
import com.example.core.LocalAppLanguage
import com.example.core.LocalGameCopy
import com.example.core.UrduCopy
import com.example.core.configureAppCheck
import com.example.data.GameRepository
import com.example.model.CatalogItem
import com.example.model.ZoneType
import com.example.ui.AuthScreen
import com.example.ui.components.GameBottomBar
import com.example.ui.components.GameTab
import com.example.ui.components.GameTopHud
import com.example.ui.screens.AiDesignStudioScreen
import com.example.ui.screens.LifeAndMissionsScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.screens.OpenWorldScreen
import com.example.ui.screens.WorkshopScreen
import com.example.ui.signOut
import com.example.ui.theme.SiliconCraftTheme
import com.example.viewmodel.AiBlueprintViewModel
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            var language by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }
            val copy = if (language == AppLanguage.URDU) UrduCopy else EnglishCopy

            SiliconCraftTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppLanguage provides language,
                    LocalGameCopy provides copy
                ) {
                    AppNavigation(
                        onToggleLanguage = {
                            language = if (language == AppLanguage.URDU) {
                                AppLanguage.ENGLISH
                            } else {
                                AppLanguage.URDU
                            }
                        }
                    )
                }
            }
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(
    onToggleLanguage: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            onToggleLanguage = onToggleLanguage,
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            SiliconCraftGameShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Builder",
                onToggleLanguage = onToggleLanguage
            )
        }
    }
}

@Composable
fun SiliconCraftGameShell(
    currentUserId: String,
    displayName: String,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val db = remember(databaseId) { FirebaseFirestore.getInstance(databaseId) }
    val repository = remember(db) { GameRepository(db) }

    val gameViewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = GameViewModel.provideFactory(
            repository = repository,
            currentUserId = currentUserId,
            defaultDisplayName = displayName
        )
    )

    val aiViewModel: AiBlueprintViewModel = viewModel(
        key = currentUserId,
        factory = AiBlueprintViewModel.provideFactory()
    )

    val profileState by gameViewModel.profileState.collectAsStateWithLifecycle()
    val inventory by gameViewModel.inventory.collectAsStateWithLifecycle()
    val worldState by gameViewModel.worldState.collectAsStateWithLifecycle()
    val marketMultipliers by gameViewModel.marketMultipliers.collectAsStateWithLifecycle()
    val customerOrders by gameViewModel.customerOrders.collectAsStateWithLifecycle()
    val openListings by gameViewModel.openMarketListings.collectAsStateWithLifecycle()
    val myListings by gameViewModel.myMarketListings.collectAsStateWithLifecycle()
    val craftingJob by gameViewModel.craftingJob.collectAsStateWithLifecycle()
    val craftingProgress by gameViewModel.craftingProgress.collectAsStateWithLifecycle()
    val accruedRent by gameViewModel.accruedRent.collectAsStateWithLifecycle()
    val isBusy by gameViewModel.isBusy.collectAsStateWithLifecycle()

    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val aiSize by aiViewModel.selectedSize.collectAsStateWithLifecycle()
    val aiAspect by aiViewModel.selectedAspect.collectAsStateWithLifecycle()
    val aiGallery by aiViewModel.gallery.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(GameTab.WORLD) }
    var marketSubTab by rememberSaveable { mutableIntStateOf(0) }
    var aiPreselectedItem by remember { mutableStateOf<CatalogItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(gameViewModel) {
        gameViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (selectedTab != GameTab.WORLD) {
        BackHandler {
            selectedTab = GameTab.WORLD
        }
    }

    val activeProfile = (profileState as? UiState.Success)?.data

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            GameTopHud(
                profile = activeProfile,
                onSaveGame = gameViewModel::saveGameNow,
                onToggleLanguage = onToggleLanguage,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        },
        bottomBar = {
            GameBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = profileState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            signOut(credentialManager = credentialManager, scope = scope)
                        }) {
                            Text(LocalGameCopy.current.signOut)
                        }
                    }
                }

                is UiState.Success -> {
                    when (selectedTab) {
                        GameTab.WORLD -> {
                            OpenWorldScreen(
                                worldState = worldState,
                                profile = state.data,
                                inventory = inventory,
                                onJoystickMove = gameViewModel::updateJoystick,
                                onWalkToPoint = gameViewModel::walkToPoint,
                                onJumpToZone = gameViewModel::jumpToZone,
                                onEnterZone = { zoneType ->
                                    when (zoneType) {
                                        ZoneType.WORKSHOP -> selectedTab = GameTab.WORKSHOP
                                        ZoneType.SUPPLY_DEPOT -> {
                                            marketSubTab = 0
                                            selectedTab = GameTab.MARKET
                                        }
                                        ZoneType.TECH_BAZAAR -> {
                                            marketSubTab = 1
                                            selectedTab = GameTab.MARKET
                                        }
                                        ZoneType.AI_LAB -> selectedTab = GameTab.AI_STUDIO
                                        ZoneType.SCRAPYARD -> Unit
                                    }
                                },
                                onSellToNpc = gameViewModel::sellToNpc,
                                onScavenge = gameViewModel::scavengeNode,
                                onClaimSecretMission = gameViewModel::claimSecretMission
                            )
                        }

                        GameTab.WORKSHOP -> {
                            WorkshopScreen(
                                profile = state.data,
                                inventory = inventory,
                                craftingJob = craftingJob,
                                craftingProgress = craftingProgress,
                                isBusy = isBusy,
                                onCraft = gameViewModel::startCrafting,
                                onQuickSell = gameViewModel::quickSellFromInventory,
                                onUpgradeWorkshop = gameViewModel::upgradeWorkshop,
                                onOpenAiRender = { item ->
                                    aiPreselectedItem = item
                                    selectedTab = GameTab.AI_STUDIO
                                }
                            )
                        }

                        GameTab.MARKET -> {
                            MarketScreen(
                                currentUserId = currentUserId,
                                profile = state.data,
                                inventory = inventory,
                                marketMultipliers = marketMultipliers,
                                customerOrders = customerOrders,
                                openListings = openListings,
                                myListings = myListings,
                                isBusy = isBusy,
                                initialSubTab = marketSubTab,
                                onBuyRaw = gameViewModel::buyRawMaterial,
                                onFulfillOrder = gameViewModel::fulfillCustomerOrder,
                                onRefreshOrders = { gameViewModel.refreshCustomerOrders() },
                                onListOnExchange = gameViewModel::listOnGlobalMarket,
                                onBuyExchangeListing = gameViewModel::buyGlobalListing,
                                onClaimPayout = gameViewModel::claimListingPayout,
                                onCancelListing = gameViewModel::cancelListing
                            )
                        }

                        GameTab.LIFE -> {
                            LifeAndMissionsScreen(
                                profile = state.data,
                                inventory = inventory,
                                accruedRent = accruedRent,
                                isBusy = isBusy,
                                canClaimMission = gameViewModel::canClaimSecretMission,
                                onSaveAvatar = gameViewModel::saveAvatarAppearance,
                                onBuyVehicle = gameViewModel::buyVehicle,
                                onSetActiveVehicle = gameViewModel::setActiveVehicle,
                                onBuyProperty = gameViewModel::buyProperty,
                                onSetHomeProperty = gameViewModel::setHomeProperty,
                                onCollectRent = gameViewModel::collectPropertyRent,
                                onNavigateToPoint = { x, y ->
                                    gameViewModel.walkToCoordinates(x, y)
                                    selectedTab = GameTab.WORLD
                                },
                                onClaimMission = gameViewModel::claimSecretMission
                            )
                        }

                        GameTab.AI_STUDIO -> {
                            AiDesignStudioScreen(
                                uiState = aiUiState,
                                selectedSize = aiSize,
                                selectedAspect = aiAspect,
                                gallery = aiGallery,
                                preselectedItem = aiPreselectedItem,
                                onSelectSize = aiViewModel::setImageSize,
                                onSelectAspect = aiViewModel::setAspectRatio,
                                onGenerate = aiViewModel::generateBlueprint
                            )
                        }
                    }
                }
            }
        }
    }
}
