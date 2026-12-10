package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BattleCharacter
import com.example.data.CharacterCatalog
import com.example.data.PlayerProfile
import com.example.ui.theme.BunkerElevated
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SafeZoneCyan
import com.example.ui.theme.SaffronFlame

@Composable
fun LobbyScreen(
    profile: PlayerProfile,
    busyAction: Boolean,
    onDeployBattle: () -> Unit,
    onOpenArmory: () -> Unit,
    onClaimSupplyCoins: () -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues
) {
    val equippedCharacter = remember(profile.selectedCharacterInt) {
        CharacterCatalog.getById(profile.selectedCharacterInt)
    }
    var showCallsignDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Tactical Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(equippedCharacter.accentColor.copy(alpha = 0.2f))
                            .clickable { showCallsignDialog = true }
                            .testTag("edit_profile_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = equippedCharacter.initials,
                            style = MaterialTheme.typography.titleLarge,
                            color = equippedCharacter.accentColor
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = profile.callsign,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { showCallsignDialog = true },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("edit_callsign_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.edit_callsign),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "LVL ${(profile.totalMatches.toInt() + 1)} • ${profile.unlockedSet.size}/50 HEROES",
                            style = MaterialTheme.typography.labelSmall,
                            color = SafeZoneCyan
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Free Coins Wallet Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BunkerElevated,
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = stringResource(R.string.free_coins_label),
                                tint = ImperialGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${profile.coinsInt}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ImperialGold
                            )
                        }
                    }

                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.sign_out),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Hero Deployment Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = BunkerSurface),
                border = BorderStroke(1.dp, SaffronFlame.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_battle_india_1796887616626),
                        contentDescription = "Thar Fort Battle Royale Arena",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to ObsidianVoid.copy(alpha = 0.15f),
                                        0.55f to ObsidianVoid.copy(alpha = 0.65f),
                                        1.0f to ObsidianVoid.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )

                    // Live Match Spec Badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianVoid.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SafeZoneCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldSignal)
                            )
                            Text(
                                text = "50 PLAYERS • SAFE ZONE 200M",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    // Bottom Overlay + Primary Deploy CTA
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "THAR FORT ARENA",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Last survivor wins • +50 Coins per elimination • +10 Coin crates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = onDeployBattle,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronFlame,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("deploy_battle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.deploy_battle),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Equipped Operator Showcase Card
            EquippedOperatorCard(
                character = equippedCharacter,
                onSwitchOperator = onOpenArmory
            )

            // Quick Free Coin Supply Crate Row (Echoes Unity CollectCoins() +10)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BunkerSurface),
                border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ImperialGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = ImperialGold,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Free Coin Supply Drop",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Collect +10 Free Coins to unlock 50 heroes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onClaimSupplyCoins,
                        enabled = !busyAction,
                        border = BorderStroke(1.dp, ImperialGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("lobby_collect_coins_button")
                    ) {
                        Text(
                            text = "+10 COINS",
                            style = MaterialTheme.typography.labelMedium,
                            color = ImperialGold
                        )
                    }
                }
            }

            // Combat Record Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LobbyStatTile(
                    icon = Icons.Filled.EmojiEvents,
                    label = "WINS",
                    value = "${profile.wins}",
                    tint = ImperialGold,
                    modifier = Modifier.weight(1f)
                )
                LobbyStatTile(
                    icon = Icons.Filled.GpsFixed,
                    label = "KILLS",
                    value = "${profile.totalKills}",
                    tint = CrimsonAlert,
                    modifier = Modifier.weight(1f)
                )
                LobbyStatTile(
                    icon = Icons.Filled.Groups,
                    label = "BEST RANK",
                    value = "#${profile.bestPlacement}",
                    tint = SafeZoneCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showCallsignDialog) {
        EditCallsignDialog(
            currentCallsign = profile.callsign,
            onDismiss = { showCallsignDialog = false },
            onSave = { newName ->
                onUpdateCallsign(newName)
                showCallsignDialog = false
            }
        )
    }
}

@Composable
private fun EquippedOperatorCard(
    character: BattleCharacter,
    onSwitchOperator: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(1.dp, character.accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(character.accentColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = character.initials,
                            style = MaterialTheme.typography.headlineSmall,
                            color = character.accentColor
                        )
                    }
                    Column {
                        Text(
                            text = "${stringResource(R.string.equipped_operator).uppercase()} • #${character.id + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = character.accentColor
                        )
                        Text(
                            text = character.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${character.role.label} • ${character.origin}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = onSwitchOperator,
                    modifier = Modifier.testTag("switch_operator_button")
                ) {
                    Text(
                        text = "CHANGE",
                        style = MaterialTheme.typography.labelMedium,
                        color = SaffronFlame
                    )
                }
            }

            // Operator Combat Specs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OperatorSpecChip(
                    icon = Icons.Filled.Favorite,
                    label = "HP",
                    value = "${character.maxHealth}",
                    tint = EmeraldSignal,
                    modifier = Modifier.weight(1f)
                )
                OperatorSpecChip(
                    icon = Icons.Filled.Bolt,
                    label = "DMG",
                    value = "${character.damage}",
                    tint = SaffronFlame,
                    modifier = Modifier.weight(1f)
                )
                OperatorSpecChip(
                    icon = Icons.Filled.Speed,
                    label = "SPD",
                    value = String.format("%.1f", character.speed),
                    tint = SafeZoneCyan,
                    modifier = Modifier.weight(1f)
                )
                OperatorSpecChip(
                    icon = Icons.Filled.Shield,
                    label = "RNG",
                    value = "${character.shootingRange.toInt()}m",
                    tint = ImperialGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OperatorSpecChip(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = BunkerElevated
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LobbyStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditCallsignDialog(
    currentCallsign: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(currentCallsign) { mutableStateOf(currentCallsign) }
    val trimmed = text.trim()
    val valid = trimmed.length in 1..30

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BunkerSurface,
        title = {
            Text(
                text = stringResource(R.string.edit_callsign),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose your battle callsign (1–30 characters).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 30) text = it },
                    singleLine = true,
                    label = { Text("Callsign") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("callsign_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(trimmed) },
                enabled = valid,
                modifier = Modifier.testTag("save_callsign_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
