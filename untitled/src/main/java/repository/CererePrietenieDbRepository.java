package repository;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.Utilizator;
import domain.validators.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC-based repository for {@link CererePrietenie} entities backed by a PostgreSQL database.
 */
public class CererePrietenieDbRepository implements Repository<Long, CererePrietenie> {
    private final Validator<CererePrietenie> validator;
    private final String url;
    private final String username;
    private final String password;

    /**
     * Constructs a JDBC repository for friend requests.
     *
     * @param validator the validator for friend request entities
     * @param url       the JDBC database URL
     * @param username  the database username
     * @param password  the database password
     */
    public CererePrietenieDbRepository(Validator<CererePrietenie> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    private RepositoryException wrapSqlException(String context, SQLException e) {
        return new RepositoryException(context + ": " + e.getMessage(), e);
    }

    private CererePrietenie extractEntity(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        StatusCerere status = StatusCerere.valueOf(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("date");
        LocalDateTime date = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

        Utilizator from = new Utilizator(rs.getString("from_first_name"), rs.getString("from_last_name"));
        from.setId(rs.getLong("from_id"));

        Utilizator to = new Utilizator(rs.getString("to_first_name"), rs.getString("to_last_name"));
        to.setId(rs.getLong("to_id"));

        CererePrietenie request = new CererePrietenie(from, to, status, date);
        request.setId(id);
        return request;
    }

    @Override
    public CererePrietenie findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul nu poate fi null!");
        }
        String sql = """
                SELECT fr.id, fr.status, fr.date,
                       u1.id AS from_id, u1.first_name AS from_first_name, u1.last_name AS from_last_name,
                       u2.id AS to_id, u2.first_name AS to_first_name, u2.last_name AS to_last_name
                FROM friend_requests fr
                JOIN users u1 ON fr.from_id = u1.id
                JOIN users u2 ON fr.to_id = u2.id
                WHERE fr.id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractEntity(rs) : null;
            }
        } catch (SQLException e) {
            throw wrapSqlException("Eroare la cautarea cererii de prietenie", e);
        }
    }

    @Override
    public Iterable<CererePrietenie> findAll() {
        List<CererePrietenie> requests = new ArrayList<>();
        String sql = """
                SELECT fr.id, fr.status, fr.date,
                       u1.id AS from_id, u1.first_name AS from_first_name, u1.last_name AS from_last_name,
                       u2.id AS to_id, u2.first_name AS to_first_name, u2.last_name AS to_last_name
                FROM friend_requests fr
                JOIN users u1 ON fr.from_id = u1.id
                JOIN users u2 ON fr.to_id = u2.id
                ORDER BY fr.date DESC, fr.id DESC
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                requests.add(extractEntity(rs));
            }
            return requests;
        } catch (SQLException e) {
            throw wrapSqlException("Eroare la incarcarea cererilor de prietenie", e);
        }
    }

    @Override
    public CererePrietenie save(CererePrietenie entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null!");
        }
        validator.validate(entity);

        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, entity.getFrom().getId());
            ps.setLong(2, entity.getTo().getId());
            ps.setString(3, entity.getStatus().name());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    entity.setId(keys.getLong(1));
                }
            }
            return null;
        } catch (SQLException e) {
            throw wrapSqlException("Eroare la salvarea cererii de prietenie", e);
        }
    }

    @Override
    public CererePrietenie delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul nu poate fi null!");
        }
        CererePrietenie existing = findOne(id);
        if (existing == null) {
            return null;
        }
        String sql = "DELETE FROM friend_requests WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
            return existing;
        } catch (SQLException e) {
            throw wrapSqlException("Eroare la stergerea cererii de prietenie", e);
        }
    }

    @Override
    public CererePrietenie update(CererePrietenie entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null!");
        }
        validator.validate(entity);
        if (entity.getId() == null) {
            throw new IllegalArgumentException("ID-ul cererii nu poate fi null la actualizare!");
        }

        String sql = "UPDATE friend_requests SET status = ?, date = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, entity.getStatus().name());
            ps.setTimestamp(2, Timestamp.valueOf(entity.getDate()));
            ps.setLong(3, entity.getId());
            int affectedRows = ps.executeUpdate();
            return affectedRows == 0 ? entity : null;
        } catch (SQLException e) {
            throw wrapSqlException("Eroare la actualizarea cererii de prietenie", e);
        }
    }
}