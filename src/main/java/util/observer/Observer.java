package util.observer;

/**
 * Object that wants to be told when an {@link Observable} changes.
 */
@FunctionalInterface
public interface Observer {
    /**
     * Called after the observed data has changed.
     */
    void update();
}
