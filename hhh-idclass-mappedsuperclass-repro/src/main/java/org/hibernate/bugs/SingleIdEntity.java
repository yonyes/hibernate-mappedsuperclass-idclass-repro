package org.hibernate.bugs;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * A normal entity. Its only @Id is the one inherited from BaseEntity.
 */
@Entity
@Table(name = "single_id_entity")
public class SingleIdEntity extends BaseEntity {

    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
