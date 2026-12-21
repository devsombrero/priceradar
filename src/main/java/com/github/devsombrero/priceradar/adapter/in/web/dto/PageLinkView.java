package com.github.devsombrero.priceradar.adapter.in.web.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Getter
@RequiredArgsConstructor
public class PageLinkView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int number;
    private final String url;
    private final boolean current;
    private final boolean gap;

    public static PageLinkView separator() {
        return new PageLinkView(0, null, false, true);
    }
}
