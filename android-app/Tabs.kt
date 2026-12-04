package com.onehgtv.boosterkeys

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
        item { Spacer(modifier = Modifier.height(8.dp)) }

        grouped.forEach { (category, categoryPacks) ->
            item {
                Text(
                    text = category.uppercase(),
                    color = ElectricCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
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

// TAB 2: WORDDECK
@Composable
fun WordDeckTab(
    packs: List<AndroidWordPack>,
    enabledIDs: Set<String>,
    customWords: Map<String, List<String>>,
    onAddCustomWord: (String, String) -> Unit,
    onRemoveCustomWord: (String, String) -> Unit
) {
    val customSlots = packs.filter { it.isCustomSlot }
    var selectedSlotID by remember(customSlots) {
        mutableStateOf(customSlots.firstOrNull()?.id ?: "custom_games")
    }
    var newWordInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Active Loadout", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = StarlightWhite)
            Text("${enabledIDs.size} packs injected into your keyboard", fontSize = 13.sp, color = ElectricCyan)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Add Custom Word", fontWeight = FontWeight.Bold, color = StarlightWhite)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (customSlots.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customSlots.forEach { slot ->
                                FilterChip(
                                    selected = selectedSlotID == slot.id,
                                    onClick = { selectedSlotID = slot.id },
                                    label = { Text(slot.category, fontSize = 12.sp) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedTextField(
                        value = newWordInput,
                        onValueChange = { newWordInput = it },
                        placeholder = { Text("Enter gamertag, card name, or slang...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onAddCustomWord(selectedSlotID, newWordInput)
                            newWordInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = SpaceBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Inject into Custom Loadout", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        customSlots.forEach { slot ->
            val words = customWords[slot.id] ?: emptyList()
            if (words.isNotEmpty()) {
                item {
                    Text(slot.name, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                items(words) { word ->
                    Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(word, color = StarlightWhite)
                            IconButton(onClick = { onRemoveCustomWord(slot.id, word) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MutedGrey)
                            }
                        }
                    }
                }
            }
        }
    }
}

// TAB 3: GEAR
@Composable
fun GearTab(syncStatus: String, onForceSync: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("BoosterKeys Gear", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = StarlightWhite)
            Text("Utility by 1HGtv", fontSize = 13.sp, color = CosmicPurple, fontWeight = FontWeight.SemiBold)
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface)) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("Over-The-Air Pack Sync", fontWeight = FontWeight.Bold, color = StarlightWhite)
                    Text(syncStatus, fontSize = 13.sp, color = MutedGrey, modifier = Modifier.padding(vertical = 4.dp))
                    Button(
                        onClick = onForceSync,
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple, contentColor = StarlightWhite)
                    ) {
                        Text("Check for New Packs")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface)) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("Suggest a Word Pack", fontWeight = FontWeight.Bold, color = StarlightWhite)
                    Text(
                        "Vote on upcoming game packs or drop tricky words in the 1HG Universe Discord forum.",
                        fontSize = 13.sp,
                        color = MutedGrey,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Button(
                        onClick = {
                            if (!AndroidLinks.DISCORD_FORUM_URL.contains("REPLACE_WITH")) {
                                uriHandler.openUri(AndroidLinks.DISCORD_FORUM_URL)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = SpaceBlack)
                    ) {
                        Text("Open Discord Pack Forum", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = NebulaSurface)) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("1HG World & Recommended Gear", fontWeight = FontWeight.Bold, color = StarlightWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (!AndroidLinks.WEBSITE_WORLD_URL.contains("REPLACE_WITH")) {
                                uriHandler.openUri(AndroidLinks.WEBSITE_WORLD_URL)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Visit 1HG World (Website)", color = ElectricCyan)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (!AndroidLinks.GEAR_AFFILIATE_URL.contains("REPLACE_WITH")) {
                                uriHandler.openUri(AndroidLinks.GEAR_AFFILIATE_URL)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Stream & TCG Supplies (Support 1HG)", color = StarlightWhite)
                    }
                }
            }
        }
    }
}

