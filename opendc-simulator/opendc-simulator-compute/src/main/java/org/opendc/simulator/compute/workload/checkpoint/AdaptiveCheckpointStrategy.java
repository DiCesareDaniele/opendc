
package org.opendc.simulator.compute.workload.checkpoint;

import org.opendc.simulator.compute.service.HostFailureTracker;

public class AdaptiveCheckpointStrategy implements CheckpointStrategy {

    public enum AdaptiveModel {
        YOUNG,
        DALY
    }

    private final AdaptiveModel model;
    private final long checkpointDuration;

    private final long windowSize = 12 * 60 * 60 * 1000;
    private final long priorMtbf = 1 * 60 * 60 * 1000;
    private final long minInterval = 60 * 1000;
    private final long maxInterval = 6 * 60 * 60 * 1000;

    private boolean firstCheckpoint = true;

    private final HostFailureTracker failureTracker;

    public AdaptiveCheckpointStrategy(
        AdaptiveModel model,
        long checkpointDuration,
        HostFailureTracker failureTracker
    ) {
        this.model = model;
        this.checkpointDuration = checkpointDuration;
        this.failureTracker = failureTracker;
    }

    @Override
    public long checkpointDuration() {
        return checkpointDuration;
    }

    @Override
    public long nextCheckpoint(long now) {
        long interval = checkpointInterval(now);

        if (firstCheckpoint) {
            firstCheckpoint = false;
            return now + interval;
        }

        return now + interval + checkpointDuration;
    }

    @Override
    public CheckpointStrategy copy() {
        return new AdaptiveCheckpointStrategy(model, checkpointDuration, failureTracker);
    }

    private long checkpointInterval(long now) {
        return switch (model) {
            case AdaptiveModel.YOUNG -> (long)young(now);
            case AdaptiveModel.DALY -> (long)daly(now);
        };
    }

    private double young(long now) {
        double mtbf = estimatedMtbf(now);
        double delta = checkpointDuration;
        double interval = Math.sqrt(2.0 * mtbf * delta);
        return Math.min(maxInterval, Math.max(minInterval, interval));
    }

    private double daly(long now) {
        double mtbf = estimatedMtbf(now);
        double delta = checkpointDuration;
        double interval = Math.sqrt(2.0 * mtbf * delta) - delta;
        return Math.min(maxInterval, Math.max(minInterval, interval));
    }

    private double estimatedMtbf(long now) {
        double hostMtbf = failureTracker.estimatedMtbf(now, windowSize, priorMtbf);
        // TODO: divide by number of hosts using this task (how can we get this value)
        return hostMtbf;
    }
}
