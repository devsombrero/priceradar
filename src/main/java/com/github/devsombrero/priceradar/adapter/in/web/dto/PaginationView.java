package com.github.devsombrero.priceradar.adapter.in.web.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

public class PaginationView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int page;
    private final int totalPages;
    private final int firstItem;
    private final int lastItem;
    private final int totalItems;
    private final String previousUrl;
    private final String nextUrl;
    private final List<PageLinkView> links;

    public PaginationView(
            int page,
            int totalPages,
            int firstItem,
            int lastItem,
            int totalItems,
            String previousUrl,
            String nextUrl,
            List<PageLinkView> links
    ) {
        this.page = page;
        this.totalPages = totalPages;
        this.firstItem = firstItem;
        this.lastItem = lastItem;
        this.totalItems = totalItems;
        this.previousUrl = previousUrl;
        this.nextUrl = nextUrl;
        this.links = links == null ? List.of() : List.copyOf(links);
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public int getFirstItem() {
        return firstItem;
    }

    public int getLastItem() {
        return lastItem;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public String getPreviousUrl() {
        return previousUrl;
    }

    public String getNextUrl() {
        return nextUrl;
    }

    public List<PageLinkView> getLinks() {
        return links;
    }

    public boolean isMultiplePages() {
        return totalPages > 1;
    }

    public boolean isHasPrevious() {
        return previousUrl != null;
    }

    public boolean isHasNext() {
        return nextUrl != null;
    }
}
