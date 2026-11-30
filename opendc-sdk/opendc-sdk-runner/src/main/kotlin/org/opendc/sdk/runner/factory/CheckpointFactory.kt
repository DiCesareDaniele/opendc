import org.opendc.sdk.model.checkpoint.AdaptiveCheckpointSpec
import org.opendc.sdk.model.checkpoint.CheckpointModelSpec
import org.opendc.sdk.model.checkpoint.NoCheckpointSpec
import org.opendc.sdk.model.checkpoint.StaticCheckpointSpec
import org.opendc.simulator.compute.workload.checkpoint.AdaptiveCheckpointStrategy
import org.opendc.simulator.compute.workload.checkpoint.CheckpointStrategy
import org.opendc.simulator.compute.workload.checkpoint.StaticCheckpointStrategy

internal fun CheckpointModelSpec.toStrategy(): CheckpointStrategy? =
    when (this) {
        is NoCheckpointSpec -> null
        is StaticCheckpointSpec -> {
            StaticCheckpointStrategy(interval.toMsLong(), duration.toMsLong(), intervalScaling)
        }
        is AdaptiveCheckpointSpec -> {
            AdaptiveCheckpointStrategy(10, duration.toMsLong())
        }
    }