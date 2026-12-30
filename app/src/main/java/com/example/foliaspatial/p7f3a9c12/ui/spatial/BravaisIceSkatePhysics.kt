package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min

/**
 * Zero-allocation primitive ring-buffer velocity estimator tailored for XR hand-pinch /
 * controller-ray / mouse drag releases.
 *
 * Uses a 90 ms rolling window with exponential recency weighting while ignoring trailing
 * `< 24 ms` micro-pause jitter on lift-off so flicks never collapse to near-zero speed.
 */
internal class IceSkateVelocityEstimator {
    private val timesMs = LongArray(CAPACITY)
    private val dxs = FloatArray(CAPACITY)
    private val dys = FloatArray(CAPACITY)
    private var head = 0
    private var count = 0

    fun reset() {
        head = 0
        count = 0
    }

    fun addDelta(uptimeMs: Long, dx: Float, dy: Float) {
        timesMs[head] = uptimeMs
        dxs[head] = dx
        dys[head] = dy
        head = (head + 1) % CAPACITY
        if (count < CAPACITY) count++
    }

    fun estimateVelocityPxPerSec(nowMs: Long): Offset {
        if (count == 0) return Offset.Zero

        // Identify the most recent non-trivial motion sample (ignoring tiny release pause jitter).
        var anchorTimeMs = -1L
        var i = 0
        while (i < count) {
            val idx = (head - 1 - i + CAPACITY) % CAPACITY
            val t = timesMs[idx]
            val ageMs = nowMs - t
            if (ageMs > WINDOW_MAX_AGE_MS) break
            val mag = hypot(dxs[idx], dys[idx])
            if (mag >= MIN_SAMPLE_MOTION_PX || ageMs >= RELEASE_PAUSE_IGNORE_MS) {
                if (anchorTimeMs < 0L) anchorTimeMs = t
            }
            i++
        }
        if (anchorTimeMs < 0L) return Offset.Zero

        // Accumulate weighted displacement over a rolling 90 ms window ending at anchorTimeMs.
        var sumWx = 0f
        var sumWy = 0f
        var sumW = 0f
        var minT = anchorTimeMs
        var maxT = anchorTimeMs
        var used = 0
        var totalDx = 0f
        var totalDy = 0f
        var peakSpeedX = 0f
        var peakSpeedY = 0f
        var peakSpeedMag = 0f

        var j = 0
        while (j < count) {
            val idx = (head - 1 - j + CAPACITY) % CAPACITY
            val t = timesMs[idx]
            if (nowMs - t > WINDOW_MAX_AGE_MS) break
            if (t <= anchorTimeMs && (anchorTimeMs - t) <= ROLLING_WINDOW_MS) {
                val dtFromAnchor = (anchorTimeMs - t).coerceAtLeast(0L).toFloat()
                val recencyWeight = exp(-dtFromAnchor / RECENCY_TAU_MS)
                val sx = dxs[idx]
                val sy = dys[idx]
                sumWx += sx * recencyWeight
                sumWy += sy * recencyWeight
                sumW += recencyWeight
                totalDx += sx
                totalDy += sy
                if (t < minT) minT = t
                if (t > maxT) maxT = t

                // Track instantaneous interval speed relative to the previous older sample.
                if (j + 1 < count) {
                    val prevIdx = (head - 2 - j + CAPACITY) % CAPACITY
                    val dtPrevMs = t - timesMs[prevIdx]
                    if (dtPrevMs in 4L..60L) {
                        val dtSec = dtPrevMs * 0.001f
                        val vx = sx / dtSec
                        val vy = sy / dtSec
                        val vMag = hypot(vx, vy)
                        if (vMag > peakSpeedMag) {
                            peakSpeedMag = vMag
                            peakSpeedX = vx
                            peakSpeedY = vy
                        }
                    }
                }
                used++
            }
            j++
        }

        if (used == 0 || sumW <= 0f) return Offset.Zero

        val spanMs = (maxT - minT).coerceAtLeast(11L)
        val windowSec = if (used == 1) SINGLE_SAMPLE_DT_SEC else (spanMs * 0.001f)
        val avgVx = totalDx / windowSec
        val avgVy = totalDy / windowSec
        val weightedMag = hypot(sumWx, sumWy)
        val avgMag = hypot(avgVx, avgVy)

        // Blend rolling average (smooth direction) with peak-weighted recency (preserves flick snap).
        val baseVx: Float
        val baseVy: Float
        if (peakSpeedMag > 0f && used >= 2) {
            val blendedDirX: Float
            val blendedDirY: Float
            if (weightedMag > 0.001f) {
                blendedDirX = sumWx / weightedMag
                blendedDirY = sumWy / weightedMag
            } else if (avgMag > 0.001f) {
                blendedDirX = avgVx / avgMag
                blendedDirY = avgVy / avgMag
            } else {
                return Offset.Zero
            }
            val blendedSpeed = avgMag * 0.45f + peakSpeedMag * 0.55f
            baseVx = blendedDirX * blendedSpeed
            baseVy = blendedDirY * blendedSpeed
        } else {
            val singleDirX = if (weightedMag > 0.001f) sumWx / weightedMag else 0f
            val singleDirY = if (weightedMag > 0.001f) sumWy / weightedMag else 0f
            baseVx = singleDirX * avgMag
            baseVy = singleDirY * avgMag
        }

        // Preserve directional accuracy if raw peak aligned closely with weighted direction.
        val finalVx = if (peakSpeedMag > 0f && abs(baseVx) < 0.01f && abs(baseVy) < 0.01f) peakSpeedX else baseVx
        val finalVy = if (peakSpeedMag > 0f && abs(baseVx) < 0.01f && abs(baseVy) < 0.01f) peakSpeedY else baseVy
        val finalSpeed = hypot(finalVx, finalVy)
        return if (finalSpeed > MAX_FLING_SPEED_PX_PER_SEC) {
            val clampScale = MAX_FLING_SPEED_PX_PER_SEC / finalSpeed
            Offset(finalVx * clampScale, finalVy * clampScale)
        } else {
            Offset(finalVx, finalVy)
        }
    }

    companion object {
        internal const val CAPACITY = 12
        internal const val ROLLING_WINDOW_MS = 90L
        internal const val WINDOW_MAX_AGE_MS = 140L
        internal const val RELEASE_PAUSE_IGNORE_MS = 24L
        internal const val RECENCY_TAU_MS = 48f
        internal const val MIN_SAMPLE_MOTION_PX = 1.25f
        internal const val SINGLE_SAMPLE_DT_SEC = 1f / 90f
        internal const val MAX_FLING_SPEED_PX_PER_SEC = 6500f
    }
}

/**
 * 90 Hz kinetic "ice-skating" physics core matching Desktop `folia-major`'s effortless curling-stone glide.
 *
 * Designed for dual-layer separation:
 * - `renderPanState`: mutated once per display frame ONLY inside the GPU draw phase (zero recomposition).
 * - `settledPanState`: updated ONLY once after `REST_HYSTERESIS_MS` of complete stillness so an optional
 *   Rest Compose Hover Layer never mounts/disposes during consecutive flicks.
 */
internal class BravaisIceSkatePhysics(
    initialPan: Offset = Offset.Zero,
) {
    val renderPanState: MutableState<Offset> = mutableStateOf(initialPan)
    val settledPanState: MutableState<Offset> = mutableStateOf(initialPan)
    val isKineticGlidingState: MutableState<Boolean> = mutableStateOf(false)

    private val velocityEstimator = IceSkateVelocityEstimator()
    private var targetPan: Offset = initialPan
    private var velocity: Offset = Offset.Zero
    private var isDragging: Boolean = false
    private var isFlinging: Boolean = false
    private var isAnimating: Boolean = false
    private var animStartPan: Offset = Offset.Zero
    private var animTargetPan: Offset = Offset.Zero
    private var animStartMs: Long = -1L
    private var animDurationMs: Long = 260L
    private var restCooldownStartMs: Long = NO_COOLDOWN

    var panBounds: IceSkatePanBounds? = null

    val currentVelocity: Offset get() = velocity
    val isActivelyMoving: Boolean get() = isDragging || isFlinging || isAnimating
    val needsTicker: Boolean
        get() = isDragging || isFlinging || isAnimating || restCooldownStartMs != NO_COOLDOWN ||
            hypot(targetPan.x - renderPanState.value.x, targetPan.y - renderPanState.value.y) > TARGET_EPSILON_PX ||
            (panBounds?.let { b ->
                val clamped = clampOffset(renderPanState.value, b)
                hypot(clamped.x - renderPanState.value.x, clamped.y - renderPanState.value.y) > TARGET_EPSILON_PX
            } ?: false)

    private fun clampOffset(o: Offset, b: IceSkatePanBounds): Offset = Offset(
        x = o.x.coerceIn(b.minX, b.maxX),
        y = o.y.coerceIn(b.minY, b.maxY),
    )

    fun onPointerDown(nowMs: Long) {
        velocity = Offset.Zero
        isFlinging = false
        isAnimating = false
        animStartMs = -1L
        targetPan = renderPanState.value
        restCooldownStartMs = nowMs
        velocityEstimator.reset()
        setKineticGliding(true)
    }

    fun onDragDelta(deltaLocal: Offset, uptimeMs: Long) {
        if (!isDragging) {
            isDragging = true
            isFlinging = false
            isAnimating = false
            animStartMs = -1L
            velocity = Offset.Zero
            targetPan = renderPanState.value
        }
        restCooldownStartMs = NO_COOLDOWN
        val b = panBounds
        if (b != null) {
            val nextX = if ((targetPan.x < b.minX && deltaLocal.x < 0f) || (targetPan.x > b.maxX && deltaLocal.x > 0f)) {
                targetPan.x + deltaLocal.x * RUBBER_BAND_RESISTANCE
            } else {
                targetPan.x + deltaLocal.x
            }
            val nextY = if ((targetPan.y < b.minY && deltaLocal.y < 0f) || (targetPan.y > b.maxY && deltaLocal.y > 0f)) {
                targetPan.y + deltaLocal.y * RUBBER_BAND_RESISTANCE
            } else {
                targetPan.y + deltaLocal.y
            }
            targetPan = Offset(nextX, nextY)
        } else {
            targetPan += deltaLocal
        }
        velocityEstimator.addDelta(uptimeMs, deltaLocal.x, deltaLocal.y)
        setKineticGliding(true)
    }

    fun onDragEnd(nowMs: Long) {
        isDragging = false
        val releaseVel = velocityEstimator.estimateVelocityPxPerSec(nowMs)
        velocityEstimator.reset()
        val speed = hypot(releaseVel.x, releaseVel.y)
        if (speed >= SETTLE_SPEED_THRESHOLD_PX_PER_SEC) {
            velocity = releaseVel
            isFlinging = true
            restCooldownStartMs = NO_COOLDOWN
            targetPan = renderPanState.value
            setKineticGliding(true)
        } else {
            velocity = Offset.Zero
            isFlinging = false
            val b = panBounds
            if (b != null) {
                targetPan = clampOffset(renderPanState.value, b)
            }
            if (restCooldownStartMs == NO_COOLDOWN) {
                restCooldownStartMs = nowMs
            }
        }
    }

    fun onDragCancel(nowMs: Long) {
        isDragging = false
        isFlinging = false
        isAnimating = false
        animStartMs = -1L
        velocity = Offset.Zero
        targetPan = renderPanState.value
        velocityEstimator.reset()
        restCooldownStartMs = nowMs
    }

    /**
     * Smoothly animates the lattice to [target] (e.g. recentering the `-4°` Collection spine)
     * with zero recomposition during the glide.
     */
    fun animateTo(target: Offset, durationMs: Long = 260L) {
        val clampedTarget = panBounds?.let { clampOffset(target, it) } ?: target
        val cur = renderPanState.value
        velocity = Offset.Zero
        isDragging = false
        isFlinging = false
        velocityEstimator.reset()
        if (hypot(clampedTarget.x - cur.x, clampedTarget.y - cur.y) < 1f) {
            isAnimating = false
            animStartMs = -1L
            snapTo(clampedTarget)
            return
        }
        animStartPan = cur
        animTargetPan = clampedTarget
        animStartMs = -1L
        animDurationMs = durationMs.coerceAtLeast(1L)
        targetPan = clampedTarget
        isAnimating = true
        restCooldownStartMs = NO_COOLDOWN
        setKineticGliding(true)
    }

    /**
     * Converts mouse-wheel or trackpad 2D scroll deltas into smooth additive ice-skating momentum.
     */
    fun injectScrollImpulse(scrollDeltaLocal: Offset, nowMs: Long) {
        if (scrollDeltaLocal == Offset.Zero) return
        val impulseX = scrollDeltaLocal.x * SCROLL_IMPULSE_SCALE_PX_PER_SEC
        val impulseY = scrollDeltaLocal.y * SCROLL_IMPULSE_SCALE_PX_PER_SEC
        var vx = velocity.x + impulseX
        var vy = velocity.y + impulseY
        val speed = hypot(vx, vy)
        if (speed > IceSkateVelocityEstimator.MAX_FLING_SPEED_PX_PER_SEC) {
            val scale = IceSkateVelocityEstimator.MAX_FLING_SPEED_PX_PER_SEC / speed
            vx *= scale
            vy *= scale
        }
        isAnimating = false
        animStartMs = -1L
        velocity = Offset(vx, vy)
        isFlinging = true
        restCooldownStartMs = NO_COOLDOWN
        targetPan = renderPanState.value
        setKineticGliding(true)
    }

    /**
     * Instant programmatic reposition (e.g., reset wall pan, switch playlist collection).
     */
    fun snapTo(pan: Offset, nowMs: Long = 0L) {
        val clampedPan = panBounds?.let { clampOffset(pan, it) } ?: pan
        velocity = Offset.Zero
        isDragging = false
        isFlinging = false
        isAnimating = false
        animStartMs = -1L
        velocityEstimator.reset()
        targetPan = clampedPan
        renderPanState.value = clampedPan
        settledPanState.value = clampedPan
        restCooldownStartMs = NO_COOLDOWN
        setKineticGliding(false)
    }

    /**
     * Advances physics by `dtSec` (clamped safely to prevent huge post-GC jumps).
     * Returns `true` while the frame ticker should keep running.
     */
    fun stepFrame(dtSec: Float, nowMs: Long): Boolean {
        val dt = dtSec.coerceIn(0f, MAX_DT_SEC)
        if (dt <= 0f) return needsTicker

        val cur = renderPanState.value
        if (isAnimating) {
            if (animStartMs < 0L) animStartMs = nowMs
            val t = ((nowMs - animStartMs).toFloat() / animDurationMs.toFloat()).coerceIn(0f, 1f)
            val inv = 1f - t
            val ease = 1f - inv * inv * inv
            val next = Offset(
                x = animStartPan.x + (animTargetPan.x - animStartPan.x) * ease,
                y = animStartPan.y + (animTargetPan.y - animStartPan.y) * ease,
            )
            renderPanState.value = next
            targetPan = next
            if (t >= 1f) {
                isAnimating = false
                animStartMs = -1L
                renderPanState.value = animTargetPan
                targetPan = animTargetPan
                restCooldownStartMs = nowMs
            }
            return true
        }

        if (isDragging) {
            val alpha = 1f - exp(-dt * DRAG_FOLLOW_RATE)
            val next = Offset(
                x = cur.x + (targetPan.x - cur.x) * alpha,
                y = cur.y + (targetPan.y - cur.y) * alpha,
            )
            renderPanState.value = next
            restCooldownStartMs = NO_COOLDOWN
            setKineticGliding(true)
            return true
        }

        if (isFlinging) {
            val b = panBounds
            val speed = hypot(velocity.x, velocity.y)
            val isOutsideBounds = b != null && (
                cur.x < b.minX - TARGET_EPSILON_PX || cur.x > b.maxX + TARGET_EPSILON_PX ||
                    cur.y < b.minY - TARGET_EPSILON_PX || cur.y > b.maxY + TARGET_EPSILON_PX
                )
            if (speed <= SETTLE_SPEED_THRESHOLD_PX_PER_SEC && !isOutsideBounds) {
                velocity = Offset.Zero
                isFlinging = false
                targetPan = if (b != null) clampOffset(cur, b) else cur
                restCooldownStartMs = nowMs
            } else {
                // Smoothly blend curling-stone low friction into crisp braking friction below the knee speed.
                val u = (1f - (speed / SETTLE_BLEND_SPEED_PX_PER_SEC)).coerceIn(0f, 1f)
                val settleBlend = u * (0.35f + 0.65f * u)
                val friction = ICE_FRICTION_GLIDE + (ICE_FRICTION_SETTLE - ICE_FRICTION_GLIDE) * settleBlend
                val decay = exp(-friction * dt)
                var nextVx = velocity.x * decay
                var nextVy = velocity.y * decay
                // Exact analytical displacement integral for smooth frame-rate-independent glide.
                val stepFactor = if (friction > 1e-4f) (1f - decay) / friction else dt
                var nextX = cur.x + velocity.x * stepFactor
                var nextY = cur.y + velocity.y * stepFactor

                var stillSpringing = false
                if (b != null) {
                    val springAlpha = 1f - exp(-BOUND_SPRING_RATE * dt)
                    val dampFactor = exp(-BOUND_DAMP_RATE * dt)
                    if (nextX < b.minX) {
                        val err = b.minX - nextX
                        if (nextVx < 0f) nextVx *= dampFactor
                        nextX += err * springAlpha
                        if (abs(b.minX - nextX) < 0.5f && abs(nextVx) < SETTLE_SPEED_THRESHOLD_PX_PER_SEC) {
                            nextX = b.minX
                            nextVx = 0f
                        } else {
                            stillSpringing = true
                        }
                    } else if (nextX > b.maxX) {
                        val err = nextX - b.maxX
                        if (nextVx > 0f) nextVx *= dampFactor
                        nextX -= err * springAlpha
                        if (abs(nextX - b.maxX) < 0.5f && abs(nextVx) < SETTLE_SPEED_THRESHOLD_PX_PER_SEC) {
                            nextX = b.maxX
                            nextVx = 0f
                        } else {
                            stillSpringing = true
                        }
                    }
                    if (nextY < b.minY) {
                        val err = b.minY - nextY
                        if (nextVy < 0f) nextVy *= dampFactor
                        nextY += err * springAlpha
                        if (abs(b.minY - nextY) < 0.5f && abs(nextVy) < SETTLE_SPEED_THRESHOLD_PX_PER_SEC) {
                            nextY = b.minY
                            nextVy = 0f
                        } else {
                            stillSpringing = true
                        }
                    } else if (nextY > b.maxY) {
                        val err = nextY - b.maxY
                        if (nextVy > 0f) nextVy *= dampFactor
                        nextY -= err * springAlpha
                        if (abs(nextY - b.maxY) < 0.5f && abs(nextVy) < SETTLE_SPEED_THRESHOLD_PX_PER_SEC) {
                            nextY = b.maxY
                            nextVy = 0f
                        } else {
                            stillSpringing = true
                        }
                    }
                }

                val nextPan = Offset(x = nextX, y = nextY)
                renderPanState.value = nextPan
                targetPan = nextPan
                velocity = Offset(nextVx, nextVy)

                if (!stillSpringing && hypot(nextVx, nextVy) <= SETTLE_SPEED_THRESHOLD_PX_PER_SEC) {
                    velocity = Offset.Zero
                    isFlinging = false
                    targetPan = if (b != null) clampOffset(nextPan, b) else nextPan
                    restCooldownStartMs = nowMs
                }
            }
            return true
        }

        // Pull any sub-pixel drag remainder or soft bound overshoot smoothly to rest before starting rest hysteresis.
        panBounds?.let { b ->
            targetPan = clampOffset(targetPan, b)
        }
        val remDx = targetPan.x - cur.x
        val remDy = targetPan.y - cur.y
        if (hypot(remDx, remDy) > TARGET_EPSILON_PX) {
            val alpha = 1f - exp(-dt * DRAG_FOLLOW_RATE)
            renderPanState.value = Offset(cur.x + remDx * alpha, cur.y + remDy * alpha)
            return true
        } else if (cur != targetPan) {
            renderPanState.value = targetPan
        }

        // Rest hysteresis cooldown prevents compose hover-layer thrashing across consecutive flicks.
        if (restCooldownStartMs != NO_COOLDOWN) {
            val elapsedMs = nowMs - restCooldownStartMs
            if (elapsedMs >= REST_HYSTERESIS_MS) {
                restCooldownStartMs = NO_COOLDOWN
                settledPanState.value = renderPanState.value
                setKineticGliding(false)
                return false
            }
            return true
        }

        setKineticGliding(false)
        return false
    }

    private fun setKineticGliding(active: Boolean) {
        if (isKineticGlidingState.value != active) {
            isKineticGlidingState.value = active
        }
    }

    companion object {
        const val DRAG_FOLLOW_RATE = 48f
        const val ICE_FRICTION_GLIDE = 1.60f
        const val ICE_FRICTION_SETTLE = 11.2f
        const val SETTLE_BLEND_SPEED_PX_PER_SEC = 620f
        const val SETTLE_SPEED_THRESHOLD_PX_PER_SEC = 55f
        const val REST_HYSTERESIS_MS = 75L
        const val SCROLL_IMPULSE_SCALE_PX_PER_SEC = 1350f
        const val RUBBER_BAND_RESISTANCE = 0.22f
        const val BOUND_SPRING_RATE = 16f
        const val BOUND_DAMP_RATE = 18f
        private const val TARGET_EPSILON_PX = 0.25f
        private const val MAX_DT_SEC = 0.05f
        private const val NO_COOLDOWN = -1L
    }
}

/**
 * Remembers a [BravaisIceSkatePhysics] controller driven by Compose's vsync `withFrameNanos`
 * ONLY while active (zero idle CPU drain at rest).
 */
@Composable
internal fun rememberBravaisIceSkatePhysics(
    initialPan: Offset = Offset.Zero,
    externalPanSink: MutableState<Offset>? = null,
): BravaisIceSkatePhysics {
    val physics = remember { BravaisIceSkatePhysics(initialPan) }
    val tickerActive = physics.isKineticGlidingState.value

    LaunchedEffect(tickerActive, physics, externalPanSink) {
        if (!tickerActive && !physics.needsTicker) return@LaunchedEffect
        var lastFrameNs = 0L
        while (true) {
            val keepRunning = withFrameNanos { frameNs ->
                val dtSec = if (lastFrameNs == 0L) 1f / 90f else (frameNs - lastFrameNs) * 1e-9f
                lastFrameNs = frameNs
                val nowMs = frameNs / 1_000_000L
                val alive = physics.stepFrame(dtSec, nowMs)
                externalPanSink?.value = physics.renderPanState.value
                alive
            }
            if (!keepRunning) break
        }
    }

    return physics
}
