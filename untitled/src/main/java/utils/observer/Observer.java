package utils.observer;

/**
 * Listener notified whenever an observed subject emits an event.
 *
 * @param <E> the type of {@link Event} handled by this observer
 */
public interface Observer<E extends Event> {
    /**
     * Invoked when an observed subject notifies its listeners of a change.
     *
     * @param event the emitted event
     */
    void update(E event);
}