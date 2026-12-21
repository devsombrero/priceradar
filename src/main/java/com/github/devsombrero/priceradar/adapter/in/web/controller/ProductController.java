package com.github.devsombrero.priceradar.adapter.in.web.controller;

import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductSearchView;
import com.github.devsombrero.priceradar.adapter.in.web.exception.ProductSearchUnavailableException;
import com.github.devsombrero.priceradar.adapter.in.web.mapper.PaginationMapper;
import com.github.devsombrero.priceradar.adapter.in.web.mapper.ProductViewMapper;
import com.github.devsombrero.priceradar.application.port.in.GetProductDetailsInputPort;
import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.EntityNotFoundException;
import com.github.devsombrero.priceradar.domain.exception.InvalidSearchQueryException;
import com.github.devsombrero.priceradar.domain.exception.SearchUnavailableException;
import org.springframework.beans.factory.annotation.Value;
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
public class ProductController {

    private static final String SEARCH_VIEW = "products/search";
    private static final String DETAILS_VIEW = "products/details";

    private final SearchProductsInputPort searchProductsInputPort;
    private final GetProductDetailsInputPort getProductDetailsInputPort;
    private final ProductViewMapper productViewMapper;
    private final PaginationMapper paginationMapper;
    private final int pageSize;

    public ProductController(
            SearchProductsInputPort searchProductsInputPort,
            GetProductDetailsInputPort getProductDetailsInputPort,
            ProductViewMapper productViewMapper,
            PaginationMapper paginationMapper,
            @Value("${priceradar.search.page-size:20}") int pageSize
    ) {
        this.searchProductsInputPort = searchProductsInputPort;
        this.getProductDetailsInputPort = getProductDetailsInputPort;
        this.productViewMapper = productViewMapper;
        this.paginationMapper = paginationMapper;
        this.pageSize = Math.max(1, pageSize);
    }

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
            @RequestParam(name = "page", required = false, defaultValue = "1") String page,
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
            ProductSearchPage resultPage =
                    searchProductsInputPort.execute(query, parsePage(page), pageSize);

            List<ProductSearchView> products = resultPage.items().stream()
                    .map(result -> productViewMapper.toSearchView(result, query, resultPage.page()))
                    .toList();

            model.addAttribute("results", products);
            model.addAttribute("hasResults", !products.isEmpty());
            model.addAttribute("resultCount", resultPage.totalItems());
            model.addAttribute("pagination", paginationMapper.toPaginationView(resultPage, query));

        } catch (InvalidSearchQueryException exception) {

            model.addAttribute("errorMessage", exception.getMessage());
            model.addAttribute("hasResults", false);

        } catch (ProductSearchUnavailableException exception) {

            model.addAttribute(
                    "errorMessage",
                    "Não foi possível realizar a pesquisa. Tente novamente."
            );

            model.addAttribute("hasResults", false);

        } catch (SearchUnavailableException exception) {

            model.addAttribute(
                    "errorMessage",
                    "A busca está temporariamente indisponível. "
                            + "Tente novamente em alguns minutos."
            );

            model.addAttribute("hasResults", false);
        }

        return SEARCH_VIEW;
    }

    @GetMapping("/products/{id}")
    public ModelAndView details(
            @PathVariable("id") String id,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "page", required = false, defaultValue = "1") String page
    ) {

        ModelAndView modelAndView = new ModelAndView(DETAILS_VIEW);
        modelAndView.addObject("query", query == null ? "" : query);
        modelAndView.addObject("backUrl", productViewMapper.searchUrl(query, parsePage(page)));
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

    private static int parsePage(String page) {
        try {
            return Math.max(1, Integer.parseInt(page.strip()));
        } catch (NumberFormatException | NullPointerException exception) {
            return 1;
        }
    }
}
