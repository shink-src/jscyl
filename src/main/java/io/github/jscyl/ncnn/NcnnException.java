package io.github.jscyl.ncnn;

/**
 * Unchecked exception thrown when a native ncnn operation fails.
 */
public class NcnnException extends RuntimeException {

    public NcnnException(String message) {
        super(message);
    }

    public NcnnException(String message, Throwable cause) {
        super(message, cause);
    }
}
