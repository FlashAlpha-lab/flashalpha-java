package com.flashalpha;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.net.http.HttpHeaders;

/**
 * The response envelope returned by the {@code *WithMetadata} accessors.
 *
 * <p>An endpoint that returns a bare JSON array has nowhere to put the envelope in the
 * body, so the API sends it in the {@code X-Endpoint-Version} and {@code X-Data-As-Of}
 * response headers instead, the latter as compact JSON. For those responses this class is
 * read from the headers. For an object body it is read from the body, where the API puts
 * it as usual.
 */
public final class ResponseMeta {

    /** Identifies the deployment that produced the response. Null if it was not sent. */
    public final String endpointVersion;

    /** Per-feed freshness, or null if it was not sent or could not be parsed. See {@link DataAsOf}. */
    public final DataAsOf dataAsOf;

    ResponseMeta(String endpointVersion, DataAsOf dataAsOf) {
        this.endpointVersion = endpointVersion;
        this.dataAsOf = dataAsOf;
    }

    /**
     * Reads the envelope headers of an array response.
     *
     * <p>A malformed or absent {@code X-Data-As-Of} leaves {@link #dataAsOf} null instead
     * of failing the call. Provenance is diagnostic, so an upstream header change must not
     * turn a good response into an error.
     */
    static ResponseMeta fromHeaders(HttpHeaders headers, Gson gson) {
        String version = headers.firstValue("X-Endpoint-Version").orElse(null);
        DataAsOf asOf = null;
        String raw = headers.firstValue("X-Data-As-Of").orElse(null);
        if (raw != null && !raw.isBlank()) {
            try {
                asOf = gson.fromJson(raw, DataAsOf.class);
            } catch (JsonParseException ignored) {
                // Malformed header: leave dataAsOf null.
            }
        }
        return new ResponseMeta(version, asOf);
    }
}
