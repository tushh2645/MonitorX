package com.monitorx.backend.service;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.MonitoredApi;
import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;

@Service
public class MonitoredApiService {

    private final MonitoredApiRepository repository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;

    public MonitoredApiService(
            MonitoredApiRepository repository,
            AppUserRepository userRepository,
            CurrentUserService currentUserService) {

        this.repository = repository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    // Save API with current logged-in user as owner
    @Transactional
    public MonitoredApi addApi(MonitoredApi api) {

        validateApiUrl(api.getUrl());

        Long userId = currentUserService.getCurrentUserId();

        AppUser owner = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found."));

        // Never trust owner information sent by frontend
        api.setOwner(owner);

        // New API should never be deleted
        api.setDeleted(false);

        return repository.save(api);
    }

    // Validate API URL
    public void validateApiUrl(String url) {

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("API URL cannot be empty.");
        }

        try {

            URI uri = URI.create(url.trim());

            String scheme = uri.getScheme();

            if (scheme == null ||
                    (!scheme.equalsIgnoreCase("http")
                    && !scheme.equalsIgnoreCase("https"))) {

                throw new IllegalArgumentException(
                        "Only HTTP and HTTPS URLs are allowed.");
            }

            String host = uri.getHost();

            if (host == null || host.isBlank()) {
                throw new IllegalArgumentException("Invalid API hostname.");
            }

            host = host.toLowerCase(Locale.ROOT);

            if (uri.getUserInfo() != null) {
                throw new IllegalArgumentException(
                        "URLs containing embedded credentials are not allowed.");
            }

            if (host.equals("localhost")
                    || host.endsWith(".localhost")
                    || host.endsWith(".local")
                    || host.endsWith(".internal")
                    || host.equals("metadata.google.internal")) {

                throw new IllegalArgumentException(
                        "Local and internal hostnames are not allowed.");
            }

            InetAddress[] addresses = InetAddress.getAllByName(host);

            if (addresses.length == 0) {
                throw new IllegalArgumentException(
                        "Hostname could not be resolved.");
            }

            for (InetAddress address : addresses) {

                if (isUnsafeAddress(address)) {

                    throw new IllegalArgumentException(
                            "Private, reserved or internal IP addresses are not allowed.");
                }
            }

        } catch (IllegalArgumentException e) {

            throw e;

        } catch (UnknownHostException e) {

            throw new IllegalArgumentException(
                    "API hostname could not be resolved.");

        } catch (Exception e) {

            throw new IllegalArgumentException(
                    "Invalid API URL: " + e.getMessage());
        }
    }

    // Check unsafe IP addresses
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

            if (a == 0) return true;

            if (a == 100 && b >= 64 && b <= 127) return true;

            if (a == 169 && b == 254) return true;

            if (a == 192 && b == 0 && (bytes[2] & 0xFF) == 0) return true;

            if (a == 192 && b == 0 && (bytes[2] & 0xFF) == 2) return true;

            if (a == 192 && b == 88 && (bytes[2] & 0xFF) == 99) return true;

            if (a == 198 && (b == 18 || b == 19)) return true;

            if (a == 198 && b == 51 && (bytes[2] & 0xFF) == 100) return true;

            if (a == 203 && b == 0 && (bytes[2] & 0xFF) == 113) return true;

            if (a >= 224) return true;
        }

        if (bytes.length == 16) {

            int first = bytes[0] & 0xFF;

            if ((first & 0xFE) == 0xFC) return true;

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
                } catch (Exception e) {
                    return true;
                }
            }
        }

        return false;
    }

    // Get all active APIs belonging to current logged-in user
    @Transactional(readOnly = true)
    public List<MonitoredApi> getAllApisForCurrentUser() {

        Long userId = currentUserService.getCurrentUserId();

        return repository.findAllByOwnerId(userId);
    }

    // Get API only if it belongs to current logged-in user
    @Transactional(readOnly = true)
    public MonitoredApi getApiByIdForCurrentUser(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        return repository.findByIdAndOwnerId(id, userId)
                .orElse(null);
    }

    // Soft Delete only current user's API
    @Transactional
    public void deleteApiForCurrentUser(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        MonitoredApi api = repository.findByIdAndOwnerId(id, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "API not found or access denied."));

        // Soft delete instead of permanent delete
        repository.delete(api);
    }

    // Internal method: used by scheduler and backend services
    // @SQLRestriction automatically excludes deleted APIs
    @Transactional(readOnly = true)
    public List<MonitoredApi> getAllApis() {

        return repository.findAll();
    }

    // Internal method: used by monitoring and schema services
    @Transactional(readOnly = true)
    public MonitoredApi getApiById(Long id) {

        return repository.findById(id).orElse(null);
    }

    // Internal soft delete method
    @Transactional
    public void deleteApi(Long id) {

        MonitoredApi api = repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("API not found."));

        repository.delete(api);
    }
}