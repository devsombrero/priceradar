package com.github.devsombrero.priceradar.adapter.in.web.dto;

import java.io.Serial;
import java.io.Serializable;

public class PageLinkView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int number;
    private final String url;
    private final boolean current;
    private final boolean gap;

    public PageLinkView(int number, String url, boolean current, boolean gap) {
        this.number = number;
        this.url = url;
        this.current = current;
        this.gap = gap;
    }

    public static PageLinkView separator() {
        return new PageLinkView(0, null, false, true);
    }

    public int getNumber() {
        return number;
    }

    public String getUrl() {
        return url;
    }

    public boolean isCurrent() {
        return current;
    }

    public boolean isGap() {
        return gap;
    }
}
