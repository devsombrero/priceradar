package com.github.devsombrero.priceradar.adapter.out.scraping.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.UnknownHostException;

import static org.assertj.core.api.Assertions.assertThat;

class UrlSafetyValidatorTest {

    @Test
    void shouldAllowPublicHttpsUrl() {
        UrlSafetyValidator validator = validatorResolvingTo("200.147.3.157");

        assertThat(validator.isSafe("https://www.loja.com.br/produto")).isTrue();
    }

    @Test
    void shouldAllowPublicHttpUrl() {
        UrlSafetyValidator validator = validatorResolvingTo("8.8.8.8");

        assertThat(validator.isSafe("http://loja.com/p")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "127.0.0.1",
            "0.0.0.0",
            "10.0.0.5",
            "172.16.4.1",
            "192.168.1.10",
            "169.254.169.254",
            "100.64.0.1",
            "224.0.0.1",
            "::1",
            "fe80::1",
            "fd00::1",
            "::ffff:127.0.0.1"
    })
    void shouldBlockInternalAddresses(String address) {
        UrlSafetyValidator validator = validatorResolvingTo(address);

        assertThat(validator.isSafe("https://interno.loja.com/p")).isFalse();
    }

    @Test
    void shouldBlockWhenAnyResolvedAddressIsInternal() {
        UrlSafetyValidator validator =
                validatorResolvingTo("8.8.8.8", "10.0.0.1");

        assertThat(validator.isSafe("https://loja.com/p")).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "ftp://loja.com/p",
            "file:///etc/passwd",
            "gopher://loja.com",
            "loja.com/p",
            "https://",
            "https://loja .com"
    })
    void shouldBlockInvalidOrNonHttpUrls(String url) {
        UrlSafetyValidator validator = validatorResolvingTo("8.8.8.8");

        assertThat(validator.isSafe(url)).isFalse();
    }

    @Test
    void shouldBlockUnknownHost() {
        UrlSafetyValidator validator = new UrlSafetyValidator(host -> {
            throw new UnknownHostException(host);
        });

        assertThat(validator.isSafe("https://nao-existe.invalid/p")).isFalse();
    }

    @Test
    void shouldBlockWhenResolverReturnsNoAddress() {
        UrlSafetyValidator validator =
                new UrlSafetyValidator(host -> new InetAddress[0]);

        assertThat(validator.isSafe("https://loja.com/p")).isFalse();
    }

    @Test
    void shouldBlockLocalhostWithRealResolver() {
        assertThat(new UrlSafetyValidator().isSafe("http://localhost:8080/admin"))
                .isFalse();
    }

    private static UrlSafetyValidator validatorResolvingTo(String... addresses) {
        return new UrlSafetyValidator(host -> {
            InetAddress[] resolved = new InetAddress[addresses.length];
            for (int i = 0; i < addresses.length; i++) {
                resolved[i] = InetAddress.getByName(addresses[i]);
            }
            return resolved;
        });
    }
}
