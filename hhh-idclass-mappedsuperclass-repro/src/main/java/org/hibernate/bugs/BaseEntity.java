package org.hibernate.bugs;

import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/**
 * A @MappedSuperclass that declares the single @Id, shared by all entities below.
 */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
