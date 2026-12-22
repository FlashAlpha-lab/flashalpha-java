package com.flashalpha;

import java.util.List;

/**
 * The result of {@link FlashAlphaClient#optionQuoteWithMetadata(String)}: the quotes plus
 * their response envelope.
 *
 * <p>{@code /optionquote} returns a bare JSON array unless all three filters (expiry,
 * strike and type) are given. An array cannot be carried on a single response model, and
 * its envelope comes in response headers instead of the body. This class pairs the two.
 */
public final class OptionQuotes {

    /** Every quote returned. Empty, not null, when the API returns no contracts. */
    public final List<OptionQuoteResponse> quotes;

    /** Provenance for the quotes. Never null; its fields are null when the API did not send them. */
    public final ResponseMeta meta;

    OptionQuotes(List<OptionQuoteResponse> quotes, ResponseMeta meta) {
        this.quotes = quotes;
        this.meta = meta;
    }
}
