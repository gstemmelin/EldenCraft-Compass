package dev.eldenringcompass.core.platform;

/**
 * Loader-independent logging facade used by the core module.
 */
public interface ModLogger {
    void info(String message);
    void warn(String message);
    void error(String message, Throwable throwable);
}
