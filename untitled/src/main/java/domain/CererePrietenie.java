package domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a friend request sent from one user to another.
 */
public class CererePrietenie extends Entity<Long> {
    private Utilizator from;
    private Utilizator to;
    private StatusCerere status;
    private LocalDateTime date;

    /**
     * Creates a new friend request with {@link StatusCerere#PENDING} status and the current timestamp.
     *
     * @param from the user sending the friend request
     * @param to   the user receiving the friend request
     */
    public CererePrietenie(Utilizator from, Utilizator to) {
        this(from, to, StatusCerere.PENDING, LocalDateTime.now());
    }

    /**
     * Creates a friend request with all attributes specified.
     *
     * @param from   the user sending the friend request
     * @param to     the user receiving the friend request
     * @param status the current status of the friend request
     * @param date   the timestamp when the request was created or updated
     */
    public CererePrietenie(Utilizator from, Utilizator to, StatusCerere status, LocalDateTime date) {
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /**
     * Returns the sender of the friend request.
     *
     * @return the sender {@link Utilizator}
     */
    public Utilizator getFrom() {
        return from;
    }

    /**
     * Sets the sender of the friend request.
     *
     * @param from the sender {@link Utilizator}
     */
    public void setFrom(Utilizator from) {
        this.from = from;
    }

    /**
     * Returns the recipient of the friend request.
     *
     * @return the recipient {@link Utilizator}
     */
    public Utilizator getTo() {
        return to;
    }

    /**
     * Sets the recipient of the friend request.
     *
     * @param to the recipient {@link Utilizator}
     */
    public void setTo(Utilizator to) {
        this.to = to;
    }

    /**
     * Returns the status of the friend request.
     *
     * @return the {@link StatusCerere}
     */
    public StatusCerere getStatus() {
        return status;
    }

    /**
     * Updates the status of the friend request.
     *
     * @param status the new {@link StatusCerere}
     */
    public void setStatus(StatusCerere status) {
        this.status = status;
    }

    /**
     * Returns the timestamp of the friend request.
     *
     * @return the {@link LocalDateTime}
     */
    public LocalDateTime getDate() {
        return date;
    }

    /**
     * Sets the timestamp of the friend request.
     *
     * @param date the {@link LocalDateTime}
     */
    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CererePrietenie that)) return false;
        return Objects.equals(getId(), that.getId())
                && Objects.equals(from, that.from)
                && Objects.equals(to, that.to)
                && status == that.status
                && Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), from, to, status, date);
    }

    @Override
    public String toString() {
        return "CererePrietenie{" +
                "id=" + getId() +
                ", from=" + from +
                ", to=" + to +
                ", status=" + status +
                ", date=" + date +
                '}';
    }
}