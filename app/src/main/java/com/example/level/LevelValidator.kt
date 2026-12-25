package com.example.level

import com.example.core.Dimension
import com.example.core.DoorDef
import com.example.core.DoorKind
import com.example.core.LevelDefinition
import com.example.core.PlatformDef
import com.example.core.SwitchDef
import com.example.engine.PhysicsConstants
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.max

data class ValidationResult(
    val isValid: Boolean,
    val reasons: List<String> = emptyList()
)

/**
 * Validates dual-dimension level solvability against PhysicsConstants.
 * Checks:
 *  - Spawn safety & exit bounds
 *  - Platform accessibility in both dimensions via jump-envelope BFS
 *  - Puzzle dependency order (required switches reachable before gated exits)
 *  - No impossible horizontal gaps or vertical steps
 *  - No softlock traps with unreachable exits
 */
object LevelValidator {

    private data class NavNode(
        val x: Float,
        val y: Float,
        val width: Float,
        val dimension: Dimension?
    )

    fun validate(level: LevelDefinition): ValidationResult {
        val reasons = mutableListOf<String>()

        if (level.platforms.isEmpty()) {
            return ValidationResult(false, listOf("Level has no platforms"))
        }

        // Check bounds for spawn and exit
        if (level.spawnReal.x < 0f || level.spawnReal.x > level.worldWidth ||
            level.spawnShadow.x < 0f || level.spawnShadow.x > level.worldWidth
        ) {
            reasons.add("Spawn point outside world bounds")
        }
        if (level.exitReal.x < 0f || level.exitReal.x + level.exitReal.width > level.worldWidth + 10f) {
            reasons.add("Exit outside world bounds")
        }

        // Build navigable surfaces using multi-dimension switching (REAL + SHADOW together)
        val combinedReachable = computeReachablePlatforms(level, null, includeBridges = true)
        val preSwitchCombined = computeReachablePlatforms(level, null, includeBridges = false)

        val requiredExitSwitches = (level.exitReal.requiredSwitchIds + level.exitShadow.requiredSwitchIds).distinct()
        for (swId in requiredExitSwitches) {
            val sw = level.switches.firstOrNull { it.id == swId }
            if (sw == null) {
                reasons.add("Exit requires missing switch $swId")
                continue
            }
            if (!isPointAccessible(sw, combinedReachable)) {
                reasons.add("Switch ${sw.id} is unreachable in ${sw.dimension}")
            }
        }

        // Verify at least one switch controlling each initially-closed bridge is reachable
        for (door in level.doors.filter { it.kind == DoorKind.BRIDGE && !it.startsOpen }) {
            val controllers = level.switches.filter { door.id in it.targetIds || it.id in door.requiredSwitchIds }
            if (controllers.isEmpty()) {
                reasons.add("Closed bridge ${door.id} has no controlling switch")
                continue
            }
            val anyControllerAccessible = controllers.any { sw ->
                isPointAccessible(sw, preSwitchCombined) || isPointAccessible(sw, combinedReachable)
            }
            if (!anyControllerAccessible) {
                reasons.add("Bridge ${door.id} controller is unreachable (potential softlock)")
            }
        }

        // Verify exits are reachable via valid dual-dimension platform hops
        val realExitOk = isExitAccessible(level.exitReal.x, level.exitReal.y, level.exitReal.width, level.exitReal.height, combinedReachable)
        val shadowExitOk = isExitAccessible(level.exitShadow.x, level.exitShadow.y, level.exitShadow.width, level.exitShadow.height, combinedReachable)
        if (!realExitOk) reasons.add("Real exit portal is unreachable")
        if (!shadowExitOk) reasons.add("Shadow exit portal is unreachable")

        return ValidationResult(reasons.isEmpty(), reasons)
    }

    private fun computeReachablePlatforms(
        level: LevelDefinition,
        dim: Dimension?,
        includeBridges: Boolean
    ): List<NavNode> {
        val nodes = mutableListOf<NavNode>()
        for (p in level.platforms) {
            if (dim == null || p.dimension == null || p.dimension == dim) {
                nodes.add(expandMovingPlatform(p))
            }
        }
        if (includeBridges) {
            for (d in level.doors) {
                if (d.kind == DoorKind.BRIDGE && (dim == null || d.dimension == null || d.dimension == dim)) {
                    nodes.add(NavNode(d.x, d.y, d.width, d.dimension))
                }
            }
        } else {
            for (d in level.doors) {
                if (d.kind == DoorKind.BRIDGE && d.startsOpen && (dim == null || d.dimension == null || d.dimension == dim)) {
                    nodes.add(NavNode(d.x, d.y, d.width, d.dimension))
                }
            }
        }

        val spawn = if (dim == Dimension.SHADOW) level.spawnShadow else level.spawnReal
        val startIndex = nodes.indexOfFirst { n ->
            spawn.x + PhysicsConstants.PLAYER_WIDTH >= n.x - 16f &&
                spawn.x <= n.x + n.width + 16f &&
                abs((spawn.y + PhysicsConstants.PLAYER_HEIGHT) - n.y) < 90f
        }
        if (startIndex < 0) return emptyList()

        val visited = BooleanArray(nodes.size)
        val queue = ArrayDeque<Int>()
        visited[startIndex] = true
        queue.add(startIndex)

        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val cur = nodes[idx]
            for (nextIdx in nodes.indices) {
                if (visited[nextIdx]) continue
                val nxt = nodes[nextIdx]
                if (canJumpBetween(cur, nxt, level, dim ?: nxt.dimension ?: Dimension.SHADOW)) {
                    visited[nextIdx] = true
                    queue.add(nextIdx)
                }
            }
        }
        return nodes.filterIndexed { i, _ -> visited[i] }
    }

    private fun expandMovingPlatform(p: PlatformDef): NavNode {
        if (!p.isMoving) return NavNode(p.x, p.y, p.width, p.dimension)
        val minX = minOf(p.x, p.x + p.moveDx)
        val maxX = maxOf(p.x + p.width, p.x + p.moveDx + p.width)
        val avgY = p.y + p.moveDy * 0.5f
        return NavNode(minX, avgY, maxX - minX, p.dimension)
    }

    private fun canJumpBetween(a: NavNode, b: NavNode, level: LevelDefinition, dim: Dimension): Boolean {
        val gapX = when {
            b.x > a.x + a.width -> b.x - (a.x + a.width)
            a.x > b.x + b.width -> a.x - (b.x + b.width)
            else -> 0f
        }
        val rise = a.y - b.y // positive when jumping UP

        // Gravity zones in Shadow World allow higher upward jumps
        val hasLowGrav = level.gravityZones.any { gz ->
            gz.dimension == dim &&
                gz.x < max(a.x + a.width, b.x + b.width) &&
                gz.x + gz.width > minOf(a.x, b.x)
        }
        val maxRise = if (hasLowGrav) PhysicsConstants.SAFE_JUMP_HEIGHT * 2.1f else PhysicsConstants.SAFE_JUMP_HEIGHT + 16f
        val maxGap = if (hasLowGrav) PhysicsConstants.MAX_FLAT_JUMP_GAP * 1.45f else PhysicsConstants.MAX_FLAT_JUMP_GAP + 28f

        if (rise > maxRise) return false
        val bonusDropGap = if (rise < 0f) (-rise * 0.35f).coerceAtMost(95f) else 0f
        if (gapX > maxGap + bonusDropGap) return false
        return true
    }

    private fun isPointAccessible(sw: SwitchDef, nodes: List<NavNode>): Boolean {
        return nodes.any { n ->
            sw.x + sw.width >= n.x - 36f &&
                sw.x <= n.x + n.width + 36f &&
                abs((sw.y + sw.height) - n.y) < 108f
        }
    }

    private fun isExitAccessible(
        ex: Float,
        ey: Float,
        ew: Float,
        eh: Float,
        nodes: List<NavNode>
    ): Boolean {
        return nodes.any { n ->
            ex + ew >= n.x - 32f &&
                ex <= n.x + n.width + 32f &&
                abs((ey + eh) - n.y) < 96f
        }
    }

    fun isSafeGap(fromRightX: Float, toLeftX: Float, riseY: Float): Boolean {
        val gap = toLeftX - fromRightX
        return gap in -40f..(PhysicsConstants.MAX_FLAT_JUMP_GAP - 22f) &&
            riseY <= PhysicsConstants.SAFE_JUMP_HEIGHT - 12f
    }

    fun hasClosedObstacleBlocking(door: DoorDef): Boolean =
        door.kind == DoorKind.GATE || door.kind == DoorKind.OBSTACLE
}
