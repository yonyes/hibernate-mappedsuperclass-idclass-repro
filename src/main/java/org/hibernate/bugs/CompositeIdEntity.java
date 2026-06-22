package org.hibernate.bugs;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * An entity that uses a composite key via @IdClass. It also extends BaseEntity, so its
 * composite key is made of:
 *   - "id"      inherited from the BaseEntity @MappedSuperclass
 *   - "otherId" declared here
 *
 * This entity shares the same @MappedSuperclass (BaseEntity) with SingleIdEntity.
 */
@Entity
@Table(name = "composite_id_entity")
@IdClass(CompositeIdEntity.CompositePk.class)
public class CompositeIdEntity extends BaseEntity {

    @Id
    private Long otherId;

    public Long getOtherId() {
        return otherId;
    }

    public void setOtherId(Long otherId) {
        this.otherId = otherId;
    }

    /**
     * The @IdClass. Field names/types match the @Id members of the entity:
     *   - id      (inherited from BaseEntity)
     *   - otherId (declared in CompositeIdEntity)
     */
    public static class CompositePk implements java.io.Serializable {
        private Long id;
        private Long otherId;

        public CompositePk() {
        }

        public CompositePk(Long id, Long otherId) {
            this.id = id;
            this.otherId = otherId;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public Long getOtherId() {
            return otherId;
        }

        public void setOtherId(Long otherId) {
            this.otherId = otherId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof CompositePk)) {
                return false;
            }
            CompositePk that = (CompositePk) o;
            return java.util.Objects.equals(id, that.id)
                    && java.util.Objects.equals(otherId, that.otherId);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(id, otherId);
        }
    }
}
