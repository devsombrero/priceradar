package com.github.devsombrero.priceradar.adapter.out.persistence.repository;

import com.github.devsombrero.priceradar.adapter.out.persistence.entity.PriceHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PriceHistoryJpaRepository extends JpaRepository<PriceHistoryEntity, UUID> {

    List<PriceHistoryEntity> findAllByOfferIdOrderByRecordedAtAsc(UUID offerId);
}
