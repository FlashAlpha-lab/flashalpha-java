package com.flashalpha;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.SocketPolicy;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/**
 * The thread's interrupt flag is set only when the request was interrupted. A plain I/O
 * failure must leave it clear, or the caller's next blocking call fails for no reason.
 * All run offline against a stub server.
 */
public class RequestInterruptTest {

    private MockWebServer server;
    private FlashAlphaClient client;

    @Before
    public void setUp() throws Exception {
        Thread.interrupted(); // start every test with a clear flag
        server = new MockWebServer();
        server.start();
        client = new FlashAlphaClient("test-key", server.url("/").toString());
    }

    @After
    public void tearDown() throws Exception {
        Thread.interrupted(); // never leak the flag into the next test
        server.shutdown();
    }

    /** Drops the connection before any response. The JDK client may retry a GET once. */
    private void enqueueDisconnects() {
        for (int i = 0; i < 4; i++) {
            server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START));
        }
    }

    @Test
    public void getIoFailureLeavesTheInterruptFlagClear() {
        enqueueDisconnects();

        try {
            client.health();
            fail("expected FlashAlphaException");
        } catch (FlashAlphaException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith("HTTP request failed"));
        }
        assertFalse("an I/O failure must not set the interrupt flag",
                Thread.currentThread().isInterrupted());
    }

    @Test
    public void arrayGetIoFailureLeavesTheInterruptFlagClear() {
        enqueueDisconnects();

        try {
            client.optionQuoteWithMetadata("SPY");
            fail("expected FlashAlphaException");
        } catch (FlashAlphaException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith("HTTP request failed"));
        }
        assertFalse("an I/O failure must not set the interrupt flag",
                Thread.currentThread().isInterrupted());
    }

    @Test
    public void postIoFailureLeavesTheInterruptFlagClear() {
        enqueueDisconnects();

        try {
            client.screener(new LinkedHashMap<String, Object>());
            fail("expected FlashAlphaException");
        } catch (FlashAlphaException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith("HTTP request failed"));
        }
        assertFalse("an I/O failure must not set the interrupt flag",
                Thread.currentThread().isInterrupted());
    }

    @Test
    public void interruptedGetKeepsTheInterruptFlag() {
        server.enqueue(new MockResponse().setHeadersDelay(10, TimeUnit.SECONDS).setBody("{}"));

        Thread.currentThread().interrupt();
        try {
            client.health();
            fail("expected FlashAlphaException");
        } catch (FlashAlphaException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith("HTTP request failed"));
        }
        assertTrue("an interrupted request must restore the interrupt flag", Thread.interrupted());
    }

    @Test
    public void interruptedPostKeepsTheInterruptFlag() {
        server.enqueue(new MockResponse().setHeadersDelay(10, TimeUnit.SECONDS).setBody("{}"));

        Thread.currentThread().interrupt();
        try {
            client.screener(new LinkedHashMap<String, Object>());
            fail("expected FlashAlphaException");
        } catch (FlashAlphaException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith("HTTP request failed"));
        }
        assertTrue("an interrupted request must restore the interrupt flag", Thread.interrupted());
    }
}
