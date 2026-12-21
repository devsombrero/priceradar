package com.github.devsombrero.priceradar.adapter.in.web.formatter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DescriptionFormatterTest {

    private final DescriptionFormatter formatter = new DescriptionFormatter();

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "<p></p>", "&nbsp;", "\\n\\n", "---"})
    void shouldReturnNoParagraphsForEmptyContent(String raw) {
        assertThat(formatter.paragraphs(raw)).isEmpty();
    }

    @Test
    void shouldKeepPlainText() {
        assertThat(formatter.paragraphs("Notebook com 16GB de RAM"))
                .containsExactly("Notebook com 16GB de RAM");
    }

    @Test
    void shouldConvertHtmlToParagraphs() {
        String raw = "<p>Monitor <b>gamer</b> 144Hz</p><p>Painel IPS<br>Tela 27&quot;</p>";

        assertThat(formatter.paragraphs(raw))
                .containsExactly("Monitor gamer 144Hz", "Painel IPS", "Tela 27\"");
    }

    @Test
    void shouldConvertListItemsToBullets() {
        String raw = "Destaques:<ul><li>Wi-Fi 6</li><li>Bluetooth 5.2</li></ul>";

        assertThat(formatter.paragraphs(raw))
                .containsExactly("Destaques:", "• Wi-Fi 6", "• Bluetooth 5.2");
    }

    @Test
    void shouldDecodeDoubleEncodedEntities() {
        String raw = "Cor:&amp;nbsp;Preto &amp;amp; Prata &amp;#8211; 2 anos";

        assertThat(formatter.paragraphs(raw))
                .containsExactly("Cor: Preto & Prata – 2 anos");
    }

    @Test
    void shouldDecodeEscapedHtmlTags() {
        String raw = "&lt;p&gt;Garantia de 1 ano&lt;/p&gt;&lt;br&gt;Nota fiscal";

        assertThat(formatter.paragraphs(raw))
                .containsExactly("Garantia de 1 ano", "Nota fiscal");
    }

    @Test
    void shouldDecodeLiteralEscapeSequences() {
        String raw = "Fun\\u00e7\\u00e3o turbo\\nPot\\u00eancia 1200W\\r\\nLink: https:\\/\\/loja.com";

        assertThat(formatter.paragraphs(raw))
                .containsExactly("Função turbo", "Potência 1200W", "Link: https://loja.com");
    }

    @Test
    void shouldFixMojibake() {
        String raw = "ProteÃ§Ã£o contra quedas e Ã¡gua";

        assertThat(formatter.paragraphs(raw))
                .containsExactly("Proteção contra quedas e água");
    }

    @Test
    void shouldFixWindows1252Mojibake() {
        String raw = "Fone â€“ cancelamento de ruÃ­do";

        assertThat(formatter.paragraphs(raw))
                .containsExactly("Fone – cancelamento de ruído");
    }

    @Test
    void shouldKeepCorrectAccents() {
        assertThat(formatter.paragraphs("Ação, âncora e coração"))
                .containsExactly("Ação, âncora e coração");
    }

    @Test
    void shouldRemoveInvisibleCharactersAndCollapseSpaces() {
        String raw = "Smart\u200B  TV\u00A0\u00A055\"\t4K\uFEFF \uFFFD";

        assertThat(formatter.paragraphs(raw)).containsExactly("Smart TV 55\" 4K");
    }

    @Test
    void shouldRemoveScriptsAndStyles() {
        String raw = "<style>.x{color:red}</style>Produto<script>alert(1)</script> original";

        assertThat(formatter.paragraphs(raw)).containsExactly("Produto original");
    }

    @Test
    void shouldNormalizeBulletMarkers() {
        String raw = "Itens:\n- Cabo USB\n* Manual\n• Fonte\n✔ Garantia";

        assertThat(formatter.paragraphs(raw)).containsExactly(
                "Itens:", "• Cabo USB", "• Manual", "• Fonte", "• Garantia");
    }

    @Test
    void shouldDropRepeatedAndPunctuationOnlyLines() {
        String raw = "Linha A\nLinha A\n...\n|\nLinha B";

        assertThat(formatter.paragraphs(raw)).containsExactly("Linha A", "Linha B");
    }

    @Test
    void shouldKeepTextThatLooksLikeComparison() {
        assertThat(formatter.paragraphs("Peso < 2kg e altura > 10cm"))
                .containsExactly("Peso < 2kg e altura > 10cm");
    }

    @Test
    void shouldReturnFullSummaryWhenShort() {
        assertThat(formatter.summary("<p>Notebook leve</p>", 100))
                .isEqualTo("Notebook leve");
    }

    @Test
    void shouldCutSummaryAtWordBoundary() {
        String raw = "Notebook gamer com processador de última geração, placa de vídeo dedicada";

        String summary = formatter.summary(raw, 40);

        assertThat(summary)
                .isEqualTo("Notebook gamer com processador de…")
                .hasSizeLessThanOrEqualTo(41);
    }

    @Test
    void shouldJoinParagraphsAndDropBulletsInSummary() {
        String raw = "<ul><li>Wi-Fi 6</li><li>USB-C</li></ul>";

        assertThat(formatter.summary(raw, 100)).isEqualTo("Wi-Fi 6 USB-C");
    }

    @Test
    void shouldReturnEmptySummaryForMissingDescription() {
        assertThat(formatter.summary(null, 100)).isEmpty();
    }
}
