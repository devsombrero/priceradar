package com.github.devsombrero.priceradar.adapter.in.web.controller;

import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductSearchView;
import com.github.devsombrero.priceradar.adapter.in.web.exception.ProductSearchUnavailableException;
import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.InvalidSearchQueryException;
import com.github.devsombrero.priceradar.domain.model.Offer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

@Controller
@RequiredArgsConstructor
public class ProductController {

    private static final String SEARCH_VIEW = "products/search";

    private final SearchProductsInputPort searchProductsInputPort;

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("query", "");
        model.addAttribute("searched", false);
        model.addAttribute("hasResults", false);

        return SEARCH_VIEW;
    }


    @GetMapping("/search")
    public String search(
            @RequestParam(name = "q", required = false) String query,
            Model model
    ) {

        model.addAttribute("query", query == null ? "" : query);
        model.addAttribute("searched", true);

        if (query == null || query.isBlank()) {
            model.addAttribute(
                    "errorMessage",
                    "Digite um produto para realizar a pesquisa."
            );

            model.addAttribute("hasResults", false);

            return SEARCH_VIEW;
        }

        try {
            List<ProductSearchResult> searchResults =
                    searchProductsInputPort.execute(query);

            List<ProductSearchView> products = searchResults.stream()
                    .map(this::toView)
                    .toList();

            model.addAttribute("results", products);
            model.addAttribute("hasResults", !products.isEmpty());
            model.addAttribute("resultCount", products.size());

        } catch (InvalidSearchQueryException exception) {

            model.addAttribute("errorMessage", exception.getMessage());
            model.addAttribute("hasResults", false);

        } catch (ProductSearchUnavailableException exception) {

            model.addAttribute(
                    "errorMessage",
                    "Não foi possível realizar a pesquisa. Tente novamente."
            );

            model.addAttribute("hasResults", false);
        }

        return SEARCH_VIEW;
    }

    private ProductSearchView toView(ProductSearchResult result) {

        Offer offer = result.offer();

        return new ProductSearchView(
                result.product().getName(),
                result.product().getDescription(),
                result.product().getImageUrl(),
                offer.getStoreName(),
                offer.getProductUrl(),
                formatPrice(
                        offer.getCurrentPrice(),
                        offer.getCurrency()
                )
        );
    }

    private String formatPrice(
            BigDecimal price,
            String currencyCode
    ) {

        NumberFormat formatter = NumberFormat.getCurrencyInstance(
                Locale.forLanguageTag("pt-BR")
        );

        formatter.setCurrency(Currency.getInstance(currencyCode));

        return formatter.format(price);
    }
}
