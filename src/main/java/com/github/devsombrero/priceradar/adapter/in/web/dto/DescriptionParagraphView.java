package com.github.devsombrero.priceradar.adapter.in.web.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Getter
@RequiredArgsConstructor
public class DescriptionParagraphView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String text;
    private final boolean bullet;
}
