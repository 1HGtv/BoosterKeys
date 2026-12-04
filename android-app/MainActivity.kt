package com.onehgtv.boosterkeys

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
    val injector = remember { PackInjector(context) }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("BoosterKeys", fontWeight = FontWeight.Bold, color = StarlightWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Image(
                            painter = painterResource(id = R.drawable.wordmark_1hg),
                            contentDescription = "1HG",
                            modifier = Modifier.height(18.dp)
                        )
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
                2 -> GearTab(syncStatus) {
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
                }
            }
        }
    }
}

@Composable
fun SegmentedBottomBar(selectedTab: Int, onSelectTab: (Int) -> Unit) {
    val tabs = listOf("Packs", "WordDeck", "Gear")
    Column(modifier = Modifier.fillMaxWidth().background(NebulaSurface)) {
        HorizontalDivider(color = NebulaElevated, thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectTab(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) ElectricCyan else MutedGrey,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 15.sp
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.5f)
                                .height(2.dp)
                                .background(ElectricCyan)
                        )
                    }
                }
                if (index < tabs.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(MutedGrey.copy(alpha = 0.35f))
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
