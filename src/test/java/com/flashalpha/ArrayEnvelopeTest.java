package com.flashalpha;

import com.google.gson.JsonObject;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A bare JSON array is the one body shape that cannot carry the envelope, so the API sends
 * it in response headers instead. These tests pin both halves: the rows survive decoding,
 * and the envelope is still reachable. All run offline against a stub server.
 */
public class ArrayEnvelopeTest {

    private static final String AS_OF = "{\"node\":\"api-1\","
            + "\"equity_feed\":\"2026-08-25T18:48:58.204Z\","
            + "\"equity_options_feed\":\"2026-08-25T18:48:57.900Z\","
            + "\"index_feed\":null,\"index_options_feed\":null,"
            + "\"futures_feed\":null,\"futures_options_feed\":null,"
            + "\"flow_feed\":null,"
            + "\"oi_feed\":\"2026-08-24T20:00:00.000Z\","
            + "\"macro_feed\":null}";

    private static final String TWO_ROWS =
            "[{\"underlying\":\"SPY\",\"type\":\"C\",\"expiry\":\"2026-08-28\",\"strike\":500.0},"
            + "{\"underlying\":\"SPY\",\"type\":\"P\",\"expiry\":\"2026-08-28\",\"strike\":505.0}]";

    private MockWebServer server;
    private FlashAlphaClient client;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        client = new FlashAlphaClient("test-key", server.url("/").toString());
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private void enqueueArrayWithHeaders() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setHeader("X-Endpoint-Version", "2026.08.25")
                .setHeader("X-Data-As-Of", AS_OF)
                .setBody(TWO_ROWS));
    }

    /** Regression: this shape used to throw IllegalStateException out of getAsJsonObject(). */
    @Test
    public void arrayBodyKeepsItsRows() throws Exception {
        enqueueArrayWithHeaders();

        OptionQuotes result = client.optionQuoteWithMetadata("SPY");

        assertEquals(2, result.quotes.size());
        assertEquals("C", result.quotes.get(0).type);
        assertEquals(500.0, result.quotes.get(0).strike, 0.0);
        assertEquals("P", result.quotes.get(1).type);
        assertEquals(505.0, result.quotes.get(1).strike, 0.0);
        assertEquals("/optionquote/SPY", server.takeRequest().getPath());
    }

    @Test
    public void arrayBodyReadsTheEnvelopeFromHeaders() {
        enqueueArrayWithHeaders();

        OptionQuotes result = client.optionQuoteWithMetadata("SPY");

        assertEquals("2026.08.25", result.meta.endpointVersion);
        assertNotNull("X-Data-As-Of was not parsed", result.meta.dataAsOf);
        assertEquals("api-1", result.meta.dataAsOf.node);
        assertEquals("2026-08-25T18:48:57.900Z", result.meta.dataAsOf.equityOptionsFeed);
        assertEquals("2026-08-24T20:00:00.000Z", result.meta.dataAsOf.oiFeed);
        assertNull("a feed the node has not seen stays null", result.meta.dataAsOf.indexFeed);
    }

    /**
     * Provenance is diagnostic: a malformed header must not turn a good response into an
     * error, or an upstream header change would break every array call.
     */
    @Test
    public void malformedDataAsOfHeaderLeavesProvenanceNull() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("X-Endpoint-Version", "2026.08.25")
                .setHeader("X-Data-As-Of", "not json")
                .setBody(TWO_ROWS));

        OptionQuotes result = client.optionQuoteWithMetadata("SPY");

        assertEquals(2, result.quotes.size());
        assertNull(result.meta.dataAsOf);
        assertEquals("2026.08.25", result.meta.endpointVersion);
    }

    @Test
    public void absentHeadersLeaveProvenanceNull() {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(TWO_ROWS));

        OptionQuotes result = client.optionQuoteWithMetadata("SPY");

        assertEquals(2, result.quotes.size());
        assertNotNull(result.meta);
        assertNull(result.meta.endpointVersion);
        assertNull(result.meta.dataAsOf);
    }

    @Test
    public void emptyArrayGivesAnEmptyList() {
        server.enqueue(new MockResponse().setResponseCode(200).setBody("[]"));

        OptionQuotes result = client.optionQuoteWithMetadata("SPY");

        assertNotNull(result.quotes);
        assertTrue(result.quotes.isEmpty());
    }

    /**
     * With all three filters the API returns one object, and that object carries the
     * envelope in its body, not in headers.
     */
    @Test
    public void singleObjectShapeReadsTheEnvelopeFromTheBody() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"underlying\":\"SPY\",\"type\":\"C\",\"expiry\":\"2026-08-28\",\"strike\":500.0,"
                        + "\"endpoint_version\":\"2026.08.25\",\"data_as_of\":" + AS_OF + "}"));

        OptionQuotes result = client.optionQuoteWithMetadata("SPY", "2026-08-28", 500.0, "call");

        assertEquals(1, result.quotes.size());
        assertEquals("C", result.quotes.get(0).type);
        assertEquals("2026.08.25", result.meta.endpointVersion);
        assertNotNull(result.meta.dataAsOf);
        assertEquals("api-1", result.meta.dataAsOf.node);

        // Same query string as the untyped optionQuote builds for the same filters.
        String path = server.takeRequest().getPath();
        assertEquals("/optionquote/SPY?expiry=2026-08-28&strike=500.0&type=call", path);
    }

    /** The ticker is a path segment, so it is escaped like every other method's. */
    @Test
    public void tickerIsEscapedInThePath() throws Exception {
        enqueueArrayWithHeaders();

        client.optionQuoteWithMetadata("BRK/B");

        RecordedRequest req = server.takeRequest();
        assertEquals("/optionquote/BRK%2FB", req.getPath());
    }

    @Test
    public void errorStatusMapsToTheTypedException() {
        server.enqueue(new MockResponse()
                .setResponseCode(403)
                .setBody("{\"error\":\"tier_restricted\",\"message\":\"Requires Growth.\","
                        + "\"current_plan\":\"Basic\",\"required_plan\":\"Growth\"}"));

        try {
            client.optionQuoteWithMetadata("SPY");
            fail("expected TierRestrictedException");
        } catch (TierRestrictedException e) {
            assertEquals("Growth", e.getRequiredPlan());
        }
    }

    /** The untyped accessor cannot represent an array, so it must say what to call instead. */
    @Test
    public void untypedAccessorFailsWithAClearMessage() {
        enqueueArrayWithHeaders();

        try {
            client.optionQuote("SPY");
            fail("expected FlashAlphaException");
        } catch (FlashAlphaException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("optionQuoteWithMetadata"));
            assertTrue(e.getMessage(), e.getMessage().contains("/optionquote/SPY"));
        }
    }

    @Test
    public void typedSingleAccessorFailsWithAClearMessage() {
        enqueueArrayWithHeaders();

        try {
            client.optionQuoteTyped("SPY");
            fail("expected FlashAlphaException");
        } catch (FlashAlphaException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("optionQuoteWithMetadata"));
        }
    }

    /** Object-bodied endpoints keep their behaviour: the envelope comes from the body. */
    @Test
    public void objectEndpointsAreUnchanged() {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"symbol\":\"SPY\",\"endpoint_version\":\"2026.08.25\",\"data_as_of\":" + AS_OF + "}"));

        GexResponse gex = client.gexTyped("SPY");

        assertEquals("SPY", gex.symbol);
        assertEquals("2026.08.25", gex.endpointVersion);
        assertEquals("api-1", gex.dataAsOf.node);
    }

    @Test
    public void untypedObjectEndpointsAreUnchanged() {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"ticker\":\"SPY\",\"bid\":597.5}"));

        JsonObject quote = client.stockQuote("SPY");

        assertEquals("SPY", quote.get("ticker").getAsString());
    }
}
