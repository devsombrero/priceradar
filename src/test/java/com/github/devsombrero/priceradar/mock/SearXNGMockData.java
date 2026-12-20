package com.github.devsombrero.priceradar.mock;

import java.util.HashMap;
import java.util.Map;

public final class SearXNGMockData {

    public static final String BASE_URL = "http://searxng.test";
    public static final String LANGUAGE = "pt-BR";
    public static final String CURRENCY = "BRL";

    public static final String TITLE = "Notebook Gamer R$ 4.599,90";
    public static final String URL = "https://www.loja.com.br/notebook-gamer";
    public static final String CONTENT = "Notebook com 16GB RAM";
    public static final String IMAGE_URL = "https://www.loja.com.br/notebook.png";
    public static final String STORE_NAME = "loja.com.br";

    public static final String SEARCH_RESPONSE_JSON = """
            {
              "query": "notebook",
              "results": [
                {
                  "title": "Notebook Gamer R$ 4.599,90",
                  "url": "https://www.loja.com.br/notebook-gamer",
                  "content": "Notebook com 16GB RAM",
                  "img_src": "https://www.loja.com.br/notebook.png"
                },
                {
                  "title": "Notebook Basico",
                  "url": "https://outra.com/notebook",
                  "content": "Por R$ 2.199,00"
                }
              ]
            }
            """;

    private SearXNGMockData() {
    }

    public static Map<String, Object> rawResult() {
        Map<String, Object> result = new HashMap<>();
        result.put("title", TITLE);
        result.put("url", URL);
        result.put("content", CONTENT);
        result.put("img_src", IMAGE_URL);
        return result;
    }

    public static Map<String, Object> rawResult(String field, Object value) {
        Map<String, Object> result = rawResult();
        result.put(field, value);
        return result;
    }

    public static Map<String, Object> rawResultWithUrl(String url) {
        return rawResult("url", url);
    }
}
