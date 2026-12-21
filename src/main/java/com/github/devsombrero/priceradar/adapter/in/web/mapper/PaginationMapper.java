package com.github.devsombrero.priceradar.adapter.in.web.mapper;

import com.github.devsombrero.priceradar.adapter.in.web.dto.PageLinkView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.PaginationView;
import com.github.devsombrero.priceradar.adapter.in.web.link.WebLinks;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PaginationMapper {

    private static final int PAGE_WINDOW = 2;

    /**
     * Pager with first, last and the pages around the current one:
     * 1 … 4 5 [6] 7 8 … 12
     */
    public PaginationView toPaginationView(ProductSearchPage page, String query) {

        int totalPages = page.totalPages();
        int current = page.page();

        int firstItem = page.totalItems() == 0 ? 0 : (current - 1) * page.pageSize() + 1;
        int lastItem = firstItem == 0 ? 0 : firstItem + page.items().size() - 1;

        return new PaginationView(
                current,
                totalPages,
                firstItem,
                lastItem,
                page.totalItems(),
                page.hasPrevious() ? WebLinks.search(query, current - 1) : null,
                page.hasNext() ? WebLinks.search(query, current + 1) : null,
                pageLinks(current, totalPages, query)
        );
    }

    private List<PageLinkView> pageLinks(int current, int totalPages, String query) {

        List<PageLinkView> links = new ArrayList<>();

        int from = Math.max(1, current - PAGE_WINDOW);
        int to = Math.min(totalPages, current + PAGE_WINDOW);

        if (from > 1) {
            links.add(pageLink(1, current, query));
            if (from > 2) {
                links.add(PageLinkView.separator());
            }
        }

        for (int number = from; number <= to; number++) {
            links.add(pageLink(number, current, query));
        }

        if (to < totalPages) {
            if (to < totalPages - 1) {
                links.add(PageLinkView.separator());
            }
            links.add(pageLink(totalPages, current, query));
        }

        return links;
    }

    private PageLinkView pageLink(int number, int current, String query) {
        return new PageLinkView(number, WebLinks.search(query, number), number == current, false);
    }
}
