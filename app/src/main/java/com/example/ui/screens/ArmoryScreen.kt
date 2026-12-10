package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.OperatorRole
import com.example.data.PlayerProfile
import com.example.ui.theme.BunkerElevated
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SafeZoneCyan
import com.example.ui.theme.SaffronFlame

private enum class ArmoryFilter(val label: String) {
    ALL("All 50"),
    UNLOCKED("Unlocked"),
    VANGUARD("Vanguard"),
    RECON("Recon"),
    SNIPER("Sniper"),
    MEDIC("Medic"),
    STRIKER("Striker"),
    JUGGERNAUT("Juggernaut")
}

@Composable
fun ArmoryScreen(
    profile: PlayerProfile,
    busyAction: Boolean,
    onSelectCharacter: (Int) -> Unit,
    onUnlockCharacter: (Int) -> Unit,
    contentPadding: PaddingValues
) {
    var activeFilter by remember { mutableStateOf(ArmoryFilter.ALL) }
    val unlockedSet = remember(profile.unlockedCharacters) { profile.unlockedSet }

    val filteredCharacters = remember(activeFilter, unlockedSet) {
        when (activeFilter) {
            ArmoryFilter.ALL -> CharacterCatalog.allCharacters
            ArmoryFilter.UNLOCKED -> CharacterCatalog.allCharacters.filter { it.id in unlockedSet }
            ArmoryFilter.VANGUARD -> CharacterCatalog.allCharacters.filter { it.role == OperatorRole.VANGUARD }
            ArmoryFilter.RECON -> CharacterCatalog.allCharacters.filter { it.role == OperatorRole.RECON }
            ArmoryFilter.SNIPER -> CharacterCatalog.allCharacters.filter { it.role == OperatorRole.SNIPER }
            ArmoryFilter.MEDIC -> CharacterCatalog.allCharacters.filter { it.role == OperatorRole.MEDIC }
            ArmoryFilter.STRIKER -> CharacterCatalog.allCharacters.filter { it.role == OperatorRole.STRIKER }
            ArmoryFilter.JUGGERNAUT -> CharacterCatalog.allCharacters.filter { it.role == OperatorRole.JUGGERNAUT }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 166.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Armory Hero Header Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BunkerSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_character_banner_1796887620902),
                        contentDescription = "50 Indian Battle Royale Operators Armory",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianVoid.copy(alpha = 0.92f),
                                        ObsidianVoid.copy(alpha = 0.55f),
                                        ObsidianVoid.copy(alpha = 0.2f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "50 INDIAN HEROES",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Unlocked ${unlockedSet.size} of ${CharacterCatalog.TOTAL_CHARACTERS} tactical operators",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ObsidianVoid.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = ImperialGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${profile.coinsInt} FREE COINS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ImperialGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Role Filter Chips
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ArmoryFilter.entries) { filter ->
                    val selected = filter == activeFilter
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = filter },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SaffronFlame,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = BunkerSurface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("armory_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // 50-Character Cards
        items(filteredCharacters, key = { it.id }) { character ->
            val isUnlocked = character.id in unlockedSet
            val isEquipped = character.id == profile.selectedCharacterInt
            val canAfford = profile.coinsInt >= character.price

            CharacterCard(
                character = character,
                isUnlocked = isUnlocked,
                isEquipped = isEquipped,
                canAfford = canAfford,
                busyAction = busyAction,
                onEquip = { onSelectCharacter(character.id) },
                onUnlock = { onUnlockCharacter(character.id) }
            )
        }
    }
}

@Composable
private fun CharacterCard(
    character: BattleCharacter,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    busyAction: Boolean,
    onEquip: () -> Unit,
    onUnlock: () -> Unit
) {
    val tierColor = Color(character.tier.accentHex)
    val borderColor = when {
        isEquipped -> EmeraldSignal
        isUnlocked -> character.accentColor.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BunkerSurface),
        border = BorderStroke(if (isEquipped) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("character_card_${character.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tierColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "#${character.id + 1} ${character.tier.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tierColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (isEquipped) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.equipped),
                        tint = EmeraldSignal,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (!isUnlocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Operator Crest & Identity
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(character.accentColor.copy(alpha = if (isUnlocked) 0.22f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = character.initials,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isUnlocked) character.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = character.role.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = SafeZoneCyan
                    )
                }
            }

            Text(
                text = character.origin,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Compact Combat Telemetry
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BunkerElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "HP ${character.maxHealth}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSignal
                    )
                    Text(
                        text = "DMG ${character.damage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SaffronFlame
                    )
                    Text(
                        text = "SPD ${String.format("%.1f", character.speed)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SafeZoneCyan
                    )
                }
            }

            // Equip / Unlock Action Button
            when {
                isEquipped -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldSignal.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.equipped).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSignal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                isUnlocked -> {
                    OutlinedButton(
                        onClick = onEquip,
                        enabled = !busyAction,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SaffronFlame),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("character_action_${character.id}")
                    ) {
                        Text(
                            text = stringResource(R.string.equip).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = SaffronFlame
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = onUnlock,
                        enabled = !busyAction,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) ImperialGold else BunkerElevated,
                            contentColor = if (canAfford) ObsidianVoid else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("character_action_${character.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${character.price}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
