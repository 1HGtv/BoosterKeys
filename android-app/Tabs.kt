package com.onehgtv.boosterkeys

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ROTATING PROMO BANNER (Whatnot -> Twitch -> Discord)
@Composable
fun RotatingPromoBanner() {
    val uriHandler = LocalUriHandler.current
    var promoIndex by remember { mutableIntStateOf(0) }

    val promos = listOf(
        Triple(R.drawable.wnlogo, "Live Breaks & Auctions on Whatnot", AndroidLinks.WHATNOT_SHOW_URL),
        Triple(R.drawable.twitchglitch, "Catch 1HGtv Live on Twitch", AndroidLinks.TWITCH_CHANNEL_URL),
        Triple(R.drawable.discordlogo, "Join the 1HG Universe on Discord", AndroidLinks.DISCORD_INVITE_URL)
    )

    LaunchedEffect(Unit) {
        while (true) {
            delay(6500L)
            promoIndex = (promoIndex + 1) % promos.size
        }
    }

    val (logoRes, headline, targetUrl) = promos[promoIndex]
    Card(
    colors = CardDefaults.cardColors(containerColor = NebulaElevated),
    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (!targetUrl.contains("REPLACE_WITH")) uriHandler.openUri(targetUrl)
            }
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("FEATURED • 1HG UNIVERSE", fontSize = 10.sp, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Text(headline, fontSize = 14.sp, color = StarlightWhite, fontWeight = FontWeight.SemiBold)
            }
            Text("TAP →", fontSize = 11.sp, color = ElectricCyan, fontWeight = FontWeight.Bold)
        }
    }
}

// TAB 1: PACKS
@Composable
fun PacksTab(
    packs: List<AndroidWordPack>,
    enabledIDs: Set<String>,
    onTogglePack: (AndroidWordPack, Boolean) -> Unit
) {
    val grouped = packs.groupBy { it.category }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }
        item { RotatingPromoBanner() }

        grouped.forEach { (category, categoryPacks) ->
            item {
                Text(
                    text = category.uppercase(),
                    color = ElectricCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }
            items(categoryPacks) { pack ->
                val isEnabled = enabledIDs.contains(pack.id)
                Card(
                    colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(pack.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = StarlightWhite)
                                if (pack.isCustomSlot) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "CUSTOM",
                                        fontSize = 10.sp,
                                        color = SpaceBlack,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .background(ElectricCyan, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(pack.description, fontSize = 13.sp, color = MutedGrey)
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { onTogglePack(pack, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SpaceBlack,
                                checkedTrackColor = ElectricCyan
                            )
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
// TAB 2: WORDDECK (Pinned Custom Injector + Expandable Pack Word Toggles + Floating Tester)
@Composable
fun WordDeckTab(
    packs: List<AndroidWordPack>,
    enabledIDs: Set<String>,
    loadedPackWords: Map<String, List<String>>,
    mutedWords: Set<String>,
    onAddWord: (String, String) -> Unit,
    onToggleWord: (String, Boolean) -> Unit
) {
    val activePacks = packs.filter { enabledIDs.contains(it.id) }
    var targetPackID by remember(activePacks) {
        mutableStateOf(activePacks.firstOrNull()?.id ?: "custom_games")
    }
    var newWordInput by remember { mutableStateOf("") }
    var searchFilter by remember { mutableStateOf("") }
    var expandedPackID by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("WordDeck Loadout", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = StarlightWhite)
            Text("${activePacks.size} active packs • Tap any pack below to toggle words", fontSize = 12.sp, color = ElectricCyan)
            Spacer(modifier = Modifier.height(10.dp))

            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (activePacks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activePacks.forEach { pack ->
                                FilterChip(
                                    selected = targetPackID == pack.id,
                                    onClick = { targetPackID = pack.id },
                                    label = { Text(pack.name, fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newWordInput,
                            onValueChange = { newWordInput = it },
                            placeholder = { Text("Add missing word...", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onAddWord(targetPackID, newWordInput)
                                newWordInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = SpaceBlack)
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(activePacks) { pack ->
                    val words = loadedPackWords[pack.id] ?: emptyList()
                    val isExpanded = expandedPackID == pack.id
                    Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface), shape = RoundedCornerShape(12.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    expandedPackID = if (isExpanded) null else pack.id
                                    searchFilter = ""
                                },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(pack.name, fontWeight = FontWeight.Bold, color = StarlightWhite)
                                    Text("${words.count { !mutedWords.contains(it) }} / ${words.size} words active", fontSize = 12.sp, color = MutedGrey)
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = ElectricCyan
                                )
                            }

                            if (isExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = searchFilter,
                                    onValueChange = { searchFilter = it },
                                    placeholder = { Text("Filter words in ${pack.name}...", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val filtered = words.filter { it.contains(searchFilter, ignoreCase = true) }.take(60)
                                filtered.forEach { word ->
                                    val wordActive = !mutedWords.contains(word)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(word, color = if (wordActive) StarlightWhite else MutedGrey, fontSize = 14.sp)
                                        Switch(
                                            checked = wordActive,
                                            onCheckedChange = { onToggleWord(word, it) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = SpaceBlack, checkedTrackColor = ElectricCyan)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
        WordDeckFloatingTester()
    }
}
// TAB 3: GEAR
@Composable
fun GearTab(syncStatus: String, onForceSync: () -> Unit, onReplayTour: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showLiveLinks by remember { mutableStateOf(true) }
    var showGearDropdown by remember { mutableStateOf(false) }
    var copiedCode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // Hidden Nebula Easter Egg -> 1HG World
        item {
            Image(
                painter = painterResource(id = R.drawable.nebula_logo),
                contentDescription = "1HG Nebula",
                modifier = Modifier
                    .size(96.dp)
                    .clickable {
                        if (!AndroidLinks.WEBSITE_WORLD_URL.contains("REPLACE_WITH")) {
                            uriHandler.openUri(AndroidLinks.WEBSITE_WORLD_URL)
                        }
                    }
            )
        }

        // Over-The-Air Pack Sync + Replay Quick Tour
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OTA Pack Sync", fontWeight = FontWeight.Bold, color = StarlightWhite)
                            Text(syncStatus, fontSize = 12.sp, color = MutedGrey)
                        }
                        Button(
                            onClick = onForceSync,
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple, contentColor = StarlightWhite)
                        ) {
                            Text("Sync")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onReplayTour, modifier = Modifier.weight(1f)) {
                            Text("Replay Tour", color = ElectricCyan, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Stop fighting autocorrect on Pokémon, TCG, and gaming terms—grab the BoosterKeys Beta by 1HGtv: ${AndroidLinks.WEBSITE_WORLD_URL}")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share BoosterKeys"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share App", color = StarlightWhite, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Suggest a Word Pack (Discord Forum)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
                    Text("Suggest a Word Pack", fontWeight = FontWeight.Bold, color = StarlightWhite)
                    Text("Vote on upcoming packs in the 1HG Universe forum.", fontSize = 12.sp, color = MutedGrey)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (!AndroidLinks.DISCORD_FORUM_URL.contains("REPLACE_WITH")) {
                                uriHandler.openUri(AndroidLinks.DISCORD_FORUM_URL)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = SpaceBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(painter = painterResource(id = R.drawable.discordlogo), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Discord Pack Forum", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Collapsible Section 1: 1HG Universe & Live Shows
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showLiveLinks = !showLiveLinks },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("1HG Universe & Live Shows", fontWeight = FontWeight.Bold, color = StarlightWhite)
                        Icon(
                            imageVector = if (showLiveLinks) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    }
                    if (showLiveLinks) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinkRowButton(R.drawable.discordlogo, "Join Discord Server", AndroidLinks.DISCORD_INVITE_URL, uriHandler)
                        LinkRowButton(R.drawable.twitchglitch, "Watch Live on Twitch", AndroidLinks.TWITCH_CHANNEL_URL, uriHandler)
                        LinkRowButton(R.drawable.twitchglitch, "Subscribe on Twitch", AndroidLinks.TWITCH_SUB_URL, uriHandler)
                        LinkRowButton(R.drawable.twitchglitch, "Support / Donate on Twitch", AndroidLinks.TWITCH_DONATE_URL, uriHandler)
                        LinkRowButton(R.drawable.wnlogo, "Shop Live on Whatnot", AndroidLinks.WHATNOT_SHOW_URL, uriHandler)
                        LinkRowButton(R.drawable.wnlogo, "Whatnot Sign-Up Credit", AndroidLinks.WHATNOT_SIGNUP_URL, uriHandler)
                    }
                }
            }
        }

        // Collapsible Section 2: Creator Codes & 1HG TCG Vault
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showGearDropdown = !showGearDropdown },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Creator Codes & Vault", fontWeight = FontWeight.Bold, color = StarlightWhite)
                        Icon(
                            imageVector = if (showGearDropdown) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    }
                    if (showGearDropdown) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(AndroidLinks.CREATOR_CODE))
                                copiedCode = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NebulaElevated, contentColor = ElectricCyan),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(painter = painterResource(id = R.drawable.fortnitelogo), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (copiedCode) "Copied Code: 1HG!" else "Copy Fortnite Creator Code: 1HG")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinkRowButton(R.drawable.fortnitelogo, "Get Fortnite (Creator Link)", AndroidLinks.FORTNITE_DOWNLOAD_URL, uriHandler)
                        LinkRowButton(R.drawable.wnlogo, "1HG TCG Vault", AndroidLinks.GEAR_AFFILIATE_URL, uriHandler)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}


@Composable
fun LinkRowButton(iconRes: Int, label: String, url: String, uriHandler: androidx.compose.ui.platform.UriHandler) {
    OutlinedButton(
        onClick = { if (!url.contains("REPLACE_WITH")) uriHandler.openUri(url) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
    ) {
        Image(painter = painterResource(id = iconRes), contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, color = StarlightWhite, fontSize = 13.sp)
    }
}
