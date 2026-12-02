package repository;

import domain.CererePrietenie;
import domain.Prietenie;
import domain.Utilizator;
import domain.validators.Validator;

import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

/**
 * Simple Factory for creating repository instances based on external configuration
 * using functional mappings instead of switch statements.
 */
public class RepositoryFactory {
    private final Properties properties;
    private final Map<RepositoryType, Function<Validator<Utilizator>, Repository<Long, Utilizator>>> userFactories;
    private final Map<RepositoryType, Function<Validator<Prietenie>, Repository<Long, Prietenie>>> friendshipFactories;
    private final Map<RepositoryType, Function<Validator<CererePrietenie>, Repository<Long, CererePrietenie>>> requestFactories;

    /**
     * Initializes the factory by loading {@code config.properties} and registering repository creators.
     *
     * @throws RepositoryException if the configuration file cannot be found or read
     */
    public RepositoryFactory() {
        properties = new Properties();
        try (InputStream is = RepositoryFactory.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is == null) {
                throw new RepositoryException("Fisierul config.properties nu a fost gasit in resources!");
            }
            properties.load(is);
        } catch (RepositoryException e) {
            throw e;
        } catch (Exception e) {
            throw new RepositoryException("Eroare la incarcarea fisierului de configurare: " + e.getMessage(), e);
        }

        userFactories = new EnumMap<>(RepositoryType.class);
        userFactories.put(RepositoryType.MEMORY, InMemoryRepository::new);
        userFactories.put(RepositoryType.FILE, validator -> {
            String file = getRequiredProperty("users.file");
            return new UtilizatorFileRepository(validator, file);
        });
        userFactories.put(RepositoryType.DATABASE, validator -> {
            String url = getRequiredProperty("db.url");
            String user = getRequiredProperty("db.user");
            String pass = getRequiredProperty("db.password");
            return new UtilizatorDbRepository(validator, url, user, pass);
        });

        friendshipFactories = new EnumMap<>(RepositoryType.class);
        friendshipFactories.put(RepositoryType.MEMORY, InMemoryRepository::new);
        friendshipFactories.put(RepositoryType.FILE, validator -> {
            String file = getRequiredProperty("friendships.file");
            return new PrietenieFileRepository(validator, file);
        });
        friendshipFactories.put(RepositoryType.DATABASE, validator -> {
            String url = getRequiredProperty("db.url");
            String user = getRequiredProperty("db.user");
            String pass = getRequiredProperty("db.password");
            return new PrietenieDbRepository(validator, url, user, pass);
        });

        requestFactories = new EnumMap<>(RepositoryType.class);
        requestFactories.put(RepositoryType.MEMORY, InMemoryRepository::new);
        requestFactories.put(RepositoryType.DATABASE, validator -> {
            String url = getRequiredProperty("db.url");
            String user = getRequiredProperty("db.user");
            String pass = getRequiredProperty("db.password");
            return new CererePrietenieDbRepository(validator, url, user, pass);
        });
    }

    /**
     * Reads the configured {@link RepositoryType} from {@code config.properties}.
     *
     * @return the configured {@link RepositoryType}
     * @throws RepositoryException if the property is missing or invalid
     */
    public RepositoryType getRepositoryType() {
        String typeStr = getRequiredProperty("repository.type");
        try {
            return RepositoryType.valueOf(typeStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("Tip de repository invalid in configurare: " + typeStr, e);
        }
    }

    /**
     * Reads the configured page size from {@code config.properties} (defaults to 5 if omitted).
     *
     * @return a positive integer representing the number of items per page
     * @throws RepositoryException if the configured value is not a positive integer
     */
    public int getPageSize() {
        String value = properties.getProperty("page.size");
        if (value == null || value.isBlank()) {
            return 5;
        }
        try {
            int size = Integer.parseInt(value.trim());
            if (size <= 0) {
                throw new RepositoryException("Proprietatea page.size trebuie sa fie un numar pozitiv!");
            }
            return size;
        } catch (NumberFormatException e) {
            throw new RepositoryException("Valoare invalida pentru page.size: " + value, e);
        }
    }

    /**
     * Creates a repository for {@link Utilizator} entities according to the configured storage type.
     *
     * @param validator the validator for user entities
     * @return a configured {@link Repository} for users
     */
    public Repository<Long, Utilizator> createUtilizatorRepository(Validator<Utilizator> validator) {
        RepositoryType type = getRepositoryType();
        Function<Validator<Utilizator>, Repository<Long, Utilizator>> creator = userFactories.get(type);
        if (creator == null) {
            throw new RepositoryException("Tip repository nesuportat pentru utilizatori: " + type);
        }
        return creator.apply(validator);
    }

    /**
     * Creates a repository for {@link Prietenie} entities according to the configured storage type.
     *
     * @param validator the validator for friendship entities
     * @return a configured {@link Repository} for friendships
     */
    public Repository<Long, Prietenie> createPrietenieRepository(Validator<Prietenie> validator) {
        RepositoryType type = getRepositoryType();
        Function<Validator<Prietenie>, Repository<Long, Prietenie>> creator = friendshipFactories.get(type);
        if (creator == null) {
            throw new RepositoryException("Tip repository nesuportat pentru prietenii: " + type);
        }
        return creator.apply(validator);
    }

    /**
     * Creates a repository for {@link CererePrietenie} entities according to the configured storage type.
     *
     * @param validator the validator for friend request entities
     * @return a configured {@link Repository} for friend requests
     */
    public Repository<Long, CererePrietenie> createCererePrietenieRepository(Validator<CererePrietenie> validator) {
        RepositoryType type = getRepositoryType();
        Function<Validator<CererePrietenie>, Repository<Long, CererePrietenie>> creator = requestFactories.get(type);
        if (creator == null) {
            throw new RepositoryException("Tip repository nesuportat pentru cereri de prietenie: " + type);
        }
        return creator.apply(validator);
    }

    private String getRequiredProperty(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new RepositoryException("Proprietatea obligatorie '" + key + "' lipseste din config.properties!");
        }
        return value.trim();
    }
}