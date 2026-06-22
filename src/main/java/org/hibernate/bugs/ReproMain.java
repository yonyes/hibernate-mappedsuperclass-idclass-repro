package org.hibernate.bugs;

import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.SingularAttribute;
import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

import java.util.Map;

/**
 * Shows that the metamodel for a single-@Id entity (SingleIdEntity) becomes inconsistent
 * when an @IdClass entity (CompositeIdEntity) that shares the same @MappedSuperclass is
 * also part of the same persistence unit.
 *
 * For SingleIdEntity we look at its "id" attribute and ask Hibernate two questions:
 *   1) entityType.hasSingleIdAttribute()  -> should be true (it has exactly one @Id)
 *   2) idAttribute.isId()                 -> should be true (that one attribute IS the id)
 *
 * When SingleIdEntity is mapped alone, both are true (correct).
 * When CompositeIdEntity is added to the same persistence unit, isId() flips to FALSE
 * while hasSingleIdAttribute() stays TRUE (an internal contradiction), or, on some
 * versions, the metamodel fails to build at all.
 *
 * Exit code 1 means the bug was reproduced (this is the expected result for this repro).
 */
public class ReproMain {

    /** The outcome of inspecting SingleIdEntity's identifier metamodel. */
    public enum Outcome {
        /** hasSingleIdAttribute() == true AND id.isId() == true (correct). */
        ID_DETECTED,
        /** hasSingleIdAttribute() == true BUT id.isId() == false (the contradiction). */
        ID_NOT_DETECTED,
        /** The metamodel could not be built at all (boot/wrap-up failure). */
        BOOT_EXCEPTION
    }

    /** Machine-readable result of one inspection. */
    public static final class Result {
        public final Outcome outcome;
        public final boolean hasSingleIdAttribute;
        public final boolean isId;
        public final Throwable bootError;

        private Result(Outcome outcome, boolean hasSingleIdAttribute, boolean isId, Throwable bootError) {
            this.outcome = outcome;
            this.hasSingleIdAttribute = hasSingleIdAttribute;
            this.isId = isId;
            this.bootError = bootError;
        }
    }

    public static void main(String[] args) {
        System.out.println("Hibernate version: " + org.hibernate.Version.getVersionString());
        System.out.println();

        Result alone = inspect(SingleIdEntity.class);
        print("CASE A: only SingleIdEntity", "caseA", alone);

        Result together = inspect(SingleIdEntity.class, CompositeIdEntity.class);
        print("CASE B: SingleIdEntity + CompositeIdEntity (@IdClass sibling)", "caseB", together);

        System.out.println("=====================================================");
        boolean aloneOk = alone.outcome == Outcome.ID_DETECTED;
        boolean togetherOk = together.outcome == Outcome.ID_DETECTED;

        if (aloneOk && !togetherOk) {
            System.out.println("BUG REPRODUCED: SingleIdEntity's id is detected correctly when alone,");
            System.out.println("but is NOT detected as the id once the @IdClass sibling is present.");
            System.out.println("(Exit code 1 is expected for this repro.)");
            System.exit(1);
        } else if (aloneOk) {
            System.out.println("No bug: SingleIdEntity's id is detected correctly in both cases.");
            System.exit(0);
        } else {
            System.out.println("Unexpected: SingleIdEntity's id was not detected even when mapped alone.");
            System.exit(2);
        }
    }

    /**
     * Builds a SessionFactory from the given annotated classes and inspects how Hibernate
     * describes SingleIdEntity's identifier. Never throws: a boot failure is reported as
     * {@link Outcome#BOOT_EXCEPTION}.
     */
    public static Result inspect(Class<?>... annotatedClasses) {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySettings(Map.of(
                        "hibernate.connection.driver_class", "org.h2.Driver",
                        "hibernate.connection.url", "jdbc:h2:mem:repro;DB_CLOSE_DELAY=-1",
                        "hibernate.connection.username", "sa",
                        "hibernate.connection.password", "",
                        "hibernate.hbm2ddl.auto", "none",
                        "hibernate.show_sql", "false"
                ))
                .build();

        try {
            MetadataSources sources = new MetadataSources(registry);
            for (Class<?> c : annotatedClasses) {
                sources.addAnnotatedClass(c);
            }
            Metadata metadata = sources.buildMetadata();
            try (SessionFactory sf = metadata.buildSessionFactory()) {
                EntityType<SingleIdEntity> entityType = sf.getMetamodel().entity(SingleIdEntity.class);
                SingularAttribute<? super SingleIdEntity, ?> idAttr =
                        entityType.getSingularAttribute("id", Long.class);

                boolean hasSingleId = entityType.hasSingleIdAttribute();
                boolean isId = idAttr.isId();
                Outcome outcome = (hasSingleId && isId) ? Outcome.ID_DETECTED : Outcome.ID_NOT_DETECTED;
                return new Result(outcome, hasSingleId, isId, null);
            }
        } catch (Throwable t) {
            return new Result(Outcome.BOOT_EXCEPTION, false, false, t);
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }

    private static void print(String label, String key, Result result) {
        System.out.println(label);
        if (result.outcome == Outcome.BOOT_EXCEPTION) {
            Throwable t = result.bootError;
            System.out.println("  metamodel build FAILED: " + t.getClass().getName() + ": " + t.getMessage());
            System.out.println("RESULT " + key + "=" + result.outcome
                    + " error=" + t.getClass().getName());
        } else {
            System.out.println("  SingleIdEntity.hasSingleIdAttribute() = " + result.hasSingleIdAttribute);
            System.out.println("  SingleIdEntity.id.isId()              = " + result.isId);
            System.out.println("RESULT " + key + "=" + result.outcome
                    + " hasSingleIdAttribute=" + result.hasSingleIdAttribute
                    + " isId=" + result.isId);
        }
        System.out.println();
    }
}
