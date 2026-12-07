package com.ledgerflow.common;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@MappedSuperclass
public class VersionedEntity extends Auditable {

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

}
