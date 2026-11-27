package netpulse.util;

/**
 * Custom Exception for network speed test errors.
 */
public class SpeedTestException extends Exception {

    public SpeedTestException(String message) {
        super(message);
    }

    public SpeedTestException(String message, Throwable cause) {
        super(message, cause);
    }
}
