/*
 * Copyright (c) 2026 AtLarge Research
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package org.opendc.sdk.runner.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.opendc.sdk.model.checkpoint.NoCheckpointSpec
import org.opendc.sdk.model.dsl.gib
import org.opendc.sdk.model.dsl.hours
import org.opendc.sdk.model.dsl.mhz
import org.opendc.sdk.model.dsl.scenario
import org.opendc.sdk.model.dsl.topology
import org.opendc.sdk.model.dsl.watts
import org.opendc.sdk.model.resource.NamedReference
import org.opendc.sdk.model.telemetry.ExportSpec
import org.opendc.sdk.model.topology.LinearPowerModelSpec
import org.opendc.sdk.model.workload.TraceWorkloadSpec
import org.opendc.sdk.runner.OpenDC
import org.opendc.sdk.runner.provision.FileSystemResourceProvisioner
import org.opendc.sdk.runner.telemetry.sink.InMemorySink
import java.nio.file.Path
import java.time.Duration

/**
 * A trace workload without checkpointing should run to completion.
 * Before the fix the missing checkpoint strategy made every VM fail to deploy, so the simulation never finished.
 */
class NoCheckpointRegressionTest {
    @Test
    fun `a trace workload without checkpointing completes`() {
        val datacenter =
            topology {
                datacenter {
                    cluster(name = "C01") {
                        host(count = 10, name = "H01") {
                            cpu(coreCount = 64, coreSpeed = 2000.mhz)
                            memory(size = 1024.gib)
                            cpuPowerModel = LinearPowerModelSpec(maxPower = 200.watts, idlePower = 100.watts)
                        }
                    }
                }
            }

        val report =
            assertTimeoutPreemptively(Duration.ofSeconds(60)) {
                OpenDC.builder()
                    .provisioner(FileSystemResourceProvisioner(root))
                    .sink(InMemorySink())
                    .build()
                    .simulate(
                        scenario {
                            topology(datacenter)
                            workload(
                                TraceWorkloadSpec(
                                    source = NamedReference("workloadTraces/bitbrains-small"),
                                    submissionTime = "2022-02-01T00:00:00",
                                ),
                            )
                            exportModel = ExportSpec(exportInterval = 1.hours, printFrequency = null)
                            checkpointModel = NoCheckpointSpec
                        },
                    )
            }

        val service = requireNotNull(report.runs.single().metrics).service.last()
        assertEquals(service.tasksTotal, service.tasksCompleted) { "all tasks should complete" }
    }

    private companion object {
        val root: Path = Path.of(object {}.javaClass.getResource("/workloadTraces")!!.toURI()).parent
    }
}
