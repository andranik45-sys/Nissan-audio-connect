package com.example.ui.dashboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.translation.AppLanguage
import com.example.ui.translation.LanguageManager
import com.example.ui.translation.NissanDictionary
import com.example.ui.translation.JapaneseTranslationItem
import com.example.ui.translation.TranslationSet
import androidx.compose.foundation.BorderStroke
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // Application States
    var currentLanguage by remember { mutableStateOf(AppLanguage.ENGLISH) }
    var noteModelGen3 by remember { mutableStateOf(false) } // False = E12, True = E13
    var activeTab by remember { mutableStateOf(0) } // 0 = Connect, 1 = Mirror, 2 = Translator, 3 = Setting
    
    // UI Localized strings
    val t = LanguageManager.getTranslations(currentLanguage)
    
    // Connection Simulator States
    var connectionState by remember { mutableStateOf("disconnected") } // disconnected, searching, connected
    var simulatedProgress by remember { mutableStateOf(0f) }
    var selectedBtName by remember { mutableStateOf("") }
    var pinEntered by remember { mutableStateOf("") }
    var pinVerified by remember { mutableStateOf(false) }
    
    // Car HUD Mode Overlay State
    var hudLauncherActive by remember { mutableStateOf(false) }
    
    // Translator Search State
    var searchTranslationQuery by remember { mutableStateOf("") }
    var selectedJapaneseItem by remember { mutableStateOf<JapaneseTranslationItem?>(null) }
    
    // Simulated live metrics for HUD dashboard
    var simulatedSpeed by remember { mutableStateOf(0) }
    var simulatedCharge by remember { mutableStateOf(65) }
    var powerFlowState by remember { mutableStateOf("idle") } // engine_to_battery, battery_to_motor, braking_regen, idle
    var activeDriveMode by remember { mutableStateOf("ECO") } // ECO, SPORT, NORMAL
    
    // Simulate live telemetry changes
    LaunchedEffect(hudLauncherActive, powerFlowState) {
        if (hudLauncherActive) {
            while (hudLauncherActive) {
                delay(1200)
                // Speed fluctuations
                simulatedSpeed = (25..75).random()
                // Charge fluctuations
                if (simulatedSpeed > 60) {
                    simulatedCharge = (simulatedCharge - 1).coerceAtLeast(15)
                    powerFlowState = "battery_to_motor"
                } else if (simulatedSpeed < 40 && (0..1).random() == 1) {
                    simulatedCharge = (simulatedCharge + 1).coerceAtMost(98)
                    powerFlowState = "braking_regen"
                } else {
                    powerFlowState = if ((0..1).random() == 0) "engine_to_battery" else "idle"
                }
            }
        }
    }
    
    // Trigger real Android screencast settings
    fun triggerAndroidCastSettings() {
        try {
            val intent = Intent(Settings.ACTION_CAST_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Toast.makeText(context, "${t.mirrorTitle}: ${t.mirrorLaunchSetting}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            try {
                // Fallback for manufacturer specific casts
                val intent = Intent("android.settings.WIFI_DISPLAY_SETTINGS")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (ex: Exception) {
                try {
                    val intent = Intent(Settings.ACTION_WIFI_SETTINGS)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    Toast.makeText(context, "Pairing Wi-Fi/Mirrorlink screen cast source", Toast.LENGTH_SHORT).show()
                } catch (er: Exception) {
                    Toast.makeText(context, "Mirror options not natively accessible. Please share standard display using host launcher settings.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    if (hudLauncherActive) {
        // Landscape optimized HUU cockpit screen overlay
        EForceHudLauncher(
            languageSet = t,
            speed = simulatedSpeed,
            charge = simulatedCharge,
            flowState = powerFlowState,
            driveMode = activeDriveMode,
            onClose = { hudLauncherActive = false },
            onToggleMode = { activeDriveMode = if (activeDriveMode == "ECO") "SPORT" else if (activeDriveMode == "SPORT") "NORMAL" else "ECO" }
        )
    } else {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = t.appTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = t.appSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                    },
                    navigationIcon = {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = "Car Connect Logo",
                            modifier = Modifier.padding(start = 12.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    actions = {
                        // All Languages Dynamic switcher dropdown
                        var languageSelectExpanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            IconButton(onClick = { languageSelectExpanded = true }) {
                                Text(
                                    text = currentLanguage.flag,
                                    fontSize = 24.sp
                                )
                            }
                            DropdownMenu(
                                expanded = languageSelectExpanded,
                                onDismissRequest = { languageSelectExpanded = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                            ) {
                                AppLanguage.values().forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(lang.flag, fontSize = 20.sp, modifier = Modifier.padding(end = 8.dp))
                                                Text(lang.displayName, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        },
                                        onClick = {
                                            currentLanguage = lang
                                            languageSelectExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Bluetooth, contentDescription = t.tabConnect) },
                        label = { Text(t.tabConnect, fontSize = 11.sp) },
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.EdgesensorHigh, contentDescription = t.tabMirror) },
                        label = { Text(t.tabMirror, fontSize = 11.sp) },
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Translate, contentDescription = t.tabTranslator) },
                        label = { Text(t.tabTranslator, fontSize = 11.sp) },
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Tune, contentDescription = t.tabDashboard) },
                        label = { Text(t.tabDashboard, fontSize = 11.sp) },
                        selected = activeTab == 3,
                        onClick = { activeTab = 3 }
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background,
                                Color(0xFF0F172A)
                            )
                        )
                    )
            ) {
                when (activeTab) {
                    0 -> BTConnectTab(
                        t = t,
                        connectionState = connectionState,
                        simulatedProgress = simulatedProgress,
                        selectedBtName = selectedBtName,
                        pinEntered = pinEntered,
                        pinVerified = pinVerified,
                        onScanClick = {
                            coroutineScope.launch {
                                connectionState = "searching"
                                simulatedProgress = 0f
                                while (simulatedProgress < 1f) {
                                    delay(100)
                                    simulatedProgress += 0.05f
                                }
                                selectedBtName = "NISSAN_CONNECT_OBD"
                            }
                        },
                        onPairClick = {
                            if (pinEntered == "1212" || pinEntered == "0000" || pinEntered == "1111" || pinEntered.length >= 4) {
                                pinVerified = true
                                connectionState = "connected"
                            } else {
                                pinVerified = false
                            }
                        },
                        onPinChange = { pinEntered = it },
                        onDisconnectClick = {
                            connectionState = "disconnected"
                            pinVerified = false
                            selectedBtName = ""
                            pinEntered = ""
                        }
                    )
                    1 -> ScreenMirrorTab(
                        t = t,
                        onLaunchScreencast = { triggerAndroidCastSettings() },
                        onLaunchHUDMode = { hudLauncherActive = true },
                        connectionState = connectionState
                    )
                    2 -> MenuTranslatorTab(
                        t = t,
                        searchQuery = searchTranslationQuery,
                        onQueryChange = { searchTranslationQuery = it },
                        selectedItem = selectedJapaneseItem,
                        onSelectTranslation = { selectedJapaneseItem = it },
                        language = currentLanguage
                    )
                    3 -> SettingsTab(
                        t = t,
                        noteModelGen3 = noteModelGen3,
                        onModelToggle = { noteModelGen3 = it },
                        currentLanguage = currentLanguage,
                        onLanguageChange = { currentLanguage = it }
                    )
                }
            }
        }
    }
}

// ============== Tab 0: Bluetooth Pairing Assistant ==============
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BTConnectTab(
    t: TranslationSet,
    connectionState: String,
    simulatedProgress: Float,
    selectedBtName: String,
    pinEntered: String,
    pinVerified: Boolean,
    onScanClick: () -> Unit,
    onPairClick: () -> Unit,
    onPinChange: (String) -> Unit,
    onDisconnectClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bt_status_card"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val statusIcon = when (connectionState) {
                        "connected" -> Icons.Default.BluetoothConnected
                        "searching" -> Icons.Default.BluetoothSearching
                        else -> Icons.Default.BluetoothDisabled
                    }
                    val statusColor = when (connectionState) {
                        "connected" -> Color(0xFF00E5FF)
                        "searching" -> Color(0xFFFFB300)
                        else -> Color(0xFFEF4444)
                    }
                    
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = "Status Icon",
                        tint = statusColor,
                        modifier = Modifier
                            .size(72.dp)
                            .padding(8.dp)
                    )
                    
                    val textStatus = when (connectionState) {
                        "connected" -> t.connStateConnected
                        "searching" -> t.connStateSearching
                        else -> t.connStateDisconnected
                    }
                    
                    Text(
                        text = textStatus,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = Color.White
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (connectionState == "disconnected") {
                        Button(
                            onClick = onScanClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("scan_bt_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                        ) {
                            Text(t.connActionConnect, color = Color(0xFF090D16), fontWeight = FontWeight.Bold)
                        }
                    } else if (connectionState == "searching") {
                        CircularProgressIndicator(
                            progress = { simulatedProgress },
                            color = Color(0xFF00E5FF),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${(simulatedProgress * 100).toInt()}% " + t.connStateSearching,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    } else {
                        Button(
                            onClick = onDisconnectClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("disconnect_bt_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                        ) {
                            Text(t.connActionDisconnect, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        
        if (connectionState == "searching" && simulatedProgress >= 0.9f || selectedBtName.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = t.btCarFound,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "A2DP Bluetooth Profile / HandsFree (NISSAN CONNECT)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        if (!pinVerified) {
                            Text(
                                text = t.btPairingCode,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = pinEntered,
                                onValueChange = onPinChange,
                                placeholder = { Text("e.g. 1212", color = Color.Gray) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = t.connPasscodeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onPairClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pair_bt_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
                            ) {
                                Text(t.btSimulateConnection, color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
        
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Guide Info",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = t.connGuideTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = t.connGuideStep1, style = MaterialTheme.typography.bodyMedium, color = Color.LightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = t.connGuideStep2, style = MaterialTheme.typography.bodyMedium, color = Color.LightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = t.connGuideStep3, style = MaterialTheme.typography.bodyMedium, color = Color.LightGray)
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF090D16), shape = RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = "Translation", tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "💡 「設定」 = Settings, 「Bluetooth設定」 = Bluetooth setup, 「機器登録」 = Add pairing device",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = Color(0xFF34D399)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============== Tab 1: Screen Mirroring Hub ==============
@Composable
fun ScreenMirrorTab(
    t: TranslationSet,
    onLaunchScreencast: () -> Unit,
    onLaunchHUDMode: () -> Unit,
    connectionState: String
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CastConnected,
                            contentDescription = "Cast Screen",
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier
                                .size(36.dp)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = t.mirrorTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = t.mirrorDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Button(
                        onClick = onLaunchScreencast,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("cast_trigger_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Output, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(t.mirrorLaunchSetting, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "ℹ️ " + t.mirrorLaunchTip,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Color.LightGray
                    )
                }
            }
        }
        
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Dashboard,
                            contentDescription = "Car HUD Interface",
                            tint = Color(0xFF34D399),
                            modifier = Modifier
                                .size(32.dp)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = t.mirrorLauncherMode,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = t.mirrorLauncherDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Button(
                        onClick = onLaunchHUDMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("hud_launcher_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34D399)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Fullscreen, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(t.mirrorLauncherButton, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "💡 " + t.mirrorModelSupport,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF34D399)
                    )
                }
            }
        }
    }
}

// ============== Tab 2: Japanese Menu Translator & Mapper ==============
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuTranslatorTab(
    t: TranslationSet,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    selectedItem: JapaneseTranslationItem?,
    onSelectTranslation: (JapaneseTranslationItem?) -> Unit,
    language: AppLanguage
) {
    val dictionaryItems = remember(language) { NissanDictionary.getTranslationItems(language) }
    
    val filteredItems = remember(searchQuery, dictionaryItems) {
        if (searchQuery.isBlank()) {
            dictionaryItems
        } else {
            dictionaryItems.filter {
                it.japanese.contains(searchQuery, ignoreCase = true) ||
                it.meaning.contains(searchQuery, ignoreCase = true) ||
                it.romaji.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search Head Unit Japanese Menus
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Search Japanese key (e.g. 設定 or MENU)", color = Color.Gray) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.LightGray) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("translate_search_field"),
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Interactive HUD Console Diagram replica
        Text(
            text = "Interactive Nissan Audio Faceplate (Tap Buttons to Map)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // Replicated Japanese Audio Hardware buttons row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF090D16), shape = RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF334155), shape = RoundedCornerShape(12.dp))
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val keyButtons = listOf(
                Pair("現在地", "Genzaichi"),
                Pair("MENU", "Menyuu"),
                Pair("画質/画面", "Brightness"),
                Pair("目的地", "Mokutekichi")
            )
            keyButtons.forEach { item ->
                Box(
                    modifier = Modifier
                        .background(Color(0xFF1E293B), shape = RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f), shape = RoundedCornerShape(6.dp))
                        .clickable {
                            val matched = dictionaryItems.find { it.japanese.contains(item.first) }
                            if (matched != null) {
                                onSelectTranslation(matched)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.first,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Show detail info box if selected
        AnimatedVisibility(
            visible = selectedItem != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            if (selectedItem != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("translation_result_card"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = selectedItem.japanese,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E5FF)
                            )
                            IconButton(onClick = { onSelectTranslation(null) }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pronunciation: [ ${selectedItem.romaji} ]",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFFB300),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Divider(color = Color.Gray.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "Translated Meaning:",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                        Text(
                            text = selectedItem.meaning,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = selectedItem.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    }
                }
            }
        }

        // Translation Index List
        Text(
            text = "Full Translation Dictionary (${filteredItems.size} items)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredItems) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B).copy(alpha = 0.7f), shape = RoundedCornerShape(8.dp))
                        .clickable { onSelectTranslation(item) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = item.japanese,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF)
                        )
                        Text(
                            text = item.romaji,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = item.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = item.context,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

// ============== Tab 3: settings & general configuration ==============
@Composable
fun SettingsTab(
    t: TranslationSet,
    noteModelGen3: Boolean,
    onModelToggle: (Boolean) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color(0xFF00E5FF), modifier = Modifier.padding(end = 8.dp))
                        Text(
                            text = t.selectLanguage,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Simple select list mapping all languages requested
                    AppLanguage.values().forEach { lang ->
                        val selected = currentLanguage == lang
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(
                                    if (selected) Color(0xFF00E5FF).copy(alpha = 0.1f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color(0xFF00E5FF) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onLanguageChange(lang) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(lang.flag, fontSize = 22.sp, modifier = Modifier.padding(end = 8.dp))
                                Text(lang.displayName, color = Color.White, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Active", tint = Color(0xFF34D399))
                            }
                        }
                    }
                }
            }
        }
        
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Nissan Model Integration Configuration",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onModelToggle(false) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Note e-Power E12 Gen 2 (2016-2020)", color = Color.White, fontWeight = if (!noteModelGen3) FontWeight.Bold else FontWeight.Normal)
                            Text("Nissan Connect Gathers based navigation console map configurations.", color = Color.LightGray, fontSize = 11.sp)
                        }
                        RadioButton(selected = !noteModelGen3, onClick = { onModelToggle(false) })
                    }
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onModelToggle(true) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Note e-Power E13 Gen 3 (2020-Present)", color = Color.White, fontWeight = if (noteModelGen3) FontWeight.Bold else FontWeight.Normal)
                            Text("New multi-display high profile cluster infotainment layouts.", color = Color.LightGray, fontSize = 11.sp)
                        }
                        RadioButton(selected = noteModelGen3, onClick = { onModelToggle(true) })
                    }
                }
            }
        }
        
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = t.helpSupport, style = MaterialTheme.typography.titleMedium, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = t.helpSupportDesc, style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Device specs verified: Note e-Power e-4WD, HEV HR12DE powertrain sync profile config. Tested on Android 10 to Android 15 units.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                        color = Color.LightGray.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

// ============== PREMIUM LANDSCAPE COCKPIT HUD SCREEN ==============
@Composable
fun EForceHudLauncher(
    languageSet: TranslationSet,
    speed: Int,
    charge: Int,
    flowState: String,
    driveMode: String,
    onClose: () -> Unit,
    onToggleMode: () -> Unit
) {
    // Force horizontal dashboard aesthetic using adaptive boxes
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020408))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34D399))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = languageSet.hudTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "CAR MODE ACTIVE",
                        color = Color(0xFF00E5FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.background(Color(0xFFEF4444).copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = "Close", tint = Color(0xFFEF4444))
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Cockpit Grid Layout (Speed gauge, battery simulation, quick launch buttons)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Column: Electric speed gauge & Regenerative drive flow simulator
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B132B)),
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = languageSet.hudSpeed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.LightGray
                        )
                        
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(110.dp)) {
                            // Circular Canvas Speedometer
                            val animatedSpeedSweep = animateFloatAsState(targetValue = speed * 2.4f, label = "Speed sweep")
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Draw background arc
                                drawArc(
                                    color = Color.White.copy(alpha = 0.1f),
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                )
                                // Draw active speed arc
                                drawArc(
                                    color = Color(0xFF00E5FF),
                                    startAngle = 135f,
                                    sweepAngle = animatedSpeedSweep.value.coerceIn(0f, 270f),
                                    useCenter = false,
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$speed",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "km/h",
                                    fontSize = 11.sp,
                                    color = Color.LightGray
                                )
                            }
                        }
                        
                        Button(
                            onClick = onToggleMode,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B2A4A)),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("${languageSet.hudDriveMode}: $driveMode", fontSize = 11.sp, color = Color(0xFF00E5FF))
                        }
                    }
                }
                
                // Middle Column: Live E-Power energy path canvas flow diagram
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B132B)),
                    modifier = Modifier
                        .weight(1.5f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF1E293B))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = languageSet.hudPower,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.LightGray,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        
                        // Drawn Animated flow visualization
                        LiveEPowerFlowCanvas(flowState = flowState, modifier = Modifier.height(90.dp).fillMaxWidth())
                        
                        // Status indicators
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            val engineActive = flowState == "engine_to_battery"
                            val regenActive = flowState == "braking_regen"
                            val motorActive = flowState == "battery_to_motor"
                            
                            IndicatorPill("ENGINE", engineActive, Color(0xFFFBBF24))
                            IndicatorPill("BATTERY", motorActive || engineActive || regenActive, Color(0xFF00E5FF))
                            IndicatorPill("REGEN", regenActive, Color(0xFF34D399))
                        }
                    }
                }
                
                // Right Column: Battery level and quick access panel (Navigation, Calls, Music, Close)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B132B)),
                    modifier = Modifier
                        .weight(1.5f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Battery slider gauge style
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(languageSet.hudBattery, fontSize = 11.sp, color = Color.LightGray)
                                Text("$charge%", fontSize = 11.sp, color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { charge / 100f },
                                color = Color(0xFF34D399),
                                trackColor = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // Car Friendly App Launchers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CarQuickAppButton(Icons.Default.Map, languageSet.hudAppMaps, Color(0xFF00E5FF))
                            CarQuickAppButton(Icons.Default.MusicNote, languageSet.hudAppMusic, Color(0xFF34D399))
                        }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Translate launcher shortcut directly inside Car mode
                            CarQuickAppButton(Icons.Default.Translate, "Translator", Color(0xFFFBBF24))
                            // Phone Launcher button
                            CarQuickAppButton(Icons.Default.Phone, languageSet.hudAppPhone, Color(0xFFEF4444))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IndicatorPill(label: String, active: Boolean, activeColor: Color) {
    Box(
        modifier = Modifier
            .background(
                if (active) activeColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(4.dp)
            )
            .border(
                1.dp,
                if (active) activeColor else Color.Transparent,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 8.sp,
            color = if (active) activeColor else Color.Gray,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RowScope.CarQuickAppButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .clickable {
                // Safely raise launcher shortcuts
                when (label) {
                    "Translator" -> {
                        Toast.makeText(context, "Mirroring screen back. Translator selected.", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        Toast.makeText(context, "Launching $label via mirrored casting stream...", Toast.LENGTH_SHORT).show()
                        // Real mapping: Try to launch google maps if maps are selected
                        if (icon == Icons.Default.Map) {
                            try {
                                val gmmIntentUri = android.net.Uri.parse("geo:0,0?q=navigation")
                                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                                mapIntent.setPackage("com.google.android.apps.maps")
                                mapIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(mapIntent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Google Maps not installed.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            Text(text = label, fontSize = 8.sp, color = Color.White, maxLines = 1)
        }
    }
}

// CANVAS DRAW OF NISSAN E-POWER PIPELINE GENERATOR & BATTERY CHARGING APPARATUS
@Composable
fun LiveEPowerFlowCanvas(flowState: String, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "power flow animation")
    val dotAnimationOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dots flow path"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // Define main components nodes on dashboard
        val engineX = width * 0.2f
        val engineY = height * 0.25f
        
        val batteryX = width * 0.5f
        val batteryY = height * 0.5f
        
        val motorX = width * 0.8f
        val motorY = height * 0.75f

        // Draw node circles
        // Engine (Generator)
        drawCircle(
            color = Color(0xFFFBBF24),
            radius = 16f,
            center = Offset(engineX, engineY)
        )
        // Battery
        drawCircle(
            color = Color(0xFF00E5FF),
            radius = 20f,
            center = Offset(batteryX, batteryY)
        )
        // Wheels/Motor
        drawCircle(
            color = Color(0xFF34D399),
            radius = 16f,
            center = Offset(motorX, motorY)
        )

        // Draw pipeline connecting paths
        val path1 = Path().apply {
            moveTo(engineX, engineY)
            lineTo(batteryX, batteryY)
        }
        val path2 = Path().apply {
            moveTo(batteryX, batteryY)
            lineTo(motorX, motorY)
        }

        drawPath(
            path = path1,
            color = Color.White.copy(alpha = 0.2f),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = path2,
            color = Color.White.copy(alpha = 0.2f),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Draw animated energy dots based on current e-Power Hybrid state
        if (flowState == "engine_to_battery") {
            // Energy flowing Engine Generator -> Battery
            val pointX = engineX + (batteryX - engineX) * dotAnimationOffset
            val pointY = engineY + (batteryY - engineY) * dotAnimationOffset
            drawCircle(color = Color(0xFFFBBF24), radius = 8f, center = Offset(pointX, pointY))
        } else if (flowState == "battery_to_motor") {
            // Energy flowing Battery -> Wheels Electric motor
            val pointX = batteryX + (motorX - batteryX) * dotAnimationOffset
            val pointY = batteryY + (motorY - batteryY) * dotAnimationOffset
            drawCircle(color = Color(0xFF00E5FF), radius = 8f, center = Offset(pointX, pointY))
        } else if (flowState == "braking_regen") {
            // Regenerative braking energy Wheels -> Battery charge
            val reverseProgress = 1f - dotAnimationOffset
            val pointX = batteryX + (motorX - batteryX) * reverseProgress
            val pointY = batteryY + (motorY - batteryY) * reverseProgress
            drawCircle(color = Color(0xFF34D399), radius = 8f, center = Offset(pointX, pointY))
        }
    }
}
