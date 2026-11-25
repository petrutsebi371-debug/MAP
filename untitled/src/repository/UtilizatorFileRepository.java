package repository;

import domain.Utilizator;
import domain.validators.Validator;

/**
 * File-based repository for {@link Utilizator} entities.
 */
public class UtilizatorFileRepository extends AbstractFileRepository<Long, Utilizator> {

    /**
     * Constructs a file repository for users.
     *
     * @param validator the validator used to validate user entities
     * @param fileName  the path to the backing file
     */
    public UtilizatorFileRepository(Validator<Utilizator> validator, String fileName) {
        super(validator, fileName);
    }

    @Override
    public Utilizator extractEntity(String line) {
        String[] parts = line.split(";");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Linie invalida in fisierul de utilizatori: " + line);
        }
        Long id = Long.parseLong(parts[0].trim());
        String firstName = parts[1].trim();
        String lastName = parts[2].trim();
        Utilizator user = new Utilizator(firstName, lastName);
        user.setId(id);
        return user;
    }

    @Override
    public String createEntityAsString(Utilizator entity) {
        return entity.getId() + ";" + entity.getFirstName() + ";" + entity.getLastName();
    }
}