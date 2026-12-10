package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BattleCharacter
import com.example.data.MatchSummary
import com.example.game.BattleEngine
import com.example.ui.theme.BunkerElevated
import com.example.ui.theme.BunkerSurface
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SafeZoneCyan
import com.example.ui.theme.SaffronFlame
import kotlin.math.hypot

@Composable
fun BattleArenaScreen(
    character: BattleCharacter,
    callsign: String,
    walletCoins: Int,
    onMatchFinishedSave: (MatchSummary) -> Unit,
    onReturnToLobby: () -> Unit
) {
    var sessionSeed by remember { mutableLongStateOf(1L) }
    val engine = remember(character.id, sessionSeed) {
        BattleEngine(playerCharacter = character, playerCallsign = callsign)
    }

    var hud by remember(engine) { mutableStateOf(engine.buildHudSnapshot()) }
    var frameTick by remember(engine) { mutableLongStateOf(0L) }
    var resultReported by remember(engine) { mutableStateOf(false) }
    var showRetreatDialog by remember { mutableStateOf(false) }

    // Continuous touch input state
    var moveX by remember(engine) { mutableFloatStateOf(0f) }
    var moveY by remember(engine) { mutableFloatStateOf(0f) }
    var aimX by remember(engine) { mutableFloatStateOf(0f) }
    var aimY by remember(engine) { mutableFloatStateOf(0f) }
    var isHoldingFire by remember(engine) { mutableStateOf(false) }
    var isAimFiring by remember(engine) { mutableStateOf(false) }

    BackHandler(enabled = !hud.matchFinished) {
        showRetreatDialog = true
    }

    // 60fps Real-Time Game Loop
    LaunchedEffect(engine) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - lastNanos) / 1_000_000_000f
            lastNanos = now

            if (!showRetreatDialog && !engine.matchFinished) {
                hud = engine.step(
                    dtRaw = dt,
                    moveX = moveX,
                    moveY = moveY,
                    aimX = aimX,
                    aimY = aimY,
                    isFiring = isHoldingFire || isAimFiring
                )
                frameTick++

                if (hud.matchFinished && !resultReported) {
                    resultReported = true
                    hud.summary?.let(onMatchFinishedSave)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // 1. Live 50-Player Battlefield Canvas
        BattleFieldCanvas(
            engine = engine,
            frameTick = frameTick,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Tactical HUD (Mirrors BattleRoyaleIndia.cs OnGUI + Radar Minimap)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
            // Top-Left Battle Royale India HUD Panel
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianVoid.copy(alpha = 0.80f),
                border = BorderStroke(
                    1.dp,
                    if (hud.insideSafeZone) SaffronFlame.copy(alpha = 0.55f) else CrimsonAlert
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .widthIn(min = 196.dp, max = 232.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "BATTLE ROYALE INDIA",
                        style = MaterialTheme.typography.labelMedium,
                        color = SaffronFlame,
                        fontWeight = FontWeight.Bold
                    )

                    // Health Meter
                    val hpFraction = (hud.health.toFloat() / hud.maxHealth.toFloat()).coerceIn(0f, 1f)
                    val hpColor = when {
                        hpFraction > 0.5f -> EmeraldSignal
                        hpFraction > 0.25f -> ImperialGold
                        else -> CrimsonAlert
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "HEALTH",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${hud.health}/${hud.maxHealth}",
                            style = MaterialTheme.typography.labelSmall,
                            color = hpColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { hpFraction },
                        color = hpColor,
                        trackColor = BunkerElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    // Players / Kills / Coins Telemetry Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ALIVE: ${hud.playersAlive}/${hud.maxPlayers}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "KILLS: ${hud.kills}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonAlert
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COINS: ${walletCoins + hud.coinsEarnedInMatch}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ImperialGold
                        )
                        Text(
                            text = "ZONE: ${hud.safeZoneRadius.toInt()}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.insideSafeZone) SafeZoneCyan else CrimsonAlert
                        )
                    }
                }
            }

            // Top-Right Radar Minimap & Retreat Button
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianVoid.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        IconButton(
                            onClick = { showRetreatDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("battle_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Leave Battle",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    TacticalMinimap(
                        engine = engine,
                        frameTick = frameTick,
                        modifier = Modifier.size(104.dp)
                    )
                }

                // Outside Safe Zone Alert Banner
                if (!hud.insideSafeZone && !hud.matchFinished) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CrimsonAlert.copy(alpha = 0.9f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "OUTSIDE SAFE ZONE!",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Kill Feed Ticker
            if (hud.killFeed.isNotEmpty() && !hud.matchFinished) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 128.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    hud.killFeed.take(3).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianVoid.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isPlayerInvolved) ImperialGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Dual-Thumbstick & Combat Controls
            if (!hud.matchFinished) {
                // Left Movement Joystick
                VirtualJoystick(
                    label = "MOVE",
                    accentColor = SafeZoneCyan,
                    onVectorChanged = { vx, vy, _ ->
                        moveX = vx
                        moveY = vy
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 8.dp)
                        .size(134.dp)
                        .testTag("battle_move_joystick")
                )

                // Right Combat Cluster: Collect (+10 Coins), Aim Stick, and FIRE Trigger
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Collect Coins (E) Button
                    Button(
                        onClick = { engine.triggerCollectCoins() },
                        enabled = hud.nearbyCoinAvailable,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hud.nearbyCoinAvailable) ImperialGold else BunkerElevated.copy(alpha = 0.75f),
                            contentColor = if (hud.nearbyCoinAvailable) ObsidianVoid else MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledContainerColor = BunkerElevated.copy(alpha = 0.55f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("battle_collect_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hud.nearbyCoinAvailable) "COLLECT +10" else "LOOT COINS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Hold-to-Fire Tactical Button (auto-aims nearest enemy in range!)
                        Surface(
                            shape = CircleShape,
                            color = if (isHoldingFire) CrimsonAlert else SaffronFlame,
                            border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .size(78.dp)
                                .pointerInput(engine) {
                                    detectTapGestures(
                                        onPress = {
                                            isHoldingFire = true
                                            tryAwaitRelease()
                                            isHoldingFire = false
                                        }
                                    )
                                }
                                .testTag("battle_fire_button")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GpsFixed,
                                    contentDescription = stringResource(R.string.fire_weapon),
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = stringResource(R.string.fire_weapon),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Right Aim + Auto-Fire Stick
                        VirtualJoystick(
                            label = "AIM",
                            accentColor = SaffronFlame,
                            onVectorChanged = { vx, vy, active ->
                                aimX = vx
                                aimY = vy
                                isAimFiring = active && hypot(vx, vy) > 0.35f
                            },
                            modifier = Modifier
                                .size(116.dp)
                                .testTag("battle_aim_joystick")
                        )
                    }
                }
            }
        }

        // 3. Match Finished Overlay (Victory Royale / Eliminated)
        val summary = hud.summary
        if (hud.matchFinished && summary != null) {
            MatchResultOverlay(
                summary = summary,
                onDeployAgain = { sessionSeed++ },
                onReturnToLobby = onReturnToLobby
            )
        }
    }

    if (showRetreatDialog) {
        AlertDialog(
            onDismissRequest = { showRetreatDialog = false },
            containerColor = BunkerSurface,
            title = {
                Text(
                    text = "Leave Active Battle?",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = "Retreating now forfeits current arena progress and returns you to the Lobby.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRetreatDialog = false
                        onReturnToLobby()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                    modifier = Modifier.testTag("confirm_retreat_button")
                ) {
                    Text("Retreat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRetreatDialog = false }) {
                    Text("Keep Fighting")
                }
            }
        )
    }
}

@Composable
private fun VirtualJoystick(
    label: String,
    accentColor: Color,
    onVectorChanged: (Float, Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.36f
                detectDragGestures(
                    onDragStart = {
                        active = true
                    },
                    onDragEnd = {
                        active = false
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f, false)
                    },
                    onDragCancel = {
                        active = false
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f, false)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > maxRadius && dist > 0f) {
                            Offset(next.x / dist * maxRadius, next.y / dist * maxRadius)
                        } else {
                            next
                        }
                        knobOffset = clamped
                        onVectorChanged(
                            (clamped.x / maxRadius).coerceIn(-1f, 1f),
                            (clamped.y / maxRadius).coerceIn(-1f, 1f),
                            true
                        )
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.46f
            val innerR = size.minDimension * 0.19f

            drawCircle(
                color = ObsidianVoid.copy(alpha = 0.62f),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = accentColor.copy(alpha = if (active) 0.9f else 0.45f),
                radius = outerR,
                center = center,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = accentColor.copy(alpha = if (active) 0.95f else 0.7f),
                radius = innerR,
                center = center + knobOffset
            )
        }
        if (!active) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun MatchResultOverlay(
    summary: MatchSummary,
    onDeployAgain: () -> Unit,
    onReturnToLobby: () -> Unit
) {
    val accent = if (summary.victory) ImperialGold else SaffronFlame

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = BunkerSurface),
            border = BorderStroke(1.5.dp, accent),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(48.dp)
                )

                Text(
                    text = if (summary.victory) stringResource(R.string.victory_title) else stringResource(R.string.eliminated_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = accent
                )

                Text(
                    text = "RANK #${summary.placement} / 50 • ${summary.characterName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Match Telemetry Grid
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BunkerElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ResultMetric("KILLS", "${summary.kills}", CrimsonAlert)
                        ResultMetric("DAMAGE", "${summary.damageDealt}", SaffronFlame)
                        ResultMetric("TIME", "${summary.survivalSeconds}s", SafeZoneCyan)
                        ResultMetric("COINS", "+${summary.coinsEarned}", ImperialGold)
                    }
                }

                Button(
                    onClick = onDeployAgain,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaffronFlame,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("match_deploy_again_button")
                ) {
                    Text(
                        text = stringResource(R.string.deploy_again).uppercase(),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onReturnToLobby,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("match_return_lobby_button")
                ) {
                    Text(
                        text = stringResource(R.string.return_to_lobby).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultMetric(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
