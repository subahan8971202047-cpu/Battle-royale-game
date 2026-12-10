package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.BattleEngine
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.SafeZoneCyan
import com.example.ui.theme.SaffronFlame
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private val TerrainSandDark = Color(0xFF1A1713)
private val TerrainGridLine = Color(0xFF2B251E)
private val SandstoneFill = Color(0xFF473726)
private val SandstoneHighlight = Color(0xFF6B533B)
private val StormTint = Color(0x30EF4444)

@Composable
fun BattleFieldCanvas(
    engine: BattleEngine,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick so Compose invalidates every frame
        if (frameTick < 0L) return@Canvas

        val player = engine.player
        val scale = (min(size.width, size.height) / 140f).coerceIn(2.6f, 5.4f)
        val centerX = size.width * 0.5f
        val centerY = size.height * 0.5f

        fun worldToScreen(wx: Float, wy: Float): Offset =
            Offset(
                x = centerX + (wx - player.x) * scale,
                y = centerY + (wy - player.y) * scale
            )

        // 1. Desert Thar Valley Terrain Background
        drawRect(color = TerrainSandDark, size = size)

        // Subtle tactical coordinate grid
        val gridSpacing = 25f
        val minGridX = ((player.x - (centerX / scale)) / gridSpacing).toInt() - 1
        val maxGridX = ((player.x + (centerX / scale)) / gridSpacing).toInt() + 1
        val minGridY = ((player.y - (centerY / scale)) / gridSpacing).toInt() - 1
        val maxGridY = ((player.y + (centerY / scale)) / gridSpacing).toInt() + 1

        for (gx in minGridX..maxGridX) {
            val sx = worldToScreen(gx * gridSpacing, 0f).x
            drawLine(
                color = TerrainGridLine,
                start = Offset(sx, 0f),
                end = Offset(sx, size.height),
                strokeWidth = 1f
            )
        }
        for (gy in minGridY..maxGridY) {
            val sy = worldToScreen(0f, gy * gridSpacing).y
            drawLine(
                color = TerrainGridLine,
                start = Offset(0f, sy),
                end = Offset(size.width, sy),
                strokeWidth = 1f
            )
        }

        // 2. Arena Outer Perimeter Boundary
        val boundTopLeft = worldToScreen(-BattleEngine.WORLD_HALF_SIZE, -BattleEngine.WORLD_HALF_SIZE)
        val boundSize = BattleEngine.WORLD_HALF_SIZE * 2f * scale
        drawRect(
            color = CrimsonAlert.copy(alpha = 0.45f),
            topLeft = boundTopLeft,
            size = Size(boundSize, boundSize),
            style = Stroke(width = 4f)
        )

        // 3. Rajasthani Sandstone Cover Fortresses & Bunkers
        for (obs in engine.obstacles) {
            val topLeft = worldToScreen(obs.x, obs.y)
            val obsW = obs.width * scale
            val obsH = obs.height * scale
            if (topLeft.x + obsW < -40f || topLeft.x > size.width + 40f ||
                topLeft.y + obsH < -40f || topLeft.y > size.height + 40f
            ) continue

            // Shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(topLeft.x + 6f, topLeft.y + 8f),
                size = Size(obsW, obsH),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Sandstone Body
            drawRoundRect(
                color = SandstoneFill,
                topLeft = topLeft,
                size = Size(obsW, obsH),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Rim Border
            drawRoundRect(
                color = SandstoneHighlight,
                topLeft = topLeft,
                size = Size(obsW, obsH),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 2.5f)
            )
        }

        // 4. Medkit Pickups
        for (med in engine.medkitPickups) {
            if (med.collected) continue
            val pos = worldToScreen(med.x, med.y)
            if (pos.x < -30f || pos.x > size.width + 30f || pos.y < -30f || pos.y > size.height + 30f) continue
            drawCircle(
                color = EmeraldSignal.copy(alpha = 0.25f),
                radius = 7f * scale,
                center = pos
            )
            drawRoundRect(
                color = EmeraldSignal,
                topLeft = Offset(pos.x - 3.2f * scale, pos.y - 3.2f * scale),
                size = Size(6.4f * scale, 6.4f * scale),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawLine(
                color = Color.White,
                start = Offset(pos.x - 2f * scale, pos.y),
                end = Offset(pos.x + 2f * scale, pos.y),
                strokeWidth = 3.5f
            )
            drawLine(
                color = Color.White,
                start = Offset(pos.x, pos.y - 2f * scale),
                end = Offset(pos.x, pos.y + 2f * scale),
                strokeWidth = 3.5f
            )
        }

        // 5. Free Coin Pickups (+10 Coins)
        for (coin in engine.coinPickups) {
            if (coin.collected) continue
            val pos = worldToScreen(coin.x, coin.y)
            if (pos.x < -30f || pos.x > size.width + 30f || pos.y < -30f || pos.y > size.height + 30f) continue
            drawCircle(
                color = ImperialGold.copy(alpha = 0.22f),
                radius = 7.5f * scale,
                center = pos
            )
            drawCircle(
                color = ImperialGold,
                radius = 3.6f * scale,
                center = pos
            )
            drawCircle(
                color = Color(0xFFFFF4C2),
                radius = 1.8f * scale,
                center = pos
            )
        }

        // 6. Ballistic Tracer Lines
        for (tracer in engine.tracers) {
            val start = worldToScreen(tracer.startX, tracer.startY)
            val end = worldToScreen(tracer.endX, tracer.endY)
            val alpha = (tracer.life / 0.16f).coerceIn(0f, 1f)
            drawLine(
                color = if (tracer.isPlayerShot) SaffronFlame.copy(alpha = alpha) else Color(0xFFFFD166).copy(alpha = alpha * 0.85f),
                start = start,
                end = end,
                strokeWidth = if (tracer.isPlayerShot) 4.5f else 2.8f
            )
        }

        // 7. Combatants (49 AI + Player)
        for (c in engine.combatants) {
            if (!c.alive) continue
            val pos = worldToScreen(c.x, c.y)
            if (pos.x < -50f || pos.x > size.width + 50f || pos.y < -50f || pos.y > size.height + 50f) continue

            val radius = (if (c.isPlayer) 5.5f else 4.8f) * scale
            val bodyColor = when {
                c.hitFlash > 0f -> Color.White
                c.isPlayer -> SaffronFlame
                else -> CrimsonAlert
            }

            // Direction weapon barrel indicator
            val muzzleEnd = Offset(
                pos.x + cos(c.angle) * (radius * 1.65f),
                pos.y + sin(c.angle) * (radius * 1.65f)
            )
            drawLine(
                color = if (c.isPlayer) Color(0xFFFFD7A8) else Color(0xFFCBD5E1),
                start = pos,
                end = muzzleEnd,
                strokeWidth = if (c.isPlayer) 6f else 4.5f
            )

            // Outer ring for player visibility
            if (c.isPlayer) {
                drawCircle(
                    color = SafeZoneCyan.copy(alpha = 0.28f),
                    radius = radius * 1.55f,
                    center = pos,
                    style = Stroke(width = 2.5f)
                )
            }

            drawCircle(color = bodyColor, radius = radius, center = pos)
            drawCircle(
                color = Color(0xFF0E1116),
                radius = radius,
                center = pos,
                style = Stroke(width = 2.5f)
            )

            // Mini Health Bar above damaged opponents
            if (!c.isPlayer && c.health < c.maxHealth) {
                val barW = radius * 2.4f
                val barH = 5f
                val frac = (c.health.toFloat() / c.maxHealth.toFloat()).coerceIn(0f, 1f)
                drawRect(
                    color = Color.Black.copy(alpha = 0.65f),
                    topLeft = Offset(pos.x - barW / 2f, pos.y - radius - 14f),
                    size = Size(barW, barH)
                )
                drawRect(
                    color = if (frac > 0.4f) EmeraldSignal else CrimsonAlert,
                    topLeft = Offset(pos.x - barW / 2f, pos.y - radius - 14f),
                    size = Size(barW * frac, barH)
                )
            }
        }

        // 8. Impact & Elimination Bursts
        for (burst in engine.impacts) {
            val pos = worldToScreen(burst.x, burst.y)
            val progress = 1f - (burst.life / 0.45f).coerceIn(0f, 1f)
            val alpha = (1f - progress).coerceIn(0f, 1f)
            val ringColor = when {
                burst.isCoin -> ImperialGold
                burst.isElimination -> SaffronFlame
                else -> CrimsonAlert
            }
            drawCircle(
                color = ringColor.copy(alpha = alpha),
                radius = (4f + progress * if (burst.isElimination) 16f else 8f) * scale,
                center = pos,
                style = Stroke(width = if (burst.isElimination) 5f else 3f)
            )
        }

        // 9. Glowing Cyan Shrinking Safe Zone Ring
        val zoneScreenCenter = worldToScreen(engine.safeZoneCenterX, engine.safeZoneCenterY)
        val zoneScreenRadius = engine.safeZoneRadius * scale
        drawCircle(
            color = SafeZoneCyan.copy(alpha = 0.12f),
            radius = zoneScreenRadius,
            center = zoneScreenCenter,
            style = Stroke(width = 16f)
        )
        drawCircle(
            color = SafeZoneCyan,
            radius = zoneScreenRadius,
            center = zoneScreenCenter,
            style = Stroke(
                width = 3.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f), 0f)
            )
        )

        // Screen edge red storm vignette when player is outside safe zone
        val distFromSafe = hypot(player.x - engine.safeZoneCenterX, player.y - engine.safeZoneCenterY)
        if (distFromSafe > engine.safeZoneRadius) {
            drawRect(color = StormTint, size = size)
        }
    }
}

@Composable
fun TacticalMinimap(
    engine: BattleEngine,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (frameTick < 0L) return@Canvas
        val mapRadius = min(size.width, size.height) * 0.5f
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val worldToMap = (mapRadius - 6f) / BattleEngine.WORLD_HALF_SIZE

        fun toRadar(wx: Float, wy: Float): Offset =
            Offset(cx + wx * worldToMap, cy + wy * worldToMap)

        // Radar background
        drawCircle(color = Color(0xCC0A0D12), radius = mapRadius, center = Offset(cx, cy))
        drawCircle(
            color = Color(0xFF394558),
            radius = mapRadius - 1.5f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )

        // Crosshair lines
        drawLine(
            color = Color(0x337A869A),
            start = Offset(cx - mapRadius + 6f, cy),
            end = Offset(cx + mapRadius - 6f, cy),
            strokeWidth = 1f
        )
        drawLine(
            color = Color(0x337A869A),
            start = Offset(cx, cy - mapRadius + 6f),
            end = Offset(cx, cy + mapRadius - 6f),
            strokeWidth = 1f
        )

        // Safe zone ring on radar
        val zoneCenter = toRadar(engine.safeZoneCenterX, engine.safeZoneCenterY)
        drawCircle(
            color = SafeZoneCyan,
            radius = (engine.safeZoneRadius * worldToMap).coerceAtMost(mapRadius - 4f),
            center = zoneCenter,
            style = Stroke(width = 2f)
        )

        // Coin dots
        for (coin in engine.coinPickups) {
            if (coin.collected) continue
            val pt = toRadar(coin.x, coin.y)
            drawCircle(color = ImperialGold.copy(alpha = 0.7f), radius = 2.2f, center = pt)
        }

        // Alive enemies within radar scan range
        for (c in engine.combatants) {
            if (!c.alive || c.isPlayer) continue
            val pt = toRadar(c.x, c.y)
            drawCircle(color = CrimsonAlert.copy(alpha = 0.85f), radius = 2.6f, center = pt)
        }

        // Player directional arrow
        val p = engine.player
        if (p.alive) {
            drawPlayerRadarTriangle(toRadar(p.x, p.y), p.angle)
        }
    }
}

private fun DrawScope.drawPlayerRadarTriangle(center: Offset, angle: Float) {
    val tip = Offset(center.x + cos(angle) * 7f, center.y + sin(angle) * 7f)
    val left = Offset(center.x + cos(angle + 2.4f) * 5.5f, center.y + sin(angle + 2.4f) * 5.5f)
    val right = Offset(center.x + cos(angle - 2.4f) * 5.5f, center.y + sin(angle - 2.4f) * 5.5f)
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(path = path, color = SaffronFlame)
}
