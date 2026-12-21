package com.github.devsombrero.priceradar.adapter.out.persistence.repository;

import com.github.devsombrero.priceradar.adapter.out.persistence.entity.OfferEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OfferJpaRepository extends JpaRepository<OfferEntity, UUID> {

    List<OfferEntity> findAllByCanonicalUrlIn(Collection<String> canonicalUrls);

    Optional<OfferEntity> findFirstByProductIdOrderByLastCheckedAtDesc(UUID productId);
}
