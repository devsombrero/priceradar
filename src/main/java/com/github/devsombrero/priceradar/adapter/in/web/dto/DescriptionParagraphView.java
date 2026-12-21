package com.github.devsombrero.priceradar.adapter.in.web.dto;

import java.io.Serial;
import java.io.Serializable;

public class DescriptionParagraphView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String text;
    private final boolean bullet;

    public DescriptionParagraphView(String text, boolean bullet) {
        this.text = text;
        this.bullet = bullet;
    }

    public String getText() {
        return text;
    }

    public boolean isBullet() {
        return bullet;
    }
}
