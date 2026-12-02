package utils.observer;

/**
 * Subject interface allowing observers to subscribe to and receive change notifications.
 *
 * @param <E> the type of {@link Event} emitted by this observable
 */
public interface Observable<E extends Event> {
    /**
     * Registers a new observer.
     *
     * @param observer the observer to add
     */
    void addObserver(Observer<E> observer);

    /**
     * Unregisters an existing observer.
     *
     * @param observer the observer to remove
     */
    void removeObserver(Observer<E> observer);

    /**
     * Notifies all registered observers of an event.
     *
     * @param event the event to broadcast
     */
    void notifyObservers(E event);
}