package com.mounir.learn.qverse.testng;

import com.mounir.learn.qverse.config.ConfigManager;
import com.mounir.learn.qverse.core.logging.QVerseLogger;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

import java.net.ConnectException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Retries only clearly transient infrastructure/network failures.
 * Assertion and business failures are never retried, so defects remain visible.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final QVerseLogger LOG = QVerseLogger.getLogger(RetryAnalyzer.class);
    private final AtomicInteger attempts = new AtomicInteger();

    @Override
    public boolean retry(ITestResult result) {
        int max = ConfigManager.config().testRetryCount();
        Throwable failure = result.getThrowable();
        if (max <= 0 || !isTransientInfrastructureFailure(failure)) {
            return false;
        }

        int attempt = attempts.incrementAndGet();
        if (attempt <= max) {
            LOG.warn("Retrying transient infrastructure failure in {} (attempt {}/{})",
                    result.getName(), attempt, max);
            return true;
        }
        return false;
    }

    private static boolean isTransientInfrastructureFailure(Throwable failure) {
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable current = failure; current != null && seen.add(current); current = current.getCause()) {
            if (current instanceof ConnectException
                    || current instanceof SocketException
                    || current instanceof SocketTimeoutException) {
                return true;
            }
            String type = current.getClass().getSimpleName();
            if ("UnreachableBrowserException".equals(type)
                    || "NoSuchSessionException".equals(type)
                    || "SessionNotCreatedException".equals(type)
                    || "ConnectionFailedException".equals(type)) {
                return true;
            }
        }
        return false;
    }
}
