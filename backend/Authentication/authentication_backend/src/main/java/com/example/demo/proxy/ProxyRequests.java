package com.example.demo.proxy;

import jakarta.servlet.http.HttpServletRequest;

import java.net.URI;

final class ProxyRequests {

    private ProxyRequests() {}

    /** Body ngan hon Content-Length khai bao nghia la client ngat ket noi giua chung. */
    static boolean truncated(HttpServletRequest request, byte[] body) {
        long declared = request.getContentLengthLong();
        return declared >= 0 && body.length < declared;
    }

    // Remove a servlet context path while preserving the raw query.
    static URI targetUri(HttpServletRequest request, String[] prefixes) {
        String path = request.getRequestURI();
        int index = -1;

        for (String prefix : prefixes) {
            int found = path.indexOf(prefix);
            if (found >= 0 && (index < 0 || found < index)) {
                index = found;
            }
        }

        if (index > 0) {
            path = path.substring(index);
        }

        String query = request.getQueryString();
        return URI.create(query == null || query.isEmpty()
                ? path
                : path + "?" + query);
    }
}
