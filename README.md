# FlashAlpha Java SDK

Java client library for the [FlashAlpha](https://flashalpha.com/?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=intro) options analytics API.
Provides a **live options screener** (filter/rank symbols by GEX, VRP, IV, greeks, harvest
scores, and custom formulas), real-time gamma exposure (GEX), delta exposure (DEX), vanna
exposure (VEX), charm exposure (CHEX), 0DTE analytics, volatility surface, implied
volatility, Black-Scholes greeks, Kelly criterion position sizing, stock quotes, and option
chain data — all from a single, dependency-light Java 11+ package.

> 🔑 **[Get a free API key at flashalpha.com →](https://flashalpha.com/?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=intro)** · 📚 [API documentation](https://flashalpha.com/docs/lab-api-overview?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=intro) · 💹 [FlashAlpha options analytics API](https://flashalpha.com/?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=intro)

## Requirements

- Java 11 or later
- Maven 3.6+ or Gradle 7+

## Installation

### Maven

```xml
<dependency>
    <groupId>com.flashalpha</groupId>
    <artifactId>flashalpha</artifactId>
    <version>1.5.0</version>
</dependency>
```

### Gradle (Groovy DSL)

```groovy
implementation 'com.flashalpha:flashalpha:1.5.0'
```

### Gradle (Kotlin DSL)

```kotlin
implementation("com.flashalpha:flashalpha:1.5.0")
```

## Quick start

```java
import com.flashalpha.FlashAlphaClient;
import com.flashalpha.GexResponse;
import com.flashalpha.OptionsMetaResponse;
import java.time.LocalDate;
import java.time.ZoneOffset;

public class Example {
    public static void main(String[] args) {
        // Get a free key at flashalpha.com
        FlashAlphaClient client = new FlashAlphaClient(System.getenv("FLASHALPHA_API_KEY"));

        // A Free key covers stocks such as AAPL, with one later expiry per GEX call.
        // Pick the first AAPL expiry after today (a same-day expiry needs Growth).
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        OptionsMetaResponse chain = client.optionsTyped("AAPL");
        String expiry = chain.expirations.stream()
            .map(e -> e.expiration)
            .filter(d -> d != null && d.compareTo(today) > 0)
            .min(String::compareTo)
            .orElseThrow();

        // Gamma exposure by strike for that expiry
        GexResponse gex = client.gexTyped("AAPL", expiry, null);
        System.out.println("Net GEX: " + gex.netGex);
        // Use gammaFlip as a level only when gammaFlipStatus is "available".
        // Any other status means the level is unverified or missing.
        System.out.println("Gamma flip: " + gex.gammaFlip + " (" + gex.gammaFlipStatus + ")");
    }
}
```

> Sample response, trimmed. Values are illustrative, not market data. Your key returns live numbers in the same shape.

```json
{
  "symbol": "AAPL",
  "underlying_price": 250.0,
  "as_of": "2026-12-11T15:30:00Z",
  "gamma_flip": 246.5,
  "gamma_flip_status": "available",
  "net_gex": 412500000,
  "net_gex_label": "positive",
  "strikes": [
    {
      "strike": 245.0,
      "call_gex": 38200000,
      "put_gex": -51700000,
      "net_gex": -13500000,
      "call_oi": 8400,
      "put_oi": 11300,
      "call_volume": 1920,
      "put_volume": 2610,
      "call_oi_change": 350,
      "put_oi_change": -120
    },
    {
      "strike": 250.0,
      "call_gex": 96400000,
      "put_gex": -42100000,
      "net_gex": 54300000,
      "call_oi": 21500,
      "put_oi": 9200,
      "call_volume": 5480,
      "put_volume": 2050,
      "call_oi_change": 1210,
      "put_oi_change": 40
    },
    {
      "strike": 255.0,
      "call_gex": 71800000,
      "put_gex": -9600000,
      "net_gex": 62200000,
      "call_oi": 16900,
      "put_oi": 2300,
      "call_volume": 3870,
      "put_volume": 640,
      "call_oi_change": 880,
      "put_oi_change": -15
    }
  ],
  "endpoint_version": "2026.12.04",
  "data_as_of": {
    "equity_feed": "2026-12-11T15:30:00Z",
    "equity_options_feed": "2026-12-11T15:30:00Z"
  }
}
```

`gexTyped` maps these fields onto `GexResponse` (`netGex`, `gammaFlip`, `strikes` and so on). `gex` returns the same JSON as a Gson `JsonObject`.

More calls. Put the import with the Quick Start imports and run the calls inside its `main` method:

```java
import com.google.gson.JsonObject;

// Live stock quote
JsonObject quote = client.stockQuote("AAPL");
System.out.println(quote.get("lastPrice").getAsDouble());

// Black-Scholes greeks
JsonObject greeks = client.greeks(450.0, 455.0, 5.0, 0.20, "call", null, null);
System.out.println(greeks);

// Implied volatility from market price
JsonObject iv = client.iv(450.0, 455.0, 5.0, 3.50, "call", null, null);
System.out.println(iv);

// Live options screener, harvestable VRP setups (Growth+)
java.util.Map<String, Object> filters = java.util.Map.of(
    "op", "and",
    "conditions", java.util.List.of(
        java.util.Map.of("field", "regime", "operator", "eq", "value", "positive_gamma"),
        java.util.Map.of("field", "harvest_score", "operator", "gte", "value", 65)
    )
);
java.util.Map<String, Object> body = new java.util.LinkedHashMap<>();
body.put("filters", filters);
body.put("sort", java.util.List.of(java.util.Map.of("field", "harvest_score", "direction", "desc")));
body.put("select", java.util.List.of("symbol", "price", "harvest_score", "dealer_flow_risk"));
JsonObject screen = client.screener(body);
System.out.println(screen);
```

## sell-window: should you sell options today?

Option sellers get wiped out on a few bad days. sell-window tells you which days to stay out, and on the days it says sell, it hands you the trades: which expiry, which strikes and how to exit. Every session, for SPY, QQQ and IWM. More than 5 million backtests led to this one endpoint.

```java
FlashAlphaClient client = new FlashAlphaClient(System.getenv("FLASHALPHA_API_KEY"));
SellWindowResponse answer = client.sellWindowTyped("SPY");

for (SellWindowResponse.Window window : answer.windows) {
    System.out.println(window.expiry + " " + window.action); // sell, skip or unavailable
    if (window.candidates == null) continue;
    for (SellWindowResponse.Candidate trade : window.candidates) {
        System.out.println("  " + trade.structure + " " + trade.midCredit + " " + trade.exit);
    }
}
```

Each of the four windows (the same-day expiry, then the expiries closest to one week, two weeks and one month out) says `sell`, `skip` or `unavailable`. On a sell it lists the trades, with strikes, quotes and the exit rule. On a skip there is nothing to do.

| Backtest, 2018 to 2026 | Following sell-window | Selling the same trades every day |
|---|---|---|
| Max drawdown at the same trade size | $255k | $959k |
| Worst month at the same trade size | -$171k | -$307k |
| Sharpe ratio | 0.76 | 0.61 |
| Total P&L at the same max drawdown | $3.55M | $2.32M |
| Worst day at the same max drawdown | -$258k | -$385k |

Cut the risk or earn more. Keep your trade size and the deepest drawdown falls 73%. Or size up about 3.8 times, until the deepest drawdown matches, and you earn 53% more. These are two separate choices, not one result.

**Plans:** Live answers need Basic or higher through November 2026, and Growth or higher from December 1, 2026. Backtesting past sessions needs Growth or higher: Growth covers the last 12 months, Alpha the full archive. Backtest with [flashalpha-historical-java](https://github.com/FlashAlpha-lab/flashalpha-historical-java).

**Read more:** [API docs](https://flashalpha.com/docs/lab-api-strategies-sell-window?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=sell-window) | [trading guide](https://flashalpha.com/articles/complete-guide-trading-sell-window-spy-qqq-iwm?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=sell-window) | [every backtested trade](https://flashalpha.com/articles/sell-window-backtest-every-trade-2018-2026?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=sell-window) | [sell-window in depth](https://github.com/FlashAlpha-lab/flashalpha-java/blob/main/docs/sell-window.md) | [plans](https://flashalpha.com/pricing?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=sell-window) | [live forward test on Discord](https://discord.gg/UtH22J8df2)

*Backtest on SPY, QQQ and IWM, January 2018 to October 2026, at halfway fills and $1 per contract. At one contract set per signal, following it made $945,541 on 20,883 trades; selling every day made $2,321,150 on 56,975. At 3.76 times the contracts, both fell $958,924 at their deepest, and the worst month was -$642,135 against -$307,241. Past results do not guarantee future returns, and short options can lose more than the premium collected. The skip call applies to new trades, so it cannot protect open positions from a sudden shock. This is data, not investment advice.*

## Expiry impact and strike dependency (SPY, QQQ)

Two Growth+ views of how much of the current gamma concentration rests on one expiry.

- **Expiry impact** compares the current SPY or QQQ gamma distribution with the same
  captured inputs after excluding one expiry. Spot, Greeks and open interest are held
  fixed, so it measures how much of today's concentration depends on one maturity. It is
  not a forecast of post-expiry prices, dealer hedging or the next session's chain.
- **Strike dependency** attributes the gamma at one exact observed strike to its
  expiries, and names the dominant expiry. It reports concentration at that strike, not
  a support/resistance probability.

```java
FlashAlphaClient client = new FlashAlphaClient(System.getenv("FLASHALPHA_API_KEY"));

// Exclude the nearest active expiry; keep 5 rows in each impact list.
ExpiryImpactResponse ei = client.expiryImpactTyped("SPY", null, 5);
System.out.println(ei.selectedExpiry + " removed_gross_share_pct=" + ei.impact.removedGrossSharePct);
System.out.println("net_sign_changed=" + ei.impact.netSignChanged);

// Attribute the gamma at the exact 670 strike to its expiries.
StrikeDependencyResponse sd = client.strikeDependencyTyped("SPY", 670);
System.out.println("dominant_expiry=" + sd.dominantExpiry + " (" + sd.dominantExpirySharePct + "%)");
```

`data_status` is `partial` in normal operation (the open-interest vintage is unknown),
`stale` when an input predates the market-session freshness cutoff, and `unavailable`
when no contract qualifies. `reasons` carries machine codes.

## Data provenance: `data_as_of`

Every successful JSON-object response carries `data_as_of`, reporting when each upstream
feed last delivered to the node that answered, plus `endpoint_version` identifying the
deployment that produced it. Endpoints that return a bare JSON array carry it in response
headers instead - see the note at the end of this section.

```java
// GEX across all expiries needs Growth. ETFs such as SPY need Basic or higher.
GexResponse gex = client.gexTyped("SPY");

if (gex.dataAsOf != null) {
    System.out.println(gex.dataAsOf.equityOptionsFeed);  // "2026-08-25T18:48:58.204Z"
    System.out.println(gex.dataAsOf.oiFeed);             // "2026-08-24T20:00:00.000Z"  prior session's close
    System.out.println(gex.dataAsOf.node);               // "api-1"
}
System.out.println(gex.endpointVersion);                 // "2026.08.25"
```

Every response model extends `FlashAlphaResponse`, which carries `endpointVersion` and
`dataAsOf`, so the envelope is a typed member on all of them rather than a field Gson
silently discards. Both are objects, so responses predating the envelope leave them
null and still parse.

| Field | Feed | Expected cadence |
|---|---|---|
| `node` | Which node answered | Nodes hydrate independently |
| `equity_feed` | Equity and ETF spot quotes | seconds, during market hours |
| `equity_options_feed` | Equity and ETF option quotes | seconds, during market hours |
| `index_feed` | Index spot (SPX, RUT, VIX and the other index roots) | seconds, during market hours |
| `index_options_feed` | Index option quotes | seconds, during market hours |
| `futures_feed` | Futures prices | seconds, during the futures session |
| `futures_options_feed` | Futures option quotes | seconds, during the futures session |
| `flow_feed` | Classified options and stock trade tape | seconds, during market hours |
| `oi_feed` | Settled open interest | daily, dated to the prior 16:00 ET close |
| `macro_feed` | VIX, VVIX, SKEW, MOVE, SPX, Fear & Greed | minutes; reports its OLDEST component |

### How to read it

- **Check the feeds your call depends on.** A GEX call on an equity is answered from
  `equity_feed`, `equity_options_feed` and `oi_feed`. `futures_feed` being `null` in that
  response says nothing about the answer.
- **Compare against the cadence, not the clock.** `oi_feed` at the previous session's
  close is correct: settled open interest is published once per session, so on a Monday
  the newest figure that exists is Friday's. An options feed an hour behind during the
  regular session is not correct.
- **`null` means "not seen on this node", not "broken".** A node that has never been
  asked for a futures symbol has never opened that feed.
- **Spot and options are separate on purpose.** They arrive over different pipes and can
  fail independently.
- **It evidences feed activity, not per-contract freshness.** An illiquid strike may not
  have quoted for hours while its feed is healthy.
- **`data_as_of` is not `as_of`.** `as_of` is response-generation time or the newest
  contract in the payload, depending on the endpoint. `data_as_of` describes the feeds
  behind it.

### Bare-array endpoints

A bare JSON array has nowhere to put an envelope in the body, so the API sends the same
information in the `X-Data-As-Of` and `X-Endpoint-Version` response headers instead. On
the public API this applies to `GET /optionquote/{ticker}` whenever it returns more than
one contract, which is any call without all three filters (expiry, strike and type).

`optionQuoteWithMetadata` returns the rows and the envelope together:

```java
// Option quotes need Growth or higher.
OptionQuotes result = client.optionQuoteWithMetadata("SPY");

System.out.println(result.quotes.size());                 // every contract in the chain
System.out.println(result.meta.endpointVersion);          // read from X-Endpoint-Version
if (result.meta.dataAsOf != null) {
    System.out.println(result.meta.dataAsOf.equityOptionsFeed);  // read from X-Data-As-Of
}
```

With all three filters the API returns one object, which carries the envelope in its body.
`optionQuoteWithMetadata(ticker, expiry, strike, type)` accepts both shapes and returns a
list either way.

The untyped `optionQuote(...)` returns a `JsonObject`, which cannot hold an array. On an
array response it throws a `FlashAlphaException` that names `optionQuoteWithMetadata`.

A malformed or absent `X-Data-As-Of` header leaves `result.meta.dataAsOf` null instead of
failing the call. Provenance is diagnostic, so losing it should not turn a good response
into an error.

Full reference: [flashalpha.com/docs/lab-api-overview#response-envelope](https://flashalpha.com/docs/lab-api-overview?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=data-as-of#response-envelope) and the
methodology whitepaper at [flashalpha.com/methodology#freshness-reporting](https://flashalpha.com/methodology?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=data-as-of#freshness-reporting).
## Authentication

All endpoints (except `/health` and `/v1/surface/{symbol}`) require an API key, which
is passed in the `X-Api-Key` HTTP request header. Obtain your key at
[flashalpha.com](https://flashalpha.com/?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=authentication).

Set it as an environment variable and read it at runtime — never hard-code secrets in
source files.

## Error handling

All errors extend `FlashAlphaException` (a `RuntimeException`). Catch the specific
subclass you care about:

```java
import com.flashalpha.*;
import com.google.gson.JsonObject;

public class ErrorHandling {
    // Thread.sleep can throw InterruptedException, so main declares throws Exception.
    public static void main(String[] args) throws Exception {
        FlashAlphaClient client = new FlashAlphaClient(System.getenv("FLASHALPHA_API_KEY"));

        try {
            JsonObject gex = client.gex("SPY"); // GEX across all expiries needs Growth
        } catch (AuthenticationException e) {
            // HTTP 401 — invalid or missing API key
            System.err.println("Bad key: " + e.getMessage());
        } catch (TierRestrictedException e) {
            // HTTP 403 — endpoint requires a higher plan
            System.err.printf("Need %s, have %s%n", e.getRequiredPlan(), e.getCurrentPlan());
        } catch (NotFoundException e) {
            // HTTP 404 — symbol or resource not found
        } catch (RateLimitException e) {
            // HTTP 429 — slow down; retry after e.getRetryAfter() seconds
            Thread.sleep(e.getRetryAfter() * 1000L);
        } catch (ServerException e) {
            // HTTP 5xx — server-side error
        } catch (FlashAlphaException e) {
            // Catch-all for any other API error
            System.err.println("Status " + e.getStatusCode() + ": " + e.getMessage());
        }
    }
}
```

## API methods

All methods return `com.google.gson.JsonObject`.

### Market data

| Method | Description | Plan |
|--------|-------------|------|
| `stockQuote(ticker)` | Live stock quote (bid/ask/mid/last) | Any |
| `optionQuote(ticker)` | Option quotes with greeks for all contracts. The API returns an array here, so use `optionQuoteWithMetadata(ticker)` | Growth+ |
| `optionQuote(ticker, expiry, strike, type)` | One contract when all three filters are set | Growth+ |
| `optionQuoteWithMetadata(ticker)` | Every option quote for a ticker as a list, plus the response envelope | Growth+ |
| `optionQuoteWithMetadata(ticker, expiry, strike, type)` | Filtered option quotes as a list, plus the response envelope | Growth+ |
| `surface(symbol)` | Volatility surface grid | Public |
| `surfaceSvi(symbol)` | SVI-fitted vol surface — calibrated `(a, b, rho, m, sigma)` params, per-expiry forward, ATM total variance and ATM IV | Alpha+ |
| `stockSummary(symbol)` | Comprehensive stock summary | Any |

### Historical data

| Method | Description | Plan |
|--------|-------------|------|
| `historicalStockQuote(ticker, date, time)` | Minute-by-minute historical stock quotes | Growth+ |
| `historicalOptionQuote(ticker, date, time, expiry, strike, type)` | Historical option quotes | Growth+ |

### Exposure analytics

| Method | Description | Plan |
|--------|-------------|------|
| `gex(symbol)` | Gamma exposure by strike | Any |
| `gex(symbol, expiration, minOi)` | Gamma exposure with filters | Any |
| `dex(symbol)` | Delta exposure by strike | Basic+ |
| `dex(symbol, expiration)` | Delta exposure filtered by expiration | Basic+ |
| `vex(symbol)` | Vanna exposure by strike | Basic+ |
| `vex(symbol, expiration)` | Vanna exposure filtered by expiration | Basic+ |
| `chex(symbol)` | Charm exposure by strike | Basic+ |
| `chex(symbol, expiration)` | Charm exposure filtered by expiration | Basic+ |
| `exposureLevels(symbol)` | Key support/resistance levels | Any |
| `exposureSummary(symbol)` | Full GEX/DEX/VEX/CHEX + hedging summary | Growth+ |
| `narrative(symbol)` | Verbal narrative analysis of exposure | Growth+ |
| `zeroDte(symbol)` | Real-time 0DTE analytics | Growth+ |
| `zeroDte(symbol, strikeRange)` | 0DTE analytics with custom strike range | Growth+ |
| `zeroDte(symbol, strikeRange, expiry)` | 0DTE analytics for a specific expiry | Growth+ |
| `maxPain(symbol)` | Max pain analysis with dealer alignment, pain curve, pin probability | Basic+ |
| `maxPain(symbol, expiration)` | Max pain for a single expiry | Basic+ |
| `exposureSheet(symbol[, expiration, minOi])` | Unified per-strike sheet — GEX/DEX/VEX/CHEX + DAG, chain totals, Line-in-the-Sand inflection strike, gamma peaks, OPEX / triple-witching flags | Growth+ |
| `exposureTermStructure(symbol)` | Net GEX/DEX/VEX/CHEX aggregated by DTE bucket and rolled up per expiry | Growth+ |
| `expiryImpact(symbol[, expiry, limit])` | Gamma concentration with one expiry excluded (SPY/QQQ) | Growth+ |
| `strikeDependency(symbol, strike)` | One exact strike's gamma attributed to its expiries (SPY/QQQ) | Growth+ |
| `exposureBasket(symbols[, weights])` | Weighted cross-symbol exposure basket — aggregate net GEX/DEX/VEX/CHEX across up to 50 symbols | Growth+ |
| `oiDiff(symbol[, topN])` | Day-over-day open-interest deltas, top-N changes by magnitude, call/put aggregate totals | Growth+ |

### Flow (live, simulation-aware) — Growth+ (raw tape, unusual-flow signals, OI simulator state & the full live bundle are Alpha)

Each method has a strongly-typed `*Typed` variant (e.g. `flowLevelsTyped`).

| Method | Description |
|--------|-------------|
| `flowLevels(symbol[, expiry])` | Live gamma flip / call & put walls / max pain |
| `flowPinRisk(symbol[, expiry])` | 0DTE pin-risk score + component breakdown |
| `flowSummary(symbol[, expiry])` | At-a-glance flow direction + headline GEX shift |
| `flowOi(symbol[, expiry])` | Open-interest simulator state (official vs intraday) |
| `flowGex(symbol[, expiry])` | Live (flow-adjusted) GEX + per-strike profile |
| `flowDex(symbol[, expiry])` | Live (flow-adjusted) DEX + per-strike profile |
| `flowDealerRisk(symbol[, expiry])` | Settled-vs-live dealer GEX/DEX + flow adjustment |
| `flowLive(symbol[, expiry])` | Everything-at-once live flow bundle |
| `flowSignals(symbol, minScore, intent, structure, windowMinutes, limit, expiry)` | Scored, classified unusual-flow feed (block/sweep, intent, 0-100 score) |
| `flowSignalsSummary(symbol, windowMinutes, expiry)` | Net bullish/bearish + opening/closing premium roll-up + top 10 signals |
| `flowOptionRecent(symbol, limit, expiry)` | Recent option trades, newest-first |
| `flowOptionSummary(symbol, expiry)` | Per-underlying option-flow aggregates |
| `flowOptionBlocks(symbol, minSize, expiry)` | Large option prints (`size >= minSize`) |
| `flowOptionHistory(symbol, minutes, expiry)` | Per-minute option-flow buckets |
| `flowOptionCumulative(symbol, minutes, expiry)` | Cumulative option net-flow series |
| `flowStockRecent(symbol, limit)` | Recent stock trades, newest-first |
| `flowStockSummary(symbol)` | Per-symbol stock-flow aggregates |
| `flowStockBlocks(symbol, minSize)` | Large stock prints (`size >= minSize`) |
| `flowStockHistory(symbol, minutes)` | Per-minute stock-flow buckets w/ OHLC |
| `flowStockCumulative(symbol, minutes)` | Cumulative stock net-flow series |
| `flowStockBars(symbol, resolution[, minutes])` | Per-resolution stock-flow OHLC bars (`1s/1m/5m/15m/30m/1h/4h`) |
| `flowDealerPremium(symbol[, windowMinutes, expiry])` | Full-tape Net Dealer Premium roll-up over a window |
| `flowOptionsLeaderboard(n, windowMinutes)` | Cross-symbol option-flow leaderboard |
| `flowOptionsOutliers(limit, minTrades, windowMinutes)` | Cross-symbol option-flow outliers |
| `flowStocksLeaderboard(n, windowMinutes)` | Cross-symbol stock-flow leaderboard |
| `flowStocksOutliers(limit, minTrades, windowMinutes)` | Cross-symbol stock-flow outliers |

### Pricing and position sizing

| Method | Description | Plan |
|--------|-------------|------|
| `greeks(spot, strike, dte, sigma, type, r, q)` | Full BSM greeks (1st/2nd/3rd order) | Any |
| `iv(spot, strike, dte, price, type, r, q)` | Implied volatility from market price | Any |
| `kelly(spot, strike, dte, sigma, premium, mu, type, r, q)` | Kelly criterion position sizing | Growth+ |

### Volatility analytics

| Method | Description | Plan |
|--------|-------------|------|
| `volatility(symbol)` | Term structure, skew, realized vs implied | Growth+ |
| `advVolatility(symbol)` | SVI, variance surface, arbitrage detection | Alpha+ |
| `liquidity(symbol)` | Per-expiry execution / liquidity score (0-100) — ATM bid-ask spread %, OI-weighted spread %, ATM OI depth, best/worst expiry | Growth+ |
| `skewTerm(symbol)` | Skew term structure — ATM IV, 25Δ / 10Δ wing IVs, `skew_25d`, `risk_reversal_25d`, `butterfly_25d`, `tail_convexity` | Growth+ |
| `spotVolCorrelation(symbol)` | Rolling spot-vol correlation (empirical leverage / spot-vol-beta) | Growth+ |
| `dispersion(index, symbols[, weights, horizonDays])` | Implied-vs-realized dispersion / vol-arb between index and constituent basket, per-constituent contribution | Alpha+ |
| `expectedMove(symbol[, expiry])` | Straddle-implied expected move per expiry from ATM IV | Basic+ |
| `realizedVolatility(symbol)` | Range-based realized vol over 10 / 20 / 30-day windows — close-to-close, Parkinson, Garman-Klass, Rogers-Satchell, Yang-Zhang | Alpha+ |
| `volatilityForecast(symbol[, dist])` | Conditional vol forecasts — EWMA (λ=0.94), HAR-RV, GARCH(1,1) MLE with persistence, half-life, and multi-horizon forecast path | Alpha+ |

### Variance risk premium (VRP)

| Method | Description | Plan |
|--------|-------------|------|
| `vrp(symbol)` | Variance risk premium — IV-vs-RV spread, directional skew, GEX-conditioned harvest scores, short-vol strategy scores, term VRP curve | Alpha+ |
| `vrp(symbol, date)` | Point-in-time VRP for a specific historical date | Alpha+ |
| `vrpHistory(symbol[, days])` | Trailing series of daily VRP snapshots | Alpha+ |

### Strategy signals

Ten decision-grade strategy signals sharing the `StrategyDecisionResponse` envelope (recommendation, conviction, rationale, suggested structure). Each has a `*Typed` variant.

| Method | Description | Plan |
|--------|-------------|------|
| `strategyFlowAnomaly(symbol[, expiry])` | Directional flow-anomaly signal | Growth+ |
| `strategyExpiryPositioning(symbol[, expiry, minOpenInterest, wingWidth])` | OPEX pin / expiry-positioning signal | Basic+ |
| `strategyZeroDte(symbol[, expiry, minOpenInterest, wingWidth])` | 0DTE range-compression signal | Growth+ |
| `strategyDealerRegime(symbol[, expiry])` | Dealer gamma-regime signal | Growth+ |
| `strategyVolCarry(symbol[, expiry, minOpenInterest, targetShortDelta, maxWidth, minCredit])` | Vol-carry / VRP harvest signal | Alpha+ |
| `strategyYieldEnhancement(symbol[, expiry, targetDelta, minOpenInterest, structure, excludeEarningsBeforeExpiry])` | Covered-call / cash-secured-put yield signal | Growth+ |
| `strategySurfaceAnomaly(symbol[, expiry])` | SVI surface-anomaly signal | Alpha+ |
| `strategySkew(symbol[, expiry])` | 25-delta skew signal | Growth+ |
| `strategyTermStructure(symbol)` | ATM term-structure signal | Growth+ |
| `strategyTailPricing(symbol[, expiry])` | Downside-tail-pricing signal | Growth+ |
| `sellWindow(symbol)` / `sellWindowTyped(symbol)` | sell-window: should you sell options today? Sell or skip per expiry, with the trades to place (SPY, QQQ, IWM) | Basic+ through Nov 2026, then Growth+ |

### Earnings

| Method | Description | Plan |
|--------|-------------|------|
| `earningsCalendar([days, symbols, importance])` | Upcoming earnings calendar over a forward window | Growth+ |
| `earningsExpectedMove(symbol)` | Straddle-implied earnings expected move | Growth+ |
| `earningsHistory(symbol[, limit])` | Historical post-earnings move history | Growth+ |
| `earningsIvCrush(symbol)` | Earnings IV-crush profile | Growth+ |
| `earningsVrp(symbol)` | Earnings variance-risk-premium read | Alpha+ |
| `earningsDealerPositioning(symbol)` | Earnings dealer-positioning read | Alpha+ |
| `earningsStrategies(symbol)` | Suggested earnings option structures | Alpha+ |
| `earningsScreener([sort, limit, days, minImportance])` | Rank upcoming earnings (e.g. `vrp_richest`) | Growth+ |

### Structures (multi-leg, pure math)

POST endpoints — no symbol resolution; supply legs via `StructureRequest` / `StructureGreeksRequest` (`StructureLeg.pnlLeg(...)` / `StructureLeg.greeksLeg(...)`).

| Method | Description | Plan |
|--------|-------------|------|
| `structurePnl(request)` | At-expiry P&L curve, breakevens, max profit/loss for an arbitrary multi-leg structure | Basic+ |
| `structureGreeks(request)` | Aggregate Black-Scholes greeks across a multi-leg position (per-leg expiry + IV) | Basic+ |

### Zero-DTE flow

| Method | Description | Plan |
|--------|-------------|------|
| `flowZeroDteSnapshot(symbol)` | Intraday 0DTE flow snapshot + net `flow_direction` | Growth+ |
| `flowZeroDteSeries(symbol[, bar, minutes])` | Intraday 0DTE bucketed-flow time series | Growth+ |
| `flowZeroDteHedgeFlow(symbol[, side, bar, minutes])` | Intraday 0DTE dealer hedge-flow series | Growth+ |
| `flowZeroDteHeatmap(symbol[, metric, mode, bar, minutes])` | Intraday 0DTE strike × time heatmap | Alpha+ |
| `flowZeroDteStrikeFlow(symbol[, bar, minutes])` | Intraday 0DTE per-strike flow | Growth+ |

### Macro and universe

| Method | Description | Plan |
|--------|-------------|------|
| `vixState()` | Composite VIX-state read (level, regime, term structure) | Growth+ |
| `universe([sort, limit])` | Curated tier-1 / tier-2 symbol directory | Public |

### Screener

| Method | Description | Plan |
|--------|-------------|------|
| `screener(body)` | Live options screener — filter / rank symbols by GEX, VRP, IV, greeks, harvest scores, and custom formulas | Growth+ |

v1.1 adds screenable fields covering the new analytics: `expected_move`, `liquidity_score`, `skew_25d`, `risk_reversal_25d`, `butterfly_25d`, `tail_convexity`, `spot_vol_corr`, `oi_diff_call`, `oi_diff_put`, `vix_state`, plus the per-strike `exposure_sheet` columns — combinable with existing `regime`, `harvest_score`, `dealer_flow_risk`, `vrp_regime`, `atm_iv`, `net_gex`, and `term_state` fields.

### Reference data

| Method | Description | Plan |
|--------|-------------|------|
| `tickers()` | All available stock tickers | Any |
| `options(ticker)` | Option chain metadata (expirations + strikes) | Any |
| `symbols()` | Currently queried symbols with live data | Any |

### Account and system

| Method | Description | Plan |
|--------|-------------|------|
| `account()` | Account info and quota usage | Any |
| `health()` | API health check | Public |

## Futures (CME)

FlashAlpha serves the full options-analytics stack for **CME futures** across six complexes - equity index (`ES=F`, `NQ=F`, `RTY=F`, `YM=F`, `MES=F`, `MNQ=F`), metals (`GC=F` gold, `SI=F` silver), energy (`CL=F` crude oil, `NG=F` natural gas), the Treasury curve (`ZT=F`, `ZF=F`, `ZN=F`, `TN=F`, `ZB=F`, `UB=F`), grains (`ZC=F` corn, `ZS=F` soybeans, `ZW=F` wheat) and crypto (`BTC=F` bitcoin). Options-on-futures are priced with **Black-76** (forward-priced) and each root carries its own CME contract multiplier, so notionals and dollar gamma are in real dollars. Note the quote conventions: Treasuries are quoted in points of par and grains in cents, so their multipliers are the contract size divided by 100. Everything that works for an equity works for futures: gamma exposure (GEX), DEX, VEX, CHEX, key levels, max pain, the IV surface, exposure summary, narrative, and live flow.

```java
// Gamma exposure for the E-mini S&P 500 future
JsonObject gex = client.gex("ES=F");
System.out.println(gex);
```

Use the `=F` suffix - bare `ES`/`NQ` are equities, not futures. In raw REST paths URL-encode the `=` as `%3D` (e.g. `GET /v1/exposure/gex/GC%3DF`); SDK methods take the plain string `"GC=F"`. Futures symbols require the Growth plan or higher. Historical replay for futures is coming; live analytics are available now.

## Running tests

```bash
# Unit tests only (no API key required)
mvn test -Dtest=ClientTest

# Integration tests (requires live API key)
export FLASHALPHA_API_KEY=your_key_here
mvn test -Dtest=IntegrationTest

# All tests
mvn test
```

## Building from source

```bash
git clone https://github.com/FlashAlpha-lab/flashalpha-java.git
cd flashalpha-java
mvn package
```

## License

MIT. See [LICENSE](LICENSE).

## Other SDKs

| Language | Package | Repository |
|----------|---------|------------|
| Python | `pip install flashalpha` | [flashalpha-python](https://github.com/FlashAlpha-lab/flashalpha-python) |
| JavaScript | `npm i flashalpha` | [flashalpha-js](https://github.com/FlashAlpha-lab/flashalpha-js) |
| .NET | `dotnet add package FlashAlpha` | [flashalpha-dotnet](https://github.com/FlashAlpha-lab/flashalpha-dotnet) |
| Go | `go get github.com/FlashAlpha-lab/flashalpha-go` | [flashalpha-go](https://github.com/FlashAlpha-lab/flashalpha-go) |
| MCP | Claude / LLM tool server | [flashalpha-mcp](https://github.com/FlashAlpha-lab/flashalpha-mcp) |

## Links

- [FlashAlpha](https://flashalpha.com/?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=links) — API keys, docs, pricing
- [API Documentation](https://flashalpha.com/docs/lab-api-overview?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java&utm_content=links)
- [Examples](https://github.com/FlashAlpha-lab/flashalpha-examples) — runnable tutorials
- [GEX Explained](https://github.com/FlashAlpha-lab/gex-explained) — gamma exposure theory and code
- [TradingView GEX by FlashAlpha](https://github.com/FlashAlpha-lab/tradingview-gex-flashalpha) - call wall, put wall, gamma flip and max pain on a live candlestick chart
- [0DTE Options Analytics](https://github.com/FlashAlpha-lab/0dte-options-analytics) — 0DTE pin risk, expected move, dealer hedging
- [Volatility Surface Python](https://github.com/FlashAlpha-lab/volatility-surface-python) — SVI calibration, variance swap, skew analysis
- [Awesome Options Analytics](https://github.com/FlashAlpha-lab/awesome-options-analytics) — curated resource list

## What the paid tiers unlock

A Free key covers single-expiry GEX on stocks such as AAPL. It also covers key levels,
the BSM Greeks/IV calculator and stock quotes. Paid tiers add:

- **DEX, VEX (vanna) and CHEX (charm) exposure, plus max pain** — from the **Basic tier**
  ($79/mo), with ETF and index symbols.
- **Full-chain GEX, 0DTE, flow analytics and the last 12 months of historical replay** — from the **Growth tier** ($299/mo).
- **The full point-in-time archive since 2017, SVI vol surfaces, VRP analytics, higher-order Greeks**,
  unlimited — the **Alpha tier** ($1,499/mo). FlashAlpha is one of the only
  public APIs publishing aggregate vanna and charm exposure across the full universe, with
  no look-ahead and no training-serving skew.

Built for quants, prop desks, and vol funds. See the full picture and get a key:
**[flashalpha.com/for-quant-teams](https://flashalpha.com/for-quant-teams?utm_source=github&utm_medium=readme&utm_campaign=repo-flashalpha-java)**
