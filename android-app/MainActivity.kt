package com.onehgtv.boosterkeys

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
        setContent { BoosterKeysTheme { BoosterKeysApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoosterKeysApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("boosterkeys_prefs", Context.MODE_PRIVATE) }
    val injector = remember { PackInjector(context) }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showTour by remember { mutableStateOf(!prefs.getBoolean("seen_quick_tour", false)) }
    var allPacks by remember { mutableStateOf<List<AndroidWordPack>>(emptyList()) }
    var enabledPackIDs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loadedPackWords by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var mutedWords by remember { mutableStateOf<Set<String>>(emptySet()) }
    var syncStatus by remember { mutableStateOf("Syncing with 1HG Universe...") }

    LaunchedEffect(Unit) {
        val fetched = injector.fetchRemoteManifest()
        if (fetched.isNotEmpty()) {
            allPacks = fetched
            val customIDs = fetched.filter { it.isCustomSlot }.map { it.id }.toSet()
            enabledPackIDs = customIDs
            syncStatus = "Synced (${fetched.size} packs loaded)"
        } else {
            syncStatus = "Offline / Check GitHub URL token"
        }
    }

    if (showTour) {
        QuickTourDialog(onDismiss = {
            prefs.edit().putBoolean("seen_quick_tour", true).apply()
            showTour = false
        })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.nebula_logo),
                            contentDescription = "1HG Nebula",
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("BoosterKeys", fontWeight = FontWeight.Bold, color = StarlightWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SpaceBlack)
            )
        },
        bottomBar = {
            SegmentedBottomBar(selectedTab = selectedTab, onSelectTab = { selectedTab = it })
        },
        containerColor = SpaceBlack
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> PacksTab(allPacks, enabledPackIDs) { pack, isChecked ->
                    scope.launch(Dispatchers.IO) {
                        val words = if (pack.isCustomSlot) {
                            loadedPackWords[pack.id] ?: emptyList()
                        } else {
                            loadedPackWords[pack.id] ?: fetchWordsFromGitHub(pack.file)
                        }
                        val activeWords = words.filter { !mutedWords.contains(it) }
                        if (isChecked) {
                            injector.injectWordsIntoSystem(activeWords)
                            withContext(Dispatchers.Main) {
                                loadedPackWords = loadedPackWords + (pack.id to words)
                                enabledPackIDs = enabledPackIDs + pack.id
                            }
                        } else {
                            injector.removeWordsFromSystem(words)
                            withContext(Dispatchers.Main) { enabledPackIDs = enabledPackIDs - pack.id }
                        }
                    }
                }
                1 -> WordDeckTab(
                    packs = allPacks,
                    enabledIDs = enabledPackIDs,
                    loadedPackWords = loadedPackWords,
                    mutedWords = mutedWords,
                    onAddWord = { packID, newWord ->
                        val clean = newWord.trim()
                        if (clean.isNotEmpty()) {
                            val updated = (loadedPackWords[packID] ?: emptyList()) + clean
                            loadedPackWords = loadedPackWords + (packID to updated)
                            mutedWords = mutedWords - clean
                            if (enabledPackIDs.contains(packID)) {
                                scope.launch(Dispatchers.IO) { injector.injectWordsIntoSystem(listOf(clean)) }
                            }
                        }
                    },
                    onToggleWord = { word, shouldEnable ->
                        scope.launch(Dispatchers.IO) {
                            if (shouldEnable) {
                                injector.injectWordsIntoSystem(listOf(word))
                                withContext(Dispatchers.Main) { mutedWords = mutedWords - word }
                            } else {
                                injector.removeWordsFromSystem(listOf(word))
                                withContext(Dispatchers.Main) { mutedWords = mutedWords + word }
                            }
                        }
                    }
                )
                2 -> GearTab(
                    syncStatus = syncStatus,
                    onForceSync = {
                        scope.launch {
                            syncStatus = "Checking for new drops..."
                            val fetched = injector.fetchRemoteManifest()
                            if (fetched.isNotEmpty()) {
                                allPacks = fetched
                                syncStatus = "Synced (${fetched.size} packs)"
                            } else {
                                syncStatus = "Sync failed - check OTA URL"
                            }
                        }
                    },
                    onReplayTour = { showTour = true }
                )
            }
        }
    }
}

@Composable
fun SegmentedBottomBar(selectedTab: Int, onSelectTab: (Int) -> Unit) {
    val tabs = listOf("Packs", "WordDeck", "Gear")
    Column(modifier = Modifier.fillMaxWidth().background(NebulaElevated)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Brush.horizontalGradient(colors = listOf(CosmicPurple, ElectricCyan, CosmicPurple)))
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) ElectricCyan.copy(alpha = 0.08f) else NebulaElevated)
                        .clickable { onSelectTab(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) ElectricCyan else MutedGrey,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 15.sp
                    )
                }
                if (index < tabs.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(ElectricCyan.copy(alpha = 0.3f))
                    )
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
