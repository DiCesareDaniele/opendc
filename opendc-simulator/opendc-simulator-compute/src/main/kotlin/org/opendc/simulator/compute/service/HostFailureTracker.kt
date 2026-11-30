package org.opendc.simulator.compute.service

import org.opendc.common.units.TimeDelta
import org.opendc.simulator.compute.infrastructure.SimHost
import java.util.ArrayDeque

public class HostFailureTracker(
    private val maxWindowSize: Long = TimeDelta.ofHours(12).toMsLong(),
) {
    private data class Slice(val start: Long, val end: Long, val activeHosts: Int)

    private val failureTimestamps = ArrayDeque<Long>()
    private val slices = ArrayDeque<Slice>()
    private val activeHostIds = HashSet<Int>()
    private var lastUpdate: Long? = null

    public fun recordHostActive(now: Long, host: SimHost) {
        flushSliceUpTo(now)
        activeHostIds.add(host.id)
        lastUpdate = now
        evictExpired(now)
    }

    public fun recordHostFail(now: Long, host: SimHost) {
        flushSliceUpTo(now)
        activeHostIds.remove(host.id)
        failureTimestamps.addLast(now)
        lastUpdate = now
        evictExpired(now)
    }
    
    private fun flushSliceUpTo(now: Long) {
        val prev = lastUpdate ?: return
        if (now > prev && activeHostIds.isNotEmpty()) {
            slices.addLast(Slice(prev, now, activeHostIds.size))
        }
    }

    public fun estimatedMtbf(now: Long, windowSize: Long, priorMtbf: Long): Double {
        flushSliceUpTo(now)
        if (lastUpdate == null || now > lastUpdate!!) {
            lastUpdate = now
        }

        val ws = windowSize.coerceIn(1L, maxWindowSize)
        val cutoff = now - ws

        val failures = failureTimestamps.count { it > cutoff }

        var hostUpTime = 0.0
        for ((start, end, activeHosts) in slices) {
            if (end <= cutoff || start >= now) continue
            val s = maxOf(start, cutoff)
            val e = minOf(end, now)
            if (e > s && activeHosts > 0) {
                hostUpTime += (e - s).toDouble() * activeHosts
            }
        }

        val lambdaPerHost = (failures.toDouble() + 1.0) / maxOf(1.0, hostUpTime + priorMtbf)
        return 1.0 / maxOf(1e-15, lambdaPerHost)
    }

    private fun evictExpired(now: Long) {
        val cutoff = now - maxWindowSize

        while (failureTimestamps.isNotEmpty() && failureTimestamps.first() <= cutoff) {
            failureTimestamps.removeFirst()
        }
        while (slices.isNotEmpty() && slices.first().end <= cutoff) {
            slices.removeFirst()
        }

        if (slices.isNotEmpty() && slices.first().start < cutoff) {
            val head = slices.removeFirst()
            if (head.end > cutoff) {
                slices.addFirst(Slice(cutoff, head.end, head.activeHosts))
            }
        }
    }
}