package com.mounir.learn.qverse.examples.unit;

import com.mounir.learn.qverse.reporting.ExecutionDashboard;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;

/** Verifies that parallel suite reports remain isolated on disk. */
public class ExecutionDashboardIsolationTest {

    @Test(groups = "smoke")
    public void eachSuiteMustPublishOnlyItsOwnRecords() throws Exception {
        String suffix = Long.toHexString(System.nanoTime());
        String suiteA = "Dashboard-A-" + suffix;
        String suiteB = "Dashboard-B-" + suffix;
        Path root = Path.of("target", "qverse-dashboard");

        ExecutionDashboard.startSuite(suiteA);
        ExecutionDashboard.startSuite(suiteB);
        ExecutionDashboard.record(suiteA, "OnlyInA.test", "PASSED", 12, null);
        ExecutionDashboard.record(suiteB, "OnlyInB.test", "FAILED", 24, "SIMULATED");

        ExecutionDashboard.publish(suiteA);
        ExecutionDashboard.publish(suiteB);

        Path reportA = root.resolve(suiteA.toLowerCase()).resolve("summary.json");
        Path reportB = root.resolve(suiteB.toLowerCase()).resolve("summary.json");
        Assert.assertTrue(Files.exists(reportA), "Suite A summary should be created.");
        Assert.assertTrue(Files.exists(reportB), "Suite B summary should be created.");

        String jsonA = Files.readString(reportA);
        String jsonB = Files.readString(reportB);
        Assert.assertTrue(jsonA.contains("OnlyInA.test"));
        Assert.assertFalse(jsonA.contains("OnlyInB.test"), "Suite A must not contain Suite B records.");
        Assert.assertTrue(jsonB.contains("OnlyInB.test"));
        Assert.assertFalse(jsonB.contains("OnlyInA.test"), "Suite B must not contain Suite A records.");
    }
}
