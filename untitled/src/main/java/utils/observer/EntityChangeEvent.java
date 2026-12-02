package utils.observer;

/**
 * Event emitted when an entity is added, updated, or deleted.
 *
 * @param <E> the type of the modified entity
 */
public class EntityChangeEvent<E> implements Event {
    private final ChangeEventType type;
    private final E data;
    private final E oldData;

    /**
     * Creates a change event with the new entity state.
     *
     * @param type the type of change
     * @param data the current entity data
     */
    public EntityChangeEvent(ChangeEventType type, E data) {
        this(type, data, null);
    }

    /**
     * Creates a change event with both new and previous entity states.
     *
     * @param type    the type of change
     * @param data    the current entity data
     * @param oldData the previous entity data before modification
     */
    public EntityChangeEvent(ChangeEventType type, E data, E oldData) {
        this.type = type;
        this.data = data;
        this.oldData = oldData;
    }

    /**
     * Returns the type of change event.
     *
     * @return the {@link ChangeEventType}
     */
    public ChangeEventType getType() {
        return type;
    }

    /**
     * Returns the current entity associated with the event.
     *
     * @return the entity data
     */
    public E getData() {
        return data;
    }

    /**
     * Returns the previous entity state, if available.
     *
     * @return the old entity data, or {@code null}
     */
    public E getOldData() {
        return oldData;
    }
}