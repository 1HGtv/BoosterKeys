package com.onehgtv.boosterkeys

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt

// 1. WORDDECK-ONLY DRAGGABLE KEYBOARD TESTER (Remembers X/Y Position)
@Composable
fun WordDeckFloatingTester() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("boosterkeys_prefs", Context.MODE_PRIVATE) }

    var offsetX by remember { mutableFloatStateOf(prefs.getFloat("fab_x", 650f)) }
    var offsetY by remember { mutableFloatStateOf(prefs.getFloat("fab_y", 1100f)) }
    var showScratchpad by remember { mutableStateOf(false) }
    var testText by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            onClick = { showScratchpad = true },
            shape = CircleShape,
            color = NebulaElevated,
            border = BorderStroke(2.dp, ElectricCyan),
            shadowElevation = 8.dp,
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .size(54.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            prefs.edit().putFloat("fab_x", offsetX).putFloat("fab_y", offsetY).apply()
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                    }
                }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(Icons.Default.Create, contentDescription = "Test Keyboard", tint = ElectricCyan)
            }
        }
    }

    if (showScratchpad) {
        Dialog(onDismissRequest = { showScratchpad = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, ElectricCyan),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Keyboard Scratchpad", fontWeight = FontWeight.Bold, color = StarlightWhite)
                        IconButton(onClick = { showScratchpad = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = MutedGrey)
                        }
                    }
                    Text("Test your active packs right here:", fontSize = 12.sp, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it },
                        placeholder = { Text("Start typing a Pokémon, card, or custom word...") },
                        modifier = Modifier.fillMaxWidth().height(110.dp)
                    )
                }
            }
        }
    }
}

// 2. RESPECTFUL, SKIPPABLE 3-BULLET QUICK TOUR
@Composable
fun QuickTourDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = NebulaSurface),
            border = BorderStroke(1.5.dp, ElectricCyan),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("BoosterKeys Beta • Quick Tour", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ElectricCyan)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Skip Tour", tint = StarlightWhite)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("1. Packs: Flip switches ON for the games & slang you type.", fontSize = 13.sp, color = StarlightWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text("2. WordDeck: Add custom words or mute specific words inside any active pack.", fontSize = 13.sp, color = StarlightWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text("3. Test: Tap the floating cyan button in WordDeck to test typing live.", fontSize = 13.sp, color = StarlightWhite)
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = SpaceBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Got It", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
