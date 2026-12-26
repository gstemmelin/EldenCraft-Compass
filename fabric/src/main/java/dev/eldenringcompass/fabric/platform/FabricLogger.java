package dev.eldenringcompass.fabric.platform;

import dev.eldenringcompass.core.platform.ModLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FabricLogger implements ModLogger {
    private final Logger delegate;

    public FabricLogger(String name) {
        this.delegate = LoggerFactory.getLogger(name);
    }

    @Override
    public void info(String message) {
        delegate.info(message);
    }

    @Override
    public void warn(String message) {
        delegate.warn(message);
    }

    @Override
    public void error(String message, Throwable throwable) {
        delegate.error(message, throwable);
    }
}
