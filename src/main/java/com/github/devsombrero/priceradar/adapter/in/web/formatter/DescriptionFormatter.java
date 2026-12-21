package com.github.devsombrero.priceradar.adapter.in.web.formatter;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cleans product descriptions that come from search snippets and scraped pages.
 * Handles HTML tags, (double) encoded entities, literal escape sequences,
 * mojibake ("Ã§" instead of "ç"), invisible characters and list markers.
 */
@Component
public class DescriptionFormatter {

    public static final String BULLET_PREFIX = "• ";

    private static final String ELLIPSIS = "…";
    private static final int MAX_HTML_PASSES = 3;

    private static final Pattern UNICODE_ESCAPE = Pattern.compile("\\\\u([0-9a-fA-F]{4})");
    private static final Pattern LITERAL_NEWLINE = Pattern.compile("\\\\r\\\\n|\\\\n|\\\\r");
    private static final Pattern HTML_MARKUP = Pattern.compile(
            "<\\s*/?\\s*[a-zA-Z][^>]*>|&(?:[a-zA-Z]{2,8}|#[0-9]{2,6}|#x[0-9a-fA-F]{2,6});"
    );
    private static final Pattern MOJIBAKE = Pattern.compile("[ÃÂâ][\\u0080-\\u00BF\\u0152-\\u2122]");
    private static final Pattern INVISIBLE = Pattern.compile(
            "[\\p{Cf}\\p{Co}\\uFFFD\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]"
    );
    private static final Pattern HORIZONTAL_SPACE = Pattern.compile("[\\h\\t]+");
    private static final Pattern BULLET_MARKER = Pattern.compile("^(?:[•●▪■◦·*➤►✓✔-]|[–—])\\s*");
    private static final Pattern ONLY_PUNCTUATION = Pattern.compile("^[\\p{Punct}\\p{IsPunctuation}\\s]*$");
    private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[\\s,;:.\\-–—]+$");

    private static final String BLOCK_TAGS =
            "p, div, section, article, header, footer, ul, ol, table, tr, "
                    + "h1, h2, h3, h4, h5, h6, blockquote, dl, dt, dd";

    /**
     * Splits the description into clean paragraphs.
     * List items start with {@link #BULLET_PREFIX}.
     */
    public List<String> paragraphs(String rawDescription) {

        if (rawDescription == null || rawDescription.isBlank()) {
            return List.of();
        }

        String text = decodeLiteralEscapes(rawDescription);
        text = fixMojibake(text);
        text = htmlToText(text);
        text = INVISIBLE.matcher(text).replaceAll("");
        text = text.replace('\u00A0', ' ');

        List<String> paragraphs = new ArrayList<>();

        for (String line : text.split("\\R")) {

            String clean = HORIZONTAL_SPACE.matcher(line).replaceAll(" ").strip();

            if (clean.isEmpty() || ONLY_PUNCTUATION.matcher(clean).matches()) {
                continue;
            }

            Matcher bullet = BULLET_MARKER.matcher(clean);

            if (bullet.find() && bullet.end() < clean.length()) {
                clean = BULLET_PREFIX + clean.substring(bullet.end()).strip();
            }

            if (!paragraphs.isEmpty() && paragraphs.getLast().equals(clean)) {
                continue;
            }

            paragraphs.add(clean);
        }

        return List.copyOf(paragraphs);
    }

    /**
     * Single-line summary cut at a word boundary.
     */
    public String summary(String rawDescription, int maxLength) {

        String text = String.join(" ", paragraphs(rawDescription).stream()
                .map(paragraph -> paragraph.startsWith(BULLET_PREFIX)
                        ? paragraph.substring(BULLET_PREFIX.length())
                        : paragraph)
                .toList());

        if (text.length() <= maxLength) {
            return text;
        }

        String cut = text.substring(0, maxLength);
        int lastSpace = cut.lastIndexOf(' ');

        if (lastSpace > maxLength / 2) {
            cut = cut.substring(0, lastSpace);
        }

        return TRAILING_PUNCTUATION.matcher(cut).replaceAll("") + ELLIPSIS;
    }

    private String decodeLiteralEscapes(String text) {

        Matcher unicode = UNICODE_ESCAPE.matcher(text);
        StringBuilder decoded = new StringBuilder();

        while (unicode.find()) {
            char character = (char) Integer.parseInt(unicode.group(1), 16);
            unicode.appendReplacement(decoded, Matcher.quoteReplacement(String.valueOf(character)));
        }

        unicode.appendTail(decoded);

        String result = LITERAL_NEWLINE.matcher(decoded).replaceAll("\n");

        return result
                .replace("\\t", " ")
                .replace("\\/", "/")
                .replace("\\\"", "\"");
    }

    private String fixMojibake(String text) {

        if (!MOJIBAKE.matcher(text).find()) {
            return text;
        }

        for (Charset charset : List.of(Charset.forName("windows-1252"), StandardCharsets.ISO_8859_1)) {
            try {
                ByteBuffer bytes = charset.newEncoder()
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .encode(CharBuffer.wrap(text));

                return StandardCharsets.UTF_8.newDecoder()
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .decode(bytes)
                        .toString();

            } catch (CharacterCodingException exception) {
                // not mojibake for this charset, try the next one
            }
        }

        return text;
    }

    private String htmlToText(String text) {

        String current = text;

        for (int pass = 0; pass < MAX_HTML_PASSES; pass++) {

            if (!HTML_MARKUP.matcher(current).find()) {
                return current;
            }

            String next = convertHtml(current);

            if (next.equals(current)) {
                return current;
            }

            current = next;
        }

        return current;
    }

    private String convertHtml(String html) {

        Document document = Jsoup.parseBodyFragment(html);
        document.outputSettings().prettyPrint(false);

        document.select("script, style, noscript, iframe, svg, img").remove();

        for (Element lineBreak : document.select("br")) {
            lineBreak.after(new TextNode("\n"));
        }

        for (Element item : document.select("li")) {
            item.prepend(BULLET_PREFIX);
            item.before(new TextNode("\n"));
            item.after(new TextNode("\n"));
        }

        for (Element block : document.select(BLOCK_TAGS)) {
            block.before(new TextNode("\n"));
            block.after(new TextNode("\n"));
        }

        String plain = document.body().wholeText();

        // entities that were encoded twice ("&amp;nbsp;") survive one parse
        return Parser.unescapeEntities(plain, false);
    }
}
