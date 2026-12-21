package com.github.devsombrero.priceradar.adapter.out.scraping.security;

import org.springframework.stereotype.Component;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

/**
 * Blocks server-side requests to internal networks (SSRF protection).
 * Search results come from third parties, so any URL may point to
 * localhost, a private network or a cloud metadata endpoint.
 */
@Component
public class UrlSafetyValidator {

    @FunctionalInterface
    public interface HostResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private final HostResolver hostResolver;

    public UrlSafetyValidator() {
        this(InetAddress::getAllByName);
    }

    public UrlSafetyValidator(HostResolver hostResolver) {
        this.hostResolver = hostResolver;
    }

    public boolean isSafe(String url) {

        if (url == null || url.isBlank()) {
            return false;
        }

        try {
            return isSafe(URI.create(url.strip()));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public boolean isSafe(URI uri) {

        String scheme = uri.getScheme();

        if (!"http".equalsIgnoreCase(scheme)
                && !"https".equalsIgnoreCase(scheme)) {
            return false;
        }

        String host = uri.getHost();

        if (host == null || host.isBlank()) {
            return false;
        }

        try {
            InetAddress[] addresses = hostResolver.resolve(host);

            if (addresses == null || addresses.length == 0) {
                return false;
            }

            for (InetAddress address : addresses) {
                if (isInternal(address)) {
                    return false;
                }
            }

            return true;

        } catch (UnknownHostException exception) {
            return false;
        }
    }

    private boolean isInternal(InetAddress address) {

        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = address.getAddress();

        if (address instanceof Inet6Address) {
            // fc00::/7 unique local addresses
            return (bytes[0] & 0xFE) == 0xFC;
        }

        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;

        // 100.64.0.0/10 carrier-grade NAT
        boolean carrierGradeNat = first == 100 && second >= 64 && second <= 127;
        // 0.0.0.0/8 "this network"
        boolean thisNetwork = first == 0;

        return carrierGradeNat || thisNetwork;
    }
}
