package com.github.devsombrero.priceradar.adapter.in.web.controller;

import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductSearchView;
import com.github.devsombrero.priceradar.adapter.in.web.exception.ProductSearchUnavailableException;
import com.github.devsombrero.priceradar.adapter.in.web.mapper.ProductViewMapper;
import com.github.devsombrero.priceradar.application.port.in.GetProductDetailsInputPort;
import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.EntityNotFoundException;
import com.github.devsombrero.priceradar.domain.exception.InvalidSearchQueryException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import java.util.List;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ProductController {

    private static final String SEARCH_VIEW = "products/search";
    private static final String DETAILS_VIEW = "products/details";

    private final SearchProductsInputPort searchProductsInputPort;
    private final GetProductDetailsInputPort getProductDetailsInputPort;
    private final ProductViewMapper productViewMapper;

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
                    .map(result -> productViewMapper.toSearchView(result, query))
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

    @GetMapping("/products/{id}")
    public ModelAndView details(
            @PathVariable("id") String id,
            @RequestParam(name = "q", required = false) String query
    ) {

        ModelAndView modelAndView = new ModelAndView(DETAILS_VIEW);
        modelAndView.addObject("query", query == null ? "" : query);
        modelAndView.addObject("backUrl", productViewMapper.searchUrl(query));
        modelAndView.addObject("hasQuery", query != null && !query.isBlank());

        try {
            ProductSearchResult result =
                    getProductDetailsInputPort.execute(UUID.fromString(id));

            modelAndView.addObject("product", productViewMapper.toDetailsView(result));
            modelAndView.addObject("found", true);

        } catch (IllegalArgumentException | EntityNotFoundException exception) {

            modelAndView.addObject("found", false);
            modelAndView.setStatus(HttpStatus.NOT_FOUND);
        }

        return modelAndView;
    }
}
