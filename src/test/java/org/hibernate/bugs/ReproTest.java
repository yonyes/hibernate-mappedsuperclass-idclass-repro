package org.hibernate.bugs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Demonstrates the bug as a failing test.
 *
 * On a FIXED Hibernate version this test PASSES.
 * On an AFFECTED Hibernate version this test FAILS, because SingleIdEntity's inherited
 * single @Id is no longer detected (or the metamodel fails to build) once an @IdClass
 * sibling shares the same @MappedSuperclass.
 */
class ReproTest {

    @Test
    void singleIdEntityIsDetectedWhenMappedAlone() {
        ReproMain.Result alone = ReproMain.inspect(SingleIdEntity.class);
        assertEquals(
                ReproMain.Outcome.ID_DETECTED,
                alone.outcome,
                "Sanity check: SingleIdEntity's inherited @Id must be detected when mapped alone");
    }

    @Test
    void singleIdEntityKeepsItsIdWhenIdClassSiblingIsPresent() {
        ReproMain.Result together = ReproMain.inspect(SingleIdEntity.class, CompositeIdEntity.class);
        assertEquals(
                ReproMain.Outcome.ID_DETECTED,
                together.outcome,
                "SingleIdEntity must keep its inherited single @Id even when an @IdClass entity "
                        + "shares the same @MappedSuperclass in the same persistence unit. "
                        + "Actual outcome: " + together.outcome
                        + " (hasSingleIdAttribute=" + together.hasSingleIdAttribute
                        + ", isId=" + together.isId + ")");
    }
}
