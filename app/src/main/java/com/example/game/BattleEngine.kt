package com.example.game

import com.example.data.BattleCharacter
import com.example.data.CharacterCatalog
import com.example.data.MatchSummary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Faithful Android real-time engine translating BattleRoyaleIndia.cs:
 * - maxPlayers = 50 (1 player + 49 AI combatants)
 * - safeZoneRadius = 200f shrinking continuously
 * - playerSpeed = 6f, shootingRange = 100f, damage = 25, maxHealth = 100
 * - CollectCoins() (+10 coins) and elimination/completion AwardCoins (+50 coins)
 */
data class Obstacle(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val label: String
)

data class CoinPickup(
    val id: Int,
    val x: Float,
    val y: Float,
    val value: Int = 10,
    val collected: Boolean = false
)

data class MedkitPickup(
    val id: Int,
    val x: Float,
    val y: Float,
    val healAmount: Int = 35,
    val collected: Boolean = false
)

data class Combatant(
    val id: Int,
    val name: String,
    var x: Float,
    var y: Float,
    var angle: Float,
    var health: Int,
    val maxHealth: Int,
    val speed: Float,
    val damage: Int,
    val range: Float,
    val isPlayer: Boolean,
    var alive: Boolean = true,
    var fireCooldown: Float = 0f,
    var hitFlash: Float = 0f,
    var aiTargetX: Float = 0f,
    var aiTargetY: Float = 0f,
    var aiWanderTimer: Float = 0f
)

data class TracerBeam(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val isPlayerShot: Boolean,
    val hitTarget: Boolean,
    var life: Float = 0.16f
)

data class ImpactBurst(
    val x: Float,
    val y: Float,
    val isElimination: Boolean,
    val isCoin: Boolean = false,
    var life: Float = 0.45f
)

data class KillFeedEntry(
    val id: Long,
    val message: String,
    val isPlayerInvolved: Boolean,
    var remainingTime: Float = 4.5f
)

data class BattleHudSnapshot(
    val health: Int,
    val maxHealth: Int,
    val playersAlive: Int,
    val maxPlayers: Int,
    val kills: Int,
    val coinsEarnedInMatch: Int,
    val safeZoneRadius: Float,
    val maxSafeZoneRadius: Float,
    val insideSafeZone: Boolean,
    val nearbyCoinAvailable: Boolean,
    val elapsedSeconds: Int,
    val damageDealt: Int,
    val killFeed: List<KillFeedEntry>,
    val matchFinished: Boolean,
    val summary: MatchSummary?
)

class BattleEngine(
    private val playerCharacter: BattleCharacter,
    private val playerCallsign: String
) {
    companion object {
        const val MAX_PLAYERS = 50
        const val INITIAL_SAFE_ZONE_RADIUS = 200f
        const val MIN_SAFE_ZONE_RADIUS = 22f
        const val WORLD_HALF_SIZE = 210f
        const val BASE_SHRINK_SPEED = 1.45f
        const val PLAYER_FIRE_INTERVAL = 0.24f
        const val AI_FIRE_INTERVAL = 0.85f
        const val COIN_COLLECT_RADIUS = 24f
        const val MEDKIT_PICKUP_RADIUS = 13f
        const val ELIMINATION_COIN_BONUS = 50
        const val VICTORY_COIN_BONUS = 150
    }

    private val rng = Random(System.currentTimeMillis())

    val obstacles: List<Obstacle> = listOf(
        Obstacle(-110f, -95f, 38f, 22f, "Amber Bastion"),
        Obstacle(75f, -105f, 32f, 32f, "Jaipur Tower"),
        Obstacle(-15f, -15f, 30f, 18f, "Thar Citadel"),
        Obstacle(-125f, 45f, 26f, 40f, "Sandstone Gate"),
        Obstacle(88f, 52f, 42f, 24f, "Deccan Depot"),
        Obstacle(-35f, 108f, 36f, 20f, "Kaveri Outpost"),
        Obstacle(18f, -55f, 20f, 28f, "Watchpost"),
        Obstacle(-68f, -20f, 18f, 30f, "Bazaar Wall"),
        Obstacle(46f, 12f, 24f, 18f, "Bunker Alpha"),
        Obstacle(-62f, 62f, 28f, 16f, "Bunker Bravo")
    )

    val combatants: MutableList<Combatant> = mutableListOf()
    val coinPickups: MutableList<CoinPickup> = mutableListOf()
    val medkitPickups: MutableList<MedkitPickup> = mutableListOf()
    val tracers: MutableList<TracerBeam> = mutableListOf()
    val impacts: MutableList<ImpactBurst> = mutableListOf()
    val killFeed: MutableList<KillFeedEntry> = mutableListOf()

    var safeZoneCenterX: Float = rng.nextFloat() * 44f - 22f
        private set
    var safeZoneCenterY: Float = rng.nextFloat() * 44f - 22f
        private set
    var safeZoneRadius: Float = INITIAL_SAFE_ZONE_RADIUS
        private set

    var kills: Int = 0
        private set
    var damageDealt: Int = 0
        private set
    var coinsEarnedInMatch: Int = 0
        private set
    var elapsedTime: Float = 0f
        private set
    var matchFinished: Boolean = false
        private set
    var matchSummary: MatchSummary? = null
        private set

    private var zoneDamageAccumulator: Float = 0f
    private var nextFeedId: Long = 1L

    val player: Combatant
        get() = combatants.first()

    init {
        spawnArena()
    }

    private fun spawnArena() {
        combatants.clear()
        coinPickups.clear()
        medkitPickups.clear()
        tracers.clear()
        impacts.clear()
        killFeed.clear()

        // Spawn player near a safe tactical perimeter spot
        val playerPos = findSafeSpawnPoint(minRadius = 40f, maxRadius = 115f)
        combatants.add(
            Combatant(
                id = 0,
                name = playerCallsign.ifBlank { playerCharacter.name },
                x = playerPos.first,
                y = playerPos.second,
                angle = atan2(-playerPos.second, -playerPos.first),
                health = playerCharacter.maxHealth,
                maxHealth = playerCharacter.maxHealth,
                speed = playerCharacter.speed * 4.8f, // Smooth arena world units/sec
                damage = playerCharacter.damage,
                range = playerCharacter.shootingRange,
                isPlayer = true
            )
        )

        // Spawn 49 AI combatants (50 total players!)
        val otherChars = CharacterCatalog.allCharacters
            .filter { it.id != playerCharacter.id }
            .shuffled(rng)

        for (i in 1 until MAX_PLAYERS) {
            val charInfo = otherChars[(i - 1) % otherChars.size]
            val pos = findSafeSpawnPoint(minRadius = 24f, maxRadius = 175f)
            combatants.add(
                Combatant(
                    id = i,
                    name = charInfo.name,
                    x = pos.first,
                    y = pos.second,
                    angle = rng.nextFloat() * (2f * PI.toFloat()),
                    health = 100,
                    maxHealth = 100,
                    speed = (5.2f + rng.nextFloat() * 1.1f) * 3.9f,
                    damage = 14 + rng.nextInt(9),
                    range = 80f + rng.nextFloat() * 20f,
                    isPlayer = false,
                    fireCooldown = 0.5f + rng.nextFloat() * 1.2f,
                    aiTargetX = safeZoneCenterX + (rng.nextFloat() * 100f - 50f),
                    aiTargetY = safeZoneCenterY + (rng.nextFloat() * 100f - 50f),
                    aiWanderTimer = 1.5f + rng.nextFloat() * 3f
                )
            )
        }

        // Spawn 28 Free Coin Drops (+10 coins each) across Thar Fort Arena
        for (i in 0 until 28) {
            val pos = findSafeSpawnPoint(minRadius = 12f, maxRadius = 165f)
            coinPickups.add(CoinPickup(id = i, x = pos.first, y = pos.second, value = 10))
        }

        // Spawn 14 Medkits for tactical recovery
        for (i in 0 until 14) {
            val pos = findSafeSpawnPoint(minRadius = 16f, maxRadius = 155f)
            medkitPickups.add(MedkitPickup(id = i, x = pos.first, y = pos.second, healAmount = 35))
        }
    }

    private fun findSafeSpawnPoint(minRadius: Float, maxRadius: Float): Pair<Float, Float> {
        repeat(24) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val radius = minRadius + rng.nextFloat() * (maxRadius - minRadius)
            val x = cos(angle) * radius
            val y = sin(angle) * radius
            if (!collidesWithObstacle(x, y, 8f)) {
                return x to y
            }
        }
        return 0f to 65f
    }

    private fun collidesWithObstacle(x: Float, y: Float, padding: Float): Boolean {
        return obstacles.any { obs ->
            x >= obs.x - padding &&
                x <= obs.x + obs.width + padding &&
                y >= obs.y - padding &&
                y <= obs.y + obs.height + padding
        }
    }

    fun step(
        dtRaw: Float,
        moveX: Float,
        moveY: Float,
        aimX: Float,
        aimY: Float,
        isFiring: Boolean
    ): BattleHudSnapshot {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        if (matchFinished) return buildHudSnapshot()

        elapsedTime += dt

        // 1. Shrink Safe Zone
        safeZoneRadius = max(MIN_SAFE_ZONE_RADIUS, safeZoneRadius - BASE_SHRINK_SPEED * dt)

        // 2. Decay transient FX & kill feed
        val tracerIter = tracers.iterator()
        while (tracerIter.hasNext()) {
            val t = tracerIter.next()
            t.life -= dt
            if (t.life <= 0f) tracerIter.remove()
        }
        val burstIter = impacts.iterator()
        while (burstIter.hasNext()) {
            val b = burstIter.next()
            b.life -= dt
            if (b.life <= 0f) burstIter.remove()
        }
        val feedIter = killFeed.iterator()
        while (feedIter.hasNext()) {
            val f = feedIter.next()
            f.remainingTime -= dt
            if (f.remainingTime <= 0f) feedIter.remove()
        }

        // 3. Move & aim Player (mirrors MovePlayer() clamped magnitude <= 1f)
        val p = player
        if (p.alive) {
            p.fireCooldown = max(0f, p.fireCooldown - dt)
            p.hitFlash = max(0f, p.hitFlash - dt)

            val mag = hypot(moveX, moveY)
            val clampedX = if (mag > 1f) moveX / mag else moveX
            val clampedY = if (mag > 1f) moveY / mag else moveY
            moveCombatant(p, clampedX * p.speed * dt, clampedY * p.speed * dt)

            if (hypot(aimX, aimY) > 0.18f) {
                p.angle = atan2(aimY, aimX)
            } else if (mag > 0.18f) {
                // Auto-face nearest visible enemy inside range when firing without aim stick
                if (isFiring) {
                    val nearest = findNearestEnemy(p, p.range * 1.15f)
                    p.angle = if (nearest != null) {
                        atan2(nearest.y - p.y, nearest.x - p.x)
                    } else {
                        atan2(clampedY, clampedX)
                    }
                } else {
                    p.angle = atan2(clampedY, clampedX)
                }
            } else if (isFiring) {
                val nearest = findNearestEnemy(p, p.range * 1.15f)
                if (nearest != null) {
                    p.angle = atan2(nearest.y - p.y, nearest.x - p.x)
                }
            }

            if (isFiring && p.fireCooldown <= 0f) {
                performShot(p)
                p.fireCooldown = PLAYER_FIRE_INTERVAL
            }

            // Auto-collect medkits & nearby touch coins
            for (i in medkitPickups.indices) {
                val m = medkitPickups[i]
                if (!m.collected && p.health < p.maxHealth && hypot(p.x - m.x, p.y - m.y) <= MEDKIT_PICKUP_RADIUS) {
                    medkitPickups[i] = m.copy(collected = true)
                    p.health = min(p.maxHealth, p.health + m.healAmount)
                    impacts.add(ImpactBurst(m.x, m.y, isElimination = false, isCoin = true))
                }
            }
            for (i in coinPickups.indices) {
                val c = coinPickups[i]
                if (!c.collected && hypot(p.x - c.x, p.y - c.y) <= 10f) {
                    coinPickups[i] = c.copy(collected = true)
                    coinsEarnedInMatch += c.value
                    impacts.add(ImpactBurst(c.x, c.y, isElimination = false, isCoin = true))
                }
            }
        }

        // 4. Update AI combatants
        for (i in 1 until combatants.size) {
            val ai = combatants[i]
            if (!ai.alive) continue
            ai.fireCooldown = max(0f, ai.fireCooldown - dt)
            ai.hitFlash = max(0f, ai.hitFlash - dt)
            ai.aiWanderTimer -= dt

            val distFromZone = hypot(ai.x - safeZoneCenterX, ai.y - safeZoneCenterY)
            if (distFromZone > safeZoneRadius * 0.85f) {
                // Sprint back into safe zone
                val angleToCenter = atan2(safeZoneCenterY - ai.y, safeZoneCenterX - ai.x)
                moveCombatant(ai, cos(angleToCenter) * ai.speed * dt, sin(angleToCenter) * ai.speed * dt)
                ai.angle = angleToCenter
            } else {
                val nearestTarget = findNearestEnemy(ai, ai.range * 1.1f)
                if (nearestTarget != null) {
                    val distToTarget = hypot(nearestTarget.x - ai.x, nearestTarget.y - ai.y)
                    val angleToTarget = atan2(nearestTarget.y - ai.y, nearestTarget.x - ai.x)
                    ai.angle = angleToTarget

                    // Strafe / advance tactically
                    val moveAngle = if (distToTarget > ai.range * 0.55f) {
                        angleToTarget
                    } else {
                        angleToTarget + (if (ai.id % 2 == 0) 1.3f else -1.3f)
                    }
                    moveCombatant(ai, cos(moveAngle) * ai.speed * 0.72f * dt, sin(moveAngle) * ai.speed * 0.72f * dt)

                    if (distToTarget <= ai.range && ai.fireCooldown <= 0f) {
                        // Slight inaccuracy for fair mobile combat
                        val spread = (rng.nextFloat() - 0.5f) * 0.24f
                        ai.angle = angleToTarget + spread
                        performShot(ai)
                        ai.fireCooldown = AI_FIRE_INTERVAL + rng.nextFloat() * 0.5f
                    }
                } else {
                    if (ai.aiWanderTimer <= 0f || hypot(ai.aiTargetX - ai.x, ai.aiTargetY - ai.y) < 12f) {
                        val randAngle = rng.nextFloat() * 2f * PI.toFloat()
                        val randR = rng.nextFloat() * (safeZoneRadius * 0.82f)
                        ai.aiTargetX = safeZoneCenterX + cos(randAngle) * randR
                        ai.aiTargetY = safeZoneCenterY + sin(randAngle) * randR
                        ai.aiWanderTimer = 2.0f + rng.nextFloat() * 3.0f
                    }
                    val dir = atan2(ai.aiTargetY - ai.y, ai.aiTargetX - ai.x)
                    ai.angle = dir
                    moveCombatant(ai, cos(dir) * ai.speed * 0.65f * dt, sin(dir) * ai.speed * 0.65f * dt)
                }
            }
        }

        // 5. Safe Zone Storm Damage Tick (every 0.6s)
        zoneDamageAccumulator += dt
        if (zoneDamageAccumulator >= 0.6f) {
            zoneDamageAccumulator -= 0.6f
            val zoneDmg = if (safeZoneRadius < 70f) 9 else 5
            for (c in combatants) {
                if (!c.alive) continue
                val d = hypot(c.x - safeZoneCenterX, c.y - safeZoneCenterY)
                if (d > safeZoneRadius) {
                    applyDamage(c, zoneDmg, attacker = null)
                }
            }
        }

        // 6. Check match completion
        val aliveCount = combatants.count { it.alive }
        if (!p.alive && !matchFinished) {
            finishMatch(victory = false, placement = (aliveCount + 1).coerceIn(2, MAX_PLAYERS))
        } else if (p.alive && aliveCount <= 1 && !matchFinished) {
            finishMatch(victory = true, placement = 1)
        }

        return buildHudSnapshot()
    }

    /** Mirrors Input.GetKeyDown(KeyCode.E) -> CollectCoins() (+10 Free Coins) */
    fun triggerCollectCoins(): Boolean {
        val p = player
        if (!p.alive || matchFinished) return false
        val nearestIdx = coinPickups.indices
            .filter { !coinPickups[it].collected }
            .minByOrNull { hypot(p.x - coinPickups[it].x, p.y - coinPickups[it].y) }
            ?: return false

        val pickup = coinPickups[nearestIdx]
        val dist = hypot(p.x - pickup.x, p.y - pickup.y)
        if (dist <= COIN_COLLECT_RADIUS) {
            coinPickups[nearestIdx] = pickup.copy(collected = true)
            coinsEarnedInMatch += pickup.value
            impacts.add(ImpactBurst(pickup.x, pickup.y, isElimination = false, isCoin = true))
            pushKillFeed("+${pickup.value} Free Coins looted!", isPlayerInvolved = true)
            return true
        }
        return false
    }

    private fun moveCombatant(c: Combatant, dx: Float, dy: Float) {
        val nextX = (c.x + dx).coerceIn(-WORLD_HALF_SIZE, WORLD_HALF_SIZE)
        val nextY = (c.y + dy).coerceIn(-WORLD_HALF_SIZE, WORLD_HALF_SIZE)
        if (!collidesWithObstacle(nextX, c.y, 4.5f)) {
            c.x = nextX
        }
        if (!collidesWithObstacle(c.x, nextY, 4.5f)) {
            c.y = nextY
        }
    }

    private fun findNearestEnemy(source: Combatant, maxDist: Float): Combatant? {
        var best: Combatant? = null
        var bestDist = maxDist
        for (other in combatants) {
            if (!other.alive || other.id == source.id) continue
            val d = hypot(other.x - source.x, other.y - source.y)
            if (d < bestDist) {
                bestDist = d
                best = other
            }
        }
        return best
    }

    /** Mirrors PerformShot() Raycast(ray, out hit, shootingRange) */
    private fun performShot(shooter: Combatant) {
        val dirX = cos(shooter.angle)
        val dirY = sin(shooter.angle)
        val stepSize = 3.5f
        val maxSteps = (shooter.range / stepSize).toInt()

        var endX = shooter.x + dirX * shooter.range
        var endY = shooter.y + dirY * shooter.range
        var hitEnemy: Combatant? = null

        for (step in 1..maxSteps) {
            val sx = shooter.x + dirX * (step * stepSize)
            val sy = shooter.y + dirY * (step * stepSize)

            if (collidesWithObstacle(sx, sy, 0.5f)) {
                endX = sx
                endY = sy
                break
            }

            // Hitbox check (generous for crisp touch-screen feel)
            val hitRadius = if (shooter.isPlayer) 6.5f else 5.2f
            for (target in combatants) {
                if (!target.alive || target.id == shooter.id) continue
                if (hypot(target.x - sx, target.y - sy) <= hitRadius) {
                    hitEnemy = target
                    endX = target.x
                    endY = target.y
                    break
                }
            }
            if (hitEnemy != null) break
        }

        tracers.add(
            TracerBeam(
                startX = shooter.x + dirX * 4f,
                startY = shooter.y + dirY * 4f,
                endX = endX,
                endY = endY,
                isPlayerShot = shooter.isPlayer,
                hitTarget = hitEnemy != null
            )
        )

        if (hitEnemy != null) {
            applyDamage(hitEnemy, shooter.damage, attacker = shooter)
        }
    }

    /** Mirrors TakeDamage(int amount) and Die() -> AwardCoins(50) */
    private fun applyDamage(target: Combatant, amount: Int, attacker: Combatant?) {
        if (!target.alive) return
        target.health = max(0, target.health - amount)
        target.hitFlash = 0.15f
        if (attacker != null && attacker.isPlayer) {
            damageDealt += amount
        }
        impacts.add(ImpactBurst(target.x, target.y, isElimination = target.health <= 0))

        if (target.health <= 0) {
            target.alive = false
            if (attacker != null && attacker.isPlayer) {
                kills += 1
                coinsEarnedInMatch += ELIMINATION_COIN_BONUS
                pushKillFeed("Eliminated ${target.name} (+$ELIMINATION_COIN_BONUS Coins)", isPlayerInvolved = true)
            } else if (target.isPlayer) {
                val killerName = attacker?.name ?: "Safe Zone"
                pushKillFeed("Eliminated by $killerName", isPlayerInvolved = true)
            } else if (killFeed.size < 4) {
                val killerName = attacker?.name ?: "Zone"
                pushKillFeed("$killerName knocked ${target.name}", isPlayerInvolved = false)
            }
        }
    }

    private fun pushKillFeed(msg: String, isPlayerInvolved: Boolean) {
        killFeed.add(0, KillFeedEntry(id = nextFeedId++, message = msg, isPlayerInvolved = isPlayerInvolved))
        while (killFeed.size > 4) {
            killFeed.removeAt(killFeed.lastIndex)
        }
    }

    private fun finishMatch(victory: Boolean, placement: Int) {
        matchFinished = true
        // Mirrors Die() AwardCoins(50) participation bonus + Victory bonus
        coinsEarnedInMatch += if (victory) VICTORY_COIN_BONUS else ELIMINATION_COIN_BONUS
        matchSummary = MatchSummary(
            characterId = playerCharacter.id,
            characterName = playerCharacter.name,
            placement = placement,
            kills = kills,
            damageDealt = damageDealt,
            coinsEarned = coinsEarnedInMatch,
            survivalSeconds = elapsedTime.toInt().coerceAtLeast(1),
            victory = victory
        )
    }

    fun buildHudSnapshot(): BattleHudSnapshot {
        val p = player
        val distToZone = hypot(p.x - safeZoneCenterX, p.y - safeZoneCenterY)
        val nearbyCoin = p.alive && coinPickups.any {
            !it.collected && hypot(p.x - it.x, p.y - it.y) <= COIN_COLLECT_RADIUS
        }
        return BattleHudSnapshot(
            health = p.health,
            maxHealth = p.maxHealth,
            playersAlive = combatants.count { it.alive },
            maxPlayers = MAX_PLAYERS,
            kills = kills,
            coinsEarnedInMatch = coinsEarnedInMatch,
            safeZoneRadius = safeZoneRadius,
            maxSafeZoneRadius = INITIAL_SAFE_ZONE_RADIUS,
            insideSafeZone = distToZone <= safeZoneRadius,
            nearbyCoinAvailable = nearbyCoin,
            elapsedSeconds = elapsedTime.toInt(),
            damageDealt = damageDealt,
            killFeed = killFeed.toList(),
            matchFinished = matchFinished,
            summary = matchSummary
        )
    }
}
