package com.github.devsombrero.priceradar.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import lombok.Getter;
import org.springframework.data.domain.Persistable;

import java.util.UUID;

/**
 * Entity whose UUID is assigned by the application. Implements
 * {@link Persistable} so saving a new entity inserts it directly
 * instead of selecting it first.
 */
@MappedSuperclass
public abstract class UuidBaseEntity implements Persistable<UUID> {

    @Id
    @Getter
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Transient
    private boolean newEntity = true;

    protected UuidBaseEntity() {
    }

    protected UuidBaseEntity(UUID id) {
        this.id = id;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.newEntity = false;
    }
}
