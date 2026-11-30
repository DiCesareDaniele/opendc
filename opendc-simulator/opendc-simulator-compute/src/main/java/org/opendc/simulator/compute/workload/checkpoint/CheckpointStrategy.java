
package org.opendc.simulator.compute.workload.checkpoint;

public interface CheckpointStrategy {
    // Assumes the checkpointDuration is static
    // We might want to change this property but it would require a lot of refactor in TraceWorkloadNode
    long checkpointDuration();

    long nextCheckpoint(long now);

    /**
     * Return a copy of this strategy in its initial state.
     * A strategy keeps state (first checkpoint, scaled interval), while one instance is shared by all tasks of a workload.
     * Every CheckpointNode should thus work on its own copy.
     */
    CheckpointStrategy fresh();
}