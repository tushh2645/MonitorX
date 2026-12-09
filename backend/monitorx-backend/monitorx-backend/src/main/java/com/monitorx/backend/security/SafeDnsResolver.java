package com.monitorx.backend.security;

import java.net.InetAddress;
import java.net.UnknownHostException;

import org.apache.hc.client5.http.DnsResolver;
import org.springframework.stereotype.Component;

@Component
public class SafeDnsResolver implements DnsResolver {

    @Override
    public InetAddress[] resolve(String host)
            throws UnknownHostException {

        InetAddress[] addresses = InetAddress.getAllByName(host);

        if (addresses == null || addresses.length == 0) {
            throw new UnknownHostException(
                    "Hostname could not be resolved.");
        }

        // Reject the entire hostname if ANY address is unsafe.
        for (InetAddress address : addresses) {

            if (isUnsafeAddress(address)) {
                throw new UnknownHostException(
                        "Unsafe IP address detected for hostname.");
            }
        }

        return addresses;
    }

    @Override
    public String resolveCanonicalHostname(String host)
            throws UnknownHostException {

        return host;
    }

    private boolean isUnsafeAddress(InetAddress address) {

        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {

            return true;
        }

        byte[] bytes = address.getAddress();

        if (bytes.length == 4) {

            int a = bytes[0] & 0xFF;
            int b = bytes[1] & 0xFF;
            int c = bytes[2] & 0xFF;

            if (a == 0 || a >= 224) return true;

            if (a == 100 && b >= 64 && b <= 127) return true;

            if (a == 192 && b == 0 && (c == 0 || c == 2)) return true;

            if (a == 192 && b == 88 && c == 99) return true;

            if (a == 198 && (b == 18 || b == 19)) return true;

            if (a == 198 && b == 51 && c == 100) return true;

            if (a == 203 && b == 0 && c == 113) return true;
        }

        if (bytes.length == 16) {

            int first = bytes[0] & 0xFF;

            // IPv6 unique local addresses
            if ((first & 0xFE) == 0xFC) return true;

            // IPv4-mapped IPv6 addresses
            boolean mapped = true;

            for (int i = 0; i < 10; i++) {
                if (bytes[i] != 0) {
                    mapped = false;
                    break;
                }
            }

            if (mapped && bytes[10] == -1 && bytes[11] == -1) {

                byte[] ipv4 = new byte[4];

                System.arraycopy(bytes, 12, ipv4, 0, 4);

                try {
                    return isUnsafeAddress(
                            InetAddress.getByAddress(ipv4));
                } catch (UnknownHostException e) {
                    return true;
                }
            }
        }

        return false;
    }
}