package com.github.devsombrero.priceradar.adapter.in.web.controller;

import com.github.devsombrero.priceradar.adapter.in.web.formatter.DescriptionFormatter;
import com.github.devsombrero.priceradar.adapter.in.web.mapper.PaginationMapper;
import com.github.devsombrero.priceradar.adapter.in.web.mapper.ProductViewMapper;
import com.github.devsombrero.priceradar.application.port.in.GetProductDetailsInputPort;
import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.EntityNotFoundException;
import com.github.devsombrero.priceradar.domain.exception.SearchUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ProductController.class)
@Import({ProductViewMapper.class, PaginationMapper.class, DescriptionFormatter.class})
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchProductsInputPort searchProductsInputPort;

    @MockitoBean
    private GetProductDetailsInputPort getProductDetailsInputPort;

    @Test
    void shouldRenderHomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("products/search"))
                .andExpect(content().string(allOf(
                        containsString("Comece sua descoberta"),
                        containsString("class=\"navbar\""),
                        containsString("class=\"footer\"")
                )));
    }

    @Test
    void shouldRenderCardsWithShortDescriptionAndDetailsLink() throws Exception {
        ProductSearchResult result = searchResult("loja.com", "https://loja.com/p");
        result.product().setDescription("<p>" + "Descricao muito longa ".repeat(20) + "</p>");
        UUID id = result.product().getId();
        when(searchProductsInputPort.execute(eq("tv"), anyInt(), anyInt()))
                .thenReturn(ProductSearchPage.of(List.of(result), 1, 20));

        mockMvc.perform(get("/search").param("q", "tv"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("1 resultados"),
                        containsString("href=\"/products/" + id + "?q&#x3D;tv\""),
                        containsString("href=\"https://loja.com/p\""),
                        containsString("Ver oferta"),
                        containsString("Detalhes"),
                        containsString("…"),
                        not(containsString("&lt;p&gt;")),
                        not(containsString("Descricao muito longa ".repeat(20).strip()))
                )));
    }

    @Test
    void shouldShowErrorForBlankQuery() throws Exception {
        mockMvc.perform(get("/search").param("q", " "))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("Digite um produto para realizar a pesquisa.")));

        verifyNoInteractions(searchProductsInputPort);
    }

    @Test
    void shouldRenderDetailsPageWithFormattedDescription() throws Exception {
        ProductSearchResult result = searchResult("loja.com", "https://loja.com/p");
        result.product().setDescription(
                "<p>Prote\\u00e7\\u00e3o total</p><ul><li>Wi-Fi 6</li></ul>");
        UUID id = result.product().getId();
        when(getProductDetailsInputPort.execute(id)).thenReturn(result);

        mockMvc.perform(get("/products/{id}", id).param("q", "smart tv"))
                .andExpect(status().isOk())
                .andExpect(view().name("products/details"))
                .andExpect(content().string(allOf(
                        containsString("Descrição do produto"),
                        containsString("<p>Proteção total</p>"),
                        containsString("<p class=\"description-item\">Wi-Fi 6</p>"),
                        containsString("Ver oferta em loja.com"),
                        containsString("href=\"https://loja.com/p\""),
                        containsString("href=\"/search?q&#x3D;smart%20tv\""),
                        containsString("Voltar para “smart tv”")
                )));
    }

    @Test
    void shouldEscapeHtmlFromDescription() throws Exception {
        ProductSearchResult result = searchResult();
        result.product().setDescription("Peso < 2kg <script>alert(1)</script>");
        UUID id = result.product().getId();
        when(getProductDetailsInputPort.execute(id)).thenReturn(result);

        mockMvc.perform(get("/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Peso &lt; 2kg"),
                        not(containsString("<script>alert(1)</script>"))
                )));
    }

    @Test
    void shouldRenderNotFoundWhenProductExpired() throws Exception {
        UUID id = UUID.randomUUID();
        when(getProductDetailsInputPort.execute(id))
                .thenThrow(new EntityNotFoundException("expired"));

        mockMvc.perform(get("/products/{id}", id).param("q", "tv"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(allOf(
                        containsString("Produto não disponível"),
                        containsString("href=\"/search?q&#x3D;tv\"")
                )));

        verify(getProductDetailsInputPort).execute(id);
    }

    @Test
    void shouldRenderNotFoundForInvalidId() throws Exception {
        mockMvc.perform(get("/products/{id}", "nao-e-uuid"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Produto não disponível")));

        verify(getProductDetailsInputPort, org.mockito.Mockito.never()).execute(any());
    }

    @Test
    void shouldShowUnavailableMessageWhenSearchEnginesFail() throws Exception {
        when(searchProductsInputPort.execute(eq("tv"), anyInt(), anyInt()))
                .thenThrow(new SearchUnavailableException("engines unavailable"));

        mockMvc.perform(get("/search").param("q", "tv"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("A busca está temporariamente indisponível."),
                        not(containsString("Nenhuma oferta encontrada"))
                )));
    }

    @Test
    void shouldRenderRequestedPageWithPagination() throws Exception {
        List<ProductSearchResult> all = new ArrayList<>();
        IntStream.range(0, 45).forEach(i ->
                all.add(searchResult("loja.com", "https://loja.com/p/" + i)));
        when(searchProductsInputPort.execute("tv", 2, 20))
                .thenReturn(ProductSearchPage.of(all, 2, 20));

        mockMvc.perform(get("/search").param("q", "tv").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("21–40 de 45 resultados"),
                        containsString("href=\"https://loja.com/p/20\""),
                        not(containsString("href=\"https://loja.com/p/19\"")),
                        containsString("aria-current=\"page\">2</span>"),
                        containsString("href=\"/search?q&#x3D;tv\" class=\"page-link page-nav\" rel=\"prev\""),
                        containsString("href=\"/search?q&#x3D;tv&amp;page&#x3D;3\" class=\"page-link page-nav\" rel=\"next\""),
                        containsString("?q&#x3D;tv&amp;page&#x3D;2\"")
                )));
    }

    @Test
    void shouldFallBackToFirstPageForInvalidPageParam() throws Exception {
        when(searchProductsInputPort.execute(eq("tv"), anyInt(), anyInt()))
                .thenReturn(ProductSearchPage.of(List.of(), 1, 20));

        mockMvc.perform(get("/search").param("q", "tv").param("page", "abc"))
                .andExpect(status().isOk());

        verify(searchProductsInputPort).execute("tv", 1, 20);
    }
}
