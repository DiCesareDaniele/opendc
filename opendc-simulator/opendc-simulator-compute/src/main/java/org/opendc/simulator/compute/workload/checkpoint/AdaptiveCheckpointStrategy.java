
package org.opendc.simulator.compute.workload.checkpoint;

public class AdaptiveCheckpointStrategy implements CheckpointStrategy {
    private long priorCheckpointInterval;
    private final long checkpointDuration;

    private boolean firstCheckpoint = true;

    public AdaptiveCheckpointStrategy(long priorCheckpointInterval, long checkpointDuration) {
        this.priorCheckpointInterval = priorCheckpointInterval;
        this.checkpointDuration = checkpointDuration;
    }

    @Override
    public long checkpointDuration() {
        return checkpointDuration;
    }

    @Override
    public long nextCheckpoint(long now) {
        if (firstCheckpoint) {
            firstCheckpoint = false;
            return now + this.priorCheckpointInterval;
        }

        return now + checkpointInterval() + checkpointDuration;
    }

    private long checkpointInterval() {
        // TODO: Daly
        return (long)young();
    }

    private double young() {
        double mtbf = meanTimeBetweenFailures();
        return Math.sqrt(2.0 * mtbf * checkpointDuration);
    }

    private double meanTimeBetweenFailures() {
        return 1.0;
    }
}