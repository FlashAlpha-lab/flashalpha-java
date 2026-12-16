# Changelog

All notable changes to the FlashAlpha Java SDK are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/), and this
project adheres to [Semantic Versioning](https://semver.org/).

## Unreleased

### Fixed
- **Array responses from `/optionquote` no longer throw `IllegalStateException`.**
  `handleResponse` called `getAsJsonObject()` on every 200 response, which fails on a
  JSON array, so an `optionQuote` call without all three filters failed with an opaque
  cast error. The untyped accessors now throw a `FlashAlphaException` that names
  `optionQuoteWithMetadata`.
- **A plain I/O failure no longer sets the thread's interrupt flag.** The request helpers
  caught `IOException` and `InterruptedException` together and called
  `Thread.currentThread().interrupt()` for both. Only an interrupted request sets the
  flag now.

### Added
- **`optionQuoteWithMetadata(ticker[, expiry, strike, type])`** returns an `OptionQuotes`
  holder with every quote and a `ResponseMeta` carrying `endpointVersion` and `dataAsOf`.
  An array body has nowhere to hold the envelope, so the API sends it in the
  `X-Endpoint-Version` and `X-Data-As-Of` headers, and this method reads it from there.
  With all three filters the API returns one object, and the envelope is read from its
  body.
- `ResponseMeta` and `OptionQuotes`. A malformed or absent `X-Data-As-Of` header leaves
  `dataAsOf` null instead of failing the call.

## 1.5.0 - 2026-11-19

### Added
- **expiry impact** (`client.expiryImpactTyped(symbol[, expiry, limit])`, returns `ExpiryImpactResponse`) for `GET /v1/exposure/expiry-impact/{symbol}`: Compares the current SPY or QQQ gamma distribution with the same captured inputs after excluding one expiry. Requires Growth or higher.
- **strike dependency** (`client.strikeDependencyTyped(symbol, strike)`, returns `StrikeDependencyResponse`) for `GET /v1/exposure/strike-dependency/{symbol}`: Attributes the gamma at one exact observed SPY or QQQ strike to its expiries: does the level depend on a single maturity? Requires Growth or higher.

## 1.4.0 - 2026-11-06

### Added
- **sell-window** (`client.sellWindowTyped(symbol)`) for `GET /v1/strategies/sell-window/{symbol}`: should you sell options today? `sell`, `skip` or `unavailable` for four listed expiries on SPY, QQQ and IWM, with the trades to place on a sell (strikes, quotes, exit rule). More than 5 million backtests led to this endpoint. Live answers need Basic or higher through November 2026, and Growth or higher from December 1, 2026. Backtesting any past session needs Alpha or higher.
- **`SellWindowResponse`** with typed windows, candidates and legs. It has its own shape, not the strategy decision envelope.
- `docs/sell-window.md`, a full reference with the backtest, FAQ and links.

## 1.3.0 - 2026-08-25

### Added
- **`data_as_of` response envelope.** Every successful response now carries
  `data_as_of`, reporting when each upstream feed last delivered to the node that
  answered: equity and index spot, their option chains, futures and futures
  options, the classified trade tape, settled open interest, and the macro series,
  each reported separately because they arrive over different pipes and fail
  independently. `endpoint_version` identifies the deployment that produced the
  response.
- **`DataAsOf`** model and a `FlashAlphaResponse` base carrying `endpointVersion`
  and `dataAsOf`. All 75 response models now extend it, so the envelope is a typed
  member rather than a field Gson silently discards. Gson reflects over the full
  class hierarchy, so the wire shape is unchanged; both members are objects, so
  responses predating the envelope leave them null and still parse.

### Notes
- Read each feed against its own cadence rather than against `as_of`. Settled open
  interest dated to the previous session's close is correct, since it is published
  once per session; an options feed an hour behind during the regular session is
  not.
- A `null` means that node has not seen that feed, not that it is broken.
- The field evidences that a feed delivered recently. It does not assert that every
  contract in a chain is equally current.
- Endpoints returning a bare JSON array carry the same information in the
  `X-Data-As-Of` and `X-Endpoint-Version` response headers.

## 1.2.1 - 2026-06-22

Documentation alignment plus typed-model catch-up. Fully back-compatible — no existing
method signatures changed and the untyped `JsonObject` methods are untouched.

### Added

- **Typed wrappers for the remaining analytics families** — parallel `*Typed(...)`
  accessors and response classes for endpoints that previously returned only a raw
  `JsonObject`, bringing Java to full typed parity with the other SDKs:
  - Earnings (×8): `earningsCalendarTyped`, `earningsExpectedMoveTyped`,
    `earningsHistoryTyped`, `earningsIvCrushTyped`, `earningsVrpTyped`,
    `earningsDealerPositioningTyped`, `earningsStrategiesTyped`, `earningsScreenerTyped`.
  - `dispersionTyped` → `DispersionResponse`, `spotVolCorrelationTyped` →
    `SpotVolCorrelationResponse`, `vixStateTyped` → `VixStateResponse`,
    `universeTyped` → `UniverseResponse`, `flowDealerPremiumTyped` →
    `FlowDealerPremiumResponse`.
- `UniverseResponse.UniverseSymbol` exposes the per-symbol `has_0dte` flag for
  discovering the daily-0DTE basket.

### Changed

- Document the CME equity-index futures serving convention (`ES=F` / `NQ=F` and the
  micro variants) and correct tier labels to match canonical pricing.

## 1.2.0 - 2026-06-15

### Added

- 0DTE flow leaderboard endpoint and a snapshot expiry parameter.

## 1.1.0 - 2026-06-08

Major endpoint-parity release. Adds whole new analytics families and back-compatible
parameter extensions. No existing public method signatures changed.

### Added

- **Strategy Signals (×10)** — one named method per discretionary options strategy,
  all returning the shared `StrategyDecisionResponse` decision envelope (decision,
  0-100 score, ranked best structures, why / avoid-if rationale, risk flags, data
  quality): `strategyFlowAnomaly`, `strategyExpiryPositioning`, `strategyZeroDte`,
  `strategyDealerRegime`, `strategyVolCarry`, `strategyYieldEnhancement`,
  `strategySurfaceAnomaly`, `strategySkew`, `strategyTermStructure`,
  `strategyTailPricing` (each with a `*Typed` variant).
- **Earnings analytics (×8)** — `earningsCalendar`, `earningsExpectedMove`,
  `earningsHistory`, `earningsIvCrush`, `earningsVrp`, `earningsDealerPositioning`,
  `earningsStrategies`, `earningsScreener`.
- **Multi-leg Structures (×2, POST, pure-math)** — `structurePnl` /
  `structurePnlTyped` (at-expiry P&L curve, breakevens, max profit/loss) and
  `structureGreeks` / `structureGreeksTyped` (aggregate position Greeks). New
  request/response types: `StructureLeg`, `StructureRequest`,
  `StructureGreeksRequest`, `StructurePnlResponse`, `StructureGreeksResponse`.
- **Zero-DTE Flow (×5)** — intraday 0DTE flow: `flowZeroDteSnapshot`,
  `flowZeroDteSeries`, `flowZeroDteHedgeFlow`, `flowZeroDteHeatmap`,
  `flowZeroDteStrikeFlow`.
- **Dispersion / vol-arb** — `dispersion` (implied-vs-realized correlation between an
  index and a constituent basket).
- **Liquidity** — `liquidity` / `liquidityTyped` (per-expiry options execution score)
  via `LiquidityResponse`.
- **Skew term structure** — `skewTerm` / `skewTermTyped` (25Δ / 10Δ skew, risk
  reversal, butterfly, tail convexity) via `SkewTermResponse`.
- **Spot-vol correlation** — `spotVolCorrelation`.
- **VIX state** — `vixState` (composite macro VIX regime read).
- **Universe** — `universe` (curated tier-1 / tier-2 symbol directory).
- **SVI surface** — `surfaceSvi` / `surfaceSviTyped` via `SurfaceSviResponse`.
- **Expected move** — `expectedMove` / `expectedMoveTyped` via `ExpectedMoveResponse`.
- **VRP history** — `vrpHistory` (trailing daily VRP series).
- **Exposure sheet / term-structure / basket / OI-diff** — `exposureSheet`,
  `exposureTermStructure`, `exposureBasket`, `oiDiff` (each with a `*Typed`
  variant) via `ExposureSheetResponse`, `ExposureTermStructureResponse`,
  `ExposureBasketResponse`, `OiDiffResponse`.
- **Dealer premium** — `flowDealerPremium` (full-tape Net Dealer Premium roll-up).
- **Flow stock bars** — `flowStockBars` (per-resolution stock-flow OHLC bars).
- **Screener fields** — `screenerFields` (selectable / filterable field catalogue).

### Changed

- `zeroDte` gained a back-compatible overload accepting an `expiry`:
  `zeroDte(symbol, strikeRange, expiry)` (and `zeroDteTyped(symbol, strikeRange, expiry)`).
  The existing `zeroDte(symbol)` and `zeroDte(symbol, strikeRange)` overloads are
  unchanged.
- `vrp` gained a back-compatible overload accepting a point-in-time `date`:
  `vrp(symbol, date)` (and `vrpTyped(symbol, date)`). The existing `vrp(symbol)`
  overload is unchanged.

## 1.0.1 - 2025-05-21

### Added

- Live Flow API tier — 24 simulation-aware `flow*` endpoints plus scored flow
  signals (`flowSignals`, `flowSignalsSummary`).

## 1.0.0

- Initial general-availability release.
