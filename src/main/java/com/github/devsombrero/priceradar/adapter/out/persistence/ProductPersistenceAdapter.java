package com.github.devsombrero.priceradar.adapter.out.persistence;

import com.github.devsombrero.priceradar.adapter.out.persistence.entity.OfferEntity;
import com.github.devsombrero.priceradar.adapter.out.persistence.entity.PriceHistoryEntity;
import com.github.devsombrero.priceradar.adapter.out.persistence.entity.ProductEntity;
import com.github.devsombrero.priceradar.adapter.out.persistence.mapper.ProductPersistenceMapper;
import com.github.devsombrero.priceradar.adapter.out.persistence.repository.OfferJpaRepository;
import com.github.devsombrero.priceradar.adapter.out.persistence.repository.PriceHistoryJpaRepository;
import com.github.devsombrero.priceradar.adapter.out.persistence.repository.ProductJpaRepository;
import com.github.devsombrero.priceradar.adapter.out.support.WebUrls;
import com.github.devsombrero.priceradar.application.port.out.ProductPersistenceOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Stores search results in PostgreSQL (Supabase).
 * Offers are matched by canonical page URL: a known page keeps its product
 * and offer ids, gets its data refreshed and, when the price changed, a new
 * price history entry. A new page creates product, offer and its first
 * price history entry. Everything for one search is saved in one transaction.
 * When the database is unavailable the search still works: the results are
 * returned unsaved and the failure is logged.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductPersistenceAdapter implements ProductPersistenceOutputPort {

    private final ProductJpaRepository productRepository;
    private final OfferJpaRepository offerRepository;
    private final PriceHistoryJpaRepository priceHistoryRepository;
    private final ProductPersistenceMapper mapper;
    private final TransactionTemplate transactionTemplate;

    @Override
    public List<ProductSearchResult> saveAll(List<ProductSearchResult> results) {

        if (results == null || results.isEmpty()) {
            return List.of();
        }

        try {
            return transactionTemplate.execute(status -> upsert(results));
        } catch (DataAccessException | TransactionException exception) {
            LOGGER.warn("Could not save {} search results: {}", results.size(), exception.getMessage());
            return List.copyOf(results);
        }
    }

    @Override
    public Optional<ProductSearchResult> findByProductId(UUID productId) {

        if (productId == null) {
            return Optional.empty();
        }

        try {
            return productRepository.findById(productId)
                    .flatMap(product -> offerRepository
                            .findFirstByProductIdOrderByLastCheckedAtDesc(productId)
                            .map(offer -> mapper.toDomain(product, offer)));
        } catch (DataAccessException exception) {
            LOGGER.warn("Could not load product {}: {}", productId, exception.getMessage());
            return Optional.empty();
        }
    }

    private List<ProductSearchResult> upsert(List<ProductSearchResult> results) {

        Map<String, ProductSearchResult> byCanonicalUrl = new LinkedHashMap<>();
        results.forEach(result -> byCanonicalUrl.putIfAbsent(
                WebUrls.canonicalKey(result.offer().getProductUrl()), result));

        Map<String, OfferEntity> storedOffers = offerRepository
                .findAllByCanonicalUrlIn(byCanonicalUrl.keySet())
                .stream()
                .collect(Collectors.toMap(OfferEntity::getCanonicalUrl, Function.identity()));

        Map<UUID, ProductEntity> storedProducts = productRepository
                .findAllById(storedOffers.values().stream().map(OfferEntity::getProductId).toList())
                .stream()
                .collect(Collectors.toMap(ProductEntity::getId, Function.identity()));

        List<ProductEntity> products = new ArrayList<>();
        List<OfferEntity> offers = new ArrayList<>();
        List<PriceHistoryEntity> history = new ArrayList<>();

        byCanonicalUrl.forEach((canonicalUrl, result) -> {
            OfferEntity offer = storedOffers.get(canonicalUrl);
            ProductEntity product = offer == null ? null : storedProducts.get(offer.getProductId());

            if (offer == null || product == null) {
                product = mapper.toNewEntity(result.product());
                offer = mapper.toNewEntity(result.offer(), canonicalUrl);
                history.add(priceEntry(offer));
            } else {
                mapper.updateEntity(product, result.product());
                mapper.updateEntity(offer, result.offer());

                if (priceChanged(offer, result)) {
                    offer.setCurrentPrice(result.offer().getCurrentPrice());
                    history.add(priceEntry(offer));
                }
            }

            products.add(product);
            offers.add(offer);
        });

        // offers reference products and history references offers:
        // flush in that order so the foreign keys are satisfied
        productRepository.saveAllAndFlush(products);
        offerRepository.saveAllAndFlush(offers);
        priceHistoryRepository.saveAllAndFlush(history);

        List<ProductSearchResult> stored = new ArrayList<>(products.size());

        for (int index = 0; index < products.size(); index++) {
            stored.add(mapper.toDomain(products.get(index), offers.get(index)));
        }

        LOGGER.debug("Saved {} offers ({} price changes or new)", stored.size(), history.size());

        return List.copyOf(stored);
    }

    private boolean priceChanged(OfferEntity offer, ProductSearchResult result) {
        return offer.getCurrentPrice() == null
                || offer.getCurrentPrice().compareTo(result.offer().getCurrentPrice()) != 0;
    }

    private PriceHistoryEntity priceEntry(OfferEntity offer) {
        return new PriceHistoryEntity(offer.getId(), offer.getCurrentPrice(), mapper.now());
    }
}
