package com.roamies.freefall.feature.screen

import com.roamies.freefall.core.safety.HandsOffApps
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

data class FrameDimensions(val width: Int, val height: Int)

/**
 * Downscales captured dimensions so the longest edge never exceeds [maxLongEdge],
 * preserving aspect ratio. Ports Freefall's `fit_size`.
 */
fun fitSize(width: Int, height: Int, maxLongEdge: Int = 1280): FrameDimensions {
    if (width <= 0 || height <= 0 || maxLongEdge <= 0) return FrameDimensions(0, 0)
    val longest = max(width, height)
    if (longest <= maxLongEdge) return FrameDimensions(width, height)
    val scale = maxLongEdge.toDouble() / longest.toDouble()
    val w = (width * scale).roundToInt().coerceAtLeast(1)
    val h = (height * scale).roundToInt().coerceAtLeast(1)
    return FrameDimensions(w, h)
}

data class ScreenFrame(
    val seq: Long,
    val timestampMs: Long,
    val width: Int,
    val height: Int,
    val contentHash: String,
    val bytes: ByteArray,
    val changed: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ScreenFrame) return false
        return seq == other.seq && contentHash == other.contentHash
    }

    override fun hashCode(): Int = 31 * seq.hashCode() + contentHash.hashCode()
}

/**
 * Bounded in-memory ring buffer with consecutive-frame deduplication.
 * Never writes screenshots to disk. Call [clear] immediately when capture stops.
 */
class FrameRing(
    private val maxFrames: Int = 3,
    private val maxTotalBytes: Int = 4 * 1024 * 1024
) {
    private val frames = ArrayDeque<ScreenFrame>()
    private var totalBytes: Int = 0
    private var lastSeq: Long = 0L

    val size: Int get() = frames.size
    val currentBytes: Int get() = totalBytes

    fun push(
        seq: Long,
        timestampMs: Long,
        width: Int,
        height: Int,
        payload: ByteArray
    ): ScreenFrame? {
        if (seq <= lastSeq || width <= 0 || height <= 0) return null
        if (payload.size > maxTotalBytes) return null

        val hash = sha256Hex(payload)
        val previous = frames.lastOrNull()
        val changed = previous == null || previous.contentHash != hash
        val storedBytes = if (!changed && previous != null) previous.bytes else payload

        val frame = ScreenFrame(
            seq = seq,
            timestampMs = timestampMs,
            width = width,
            height = height,
            contentHash = hash,
            bytes = storedBytes,
            changed = changed
        )

        lastSeq = seq
        // Avoid double-counting bytes when deduplicating an identical heartbeat frame.
        if (changed) {
            totalBytes += storedBytes.size
        }
        frames.addLast(frame)

        while (frames.size > maxFrames || totalBytes > maxTotalBytes) {
            val removed = frames.removeFirst()
            if (frames.none { it.bytes === removed.bytes }) {
                totalBytes = (totalBytes - removed.bytes.size).coerceAtLeast(0)
            }
        }
        return frame
    }

    fun newest(): ScreenFrame? = frames.lastOrNull()

    fun clear() {
        frames.clear()
        totalBytes = 0
        lastSeq = 0L
    }

    companion object {
        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            val hex = StringBuilder(digest.size * 2)
            for (b in digest) {
                val v = b.toInt() and 0xFF
                hex.append(Character.forDigit(v ushr 4, 16))
                hex.append(Character.forDigit(v and 0x0F, 16))
            }
            return hex.toString()
        }
    }
}

sealed class FrameGuardDecision {
    data object Allow : FrameGuardDecision()
    data class Hold(val reason: String, val rule: String) : FrameGuardDecision()
}

data class FrameGuardState(
    val activePackage: String? = null,
    val isPasswordFieldFocused: Boolean = false,
    val isSecureWindowFlagged: Boolean = false,
    val userConsentActive: Boolean = false
)

/**
 * Blocks frame processing whenever consent is missing or a protected /
 * sensitive screen is detected.
 *
 * Limitation: On Android, without a privileged AccessibilityService, third-party
 * password fields or FLAG_SECURE windows may not always expose metadata before
 * capture; Android itself blanks FLAG_SECURE surfaces in MediaProjection output.
 */
object FrameGuard {
    fun evaluate(state: FrameGuardState): FrameGuardDecision = when {
        !state.userConsentActive -> FrameGuardDecision.Hold(
            reason = "Screen capture consent is not active.",
            rule = "NO_CONSENT"
        )
        state.isPasswordFieldFocused -> FrameGuardDecision.Hold(
            reason = "Capture paused because a password field is focused.",
            rule = "PASSWORD_FIELD"
        )
        state.isSecureWindowFlagged -> FrameGuardDecision.Hold(
            reason = "Capture paused because the window is marked FLAG_SECURE.",
            rule = "FLAG_SECURE"
        )
        HandsOffApps.isBlocked(state.activePackage) -> FrameGuardDecision.Hold(
            reason = "Capture blocked for sensitive app (${state.activePackage}).",
            rule = "HANDS_OFF_APP"
        )
        else -> FrameGuardDecision.Allow
    }
}
