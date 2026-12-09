package com.fitory.product.seed;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** 글자와 배경색만 있는 자리표시 이미지(SVG)를 만든다. nginx가 이 폴더를 /images/로 제공한다. */
class SvgImageWriter {

    private static final String URL_PREFIX = "/images/";

    private final Path dir;
    private final boolean enabled;

    SvgImageWriter(Path dir, boolean enabled) {
        this.dir = dir;
        this.enabled = enabled;
    }

    /** urlPath는 "/images/products/1/main.svg" 형태다. */
    void write(String urlPath, String text, String color) {
        if (!enabled) {
            return;
        }
        String escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        String svg = """
                <svg xmlns="http://www.w3.org/2000/svg" width="600" height="720" viewBox="0 0 600 720">
                  <rect width="600" height="720" fill="%s"/>
                  <text x="300" y="360" font-family="sans-serif" font-size="26" fill="#ffffff" text-anchor="middle">%s</text>
                </svg>
                """.formatted(color, escaped);
        try {
            Path file = dir.resolve(urlPath.substring(URL_PREFIX.length()));
            Files.createDirectories(file.getParent());
            Files.writeString(file, svg);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
