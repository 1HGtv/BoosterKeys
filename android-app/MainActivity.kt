package com.onehgtv.boosterkeys

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BoosterKeysTheme {
                BoosterKeysApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoosterKeysApp() {
    val context = LocalContext.current
    val injector = remember { PackInjector(context) }
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var allPacks by remember { mutableStateOf<List<AndroidWordPack>>(emptyList()) }
    var enabledPackIDs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var customWords by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var syncStatus by remember { mutableStateOf("Syncing with 1HG Universe...") }

    LaunchedEffect(Unit) {
        val fetched = injector.fetchRemoteManifest()
        if (fetched.isNotEmpty()) {
            allPacks = fetched
            enabledPackIDs = fetched.filter { it.isCustomSlot }.map { it.id }.toSet()
            syncStatus = "Synced (${fetched.size} packs loaded)"
        } else {
            syncStatus = "Offline / Check GitHub URL token"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("BoosterKeys", fontWeight = FontWeight.Bold, color = StarlightWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("by 1HG", fontSize = 12.sp, color = ElectricCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SpaceBlack)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = NebulaSurface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Packs") },
                    label = { Text("Packs") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = "WordDeck") },
                    label = { Text("WordDeck") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Gear") },
                    label = { Text("Gear") }
                )
            }
        },
        containerColor = SpaceBlack
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            when (selectedTab) {
                0 -> PacksTab(allPacks, enabledPackIDs) { pack, isChecked ->
                    coroutineScope.launch(Dispatchers.IO) {
                        val words = if (pack.isCustomSlot) customWords[pack.id] ?: emptyList() else fetchWordsFromGitHub(pack.file)
                        if (isChecked) {
                            injector.injectWordsIntoSystem(words)
                            withContext(Dispatchers.Main) { enabledPackIDs = enabledPackIDs + pack.id }
                        } else {
                            injector.removeWordsFromSystem(words)
                            withContext(Dispatchers.Main) { enabledPackIDs = enabledPackIDs - pack.id }
                        }
                    }
                }
                1 -> WordDeckTab(
                    packs = allPacks,
                    enabledIDs = enabledPackIDs,
                    customWords = customWords,
                    onAddCustomWord = { packID, newWord ->
                        val cleaned = newWord.trim()
                        if (cleaned.isNotEmpty()) {
                            customWords = customWords + (packID to (customWords[packID] ?: emptyList()) + cleaned)
                            if (enabledPackIDs.contains(packID)) {
                                coroutineScope.launch(Dispatchers.IO) { injector.injectWordsIntoSystem(listOf(cleaned)) }
                            }
                        }
                    },
                    onRemoveCustomWord = { packID, wordToRemove ->
                        customWords = customWords + (packID to (customWords[packID] ?: emptyList()).filter { it != wordToRemove })
                        coroutineScope.launch(Dispatchers.IO) { injector.removeWordsFromSystem(listOf(wordToRemove)) }
                    }
                )
                2 -> GearTab(syncStatus) {
                    coroutineScope.launch {
                        syncStatus = "Checking for new drops..."
                        val fetched = injector.fetchRemoteManifest()
                        if (fetched.isNotEmpty()) {
                            allPacks = fetched
                            syncStatus = "Synced (${fetched.size} packs)"
                        } else {
                            syncStatus = "Sync failed - check OTA URL"
                        }
                    }
                }
            }
        }
    }
}

suspend fun fetchWordsFromGitHub(fileName: String): List<String> = withContext(Dispatchers.IO) {
    if (AndroidAppConfig.OTA_BASE_URL.contains("REPLACE_WITH")) return@withContext emptyList()
    return@withContext try {
        val raw = URL("${AndroidAppConfig.OTA_BASE_URL}$fileName").readText()
        val array = JSONObject(raw).getJSONArray("words")
        List(array.length()) { i -> array.getString(i) }
    } catch (e: Exception) {
        emptyList()
    }
}
