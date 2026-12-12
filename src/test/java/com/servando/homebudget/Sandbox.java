package com.servando.homebudget;

import java.util.Set;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Where the tests' services come from. Normally Testcontainers starts them. depbot
 * (home-server/tools/depbot) runs the tests in a container that has no Docker, so it starts the
 * services beside the tests and passes their addresses in {@code TEST_MONGODB_URI}; then those are used, and the
 * MongoDB is emptied each time a test context asks for it, as a new container would start empty.
 */
public final class Sandbox {

    private static final String EXTERNAL_MONGODB = System.getenv("TEST_MONGODB_URI");

    private static final Set<String> SYSTEM_DATABASES = Set.of("admin", "config", "local");

    private static MongoDBContainer container;

    private Sandbox() {
    }

    /**
     * A connection string to an empty MongoDB, for one test class: call it once, from the class's
     * {@code @DynamicPropertySource}. Without {@code TEST_MONGODB_URI}, each class gets a new
     * container, as it did with {@code @Container}.
     */
    public static synchronized String freshMongo() {
        if (EXTERNAL_MONGODB != null && !EXTERNAL_MONGODB.isBlank()) {
            try (MongoClient client = MongoClients.create(EXTERNAL_MONGODB)) {
                for (String name : client.listDatabaseNames()) {
                    if (!SYSTEM_DATABASES.contains(name)) {
                        client.getDatabase(name).drop();
                    }
                }
            }
            return EXTERNAL_MONGODB;
        }
        // Test classes run one after another, so the previous class's container can go.
        if (container != null) {
            container.stop();
        }
        container = new MongoDBContainer("mongo:8.0");
        container.start();
        return container.getConnectionString();
    }

}
