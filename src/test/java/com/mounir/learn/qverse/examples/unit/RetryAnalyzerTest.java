package com.mounir.learn.qverse.examples.unit;

import com.mounir.learn.qverse.config.ConfigManager;
import com.mounir.learn.qverse.testng.RetryAnalyzer;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.ITestResult;

import java.lang.reflect.Proxy;
import java.net.SocketTimeoutException;

/**
 * Focused regression coverage for QVerse's test-level retry policy.
 * These tests do not perform network or browser I/O.
 */
public class RetryAnalyzerTest {

    @Test(groups = "smoke")
    public void assertionFailureMustNotBeRetried() {
        RetryAnalyzer analyzer = new RetryAnalyzer();
        ITestResult result = resultFor(new AssertionError("Business assertion failed"));

        Assert.assertFalse(analyzer.retry(result),
                "Assertion failures must remain visible and must not be retried.");
    }

    @Test(groups = "smoke")
    public void transientNetworkFailureCanBeRetriedOnlyUpToConfiguredLimit() {
        int maxRetries = ConfigManager.config().testRetryCount();
        Assert.assertTrue(maxRetries > 0,
                "This regression test requires test.retry.count to be greater than zero.");

        RetryAnalyzer analyzer = new RetryAnalyzer();
        ITestResult result = resultFor(new SocketTimeoutException("Simulated transient timeout"));

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            Assert.assertTrue(analyzer.retry(result),
                    "Expected retry " + attempt + " of " + maxRetries + " for a transient timeout.");
        }

        Assert.assertFalse(analyzer.retry(result),
                "The analyzer must stop retrying after the configured retry limit.");
    }

    private static ITestResult resultFor(Throwable failure) {
        return (ITestResult) Proxy.newProxyInstance(
                ITestResult.class.getClassLoader(),
                new Class<?>[]{ITestResult.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getThrowable" -> failure;
                    case "getName" -> "retryAnalyzerRegressionTest";
                    case "toString" -> "RetryAnalyzerTestResult";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == char.class) return '\\0';
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        return null;
    }
}
