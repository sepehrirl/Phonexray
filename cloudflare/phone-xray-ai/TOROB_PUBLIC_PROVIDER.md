# Torob Public Price Provider (experimental)

PhoneXray 1.3.0 uses a provider adapter boundary:

`PriceProvider → TorobPublicAdapter → structured Toman response`

## Observed endpoints

The implementation currently reads the following undocumented Torob web-app endpoints:

- `GET https://api.torob.com/v4/base-product/search/?q=Samsung%20Galaxy%20A15%204G%206GB%20RAM%20128GB&page=0&size=20&sort=-supply&source=torob_search`
- `GET https://api.torob.com/v4/base-product/sellers/?prk=<random_key>&page=0&size=30`

These routes are not a published stable developer API. They are observed endpoints used by Torob's public website and may change, reject automated traffic, or become unavailable without notice. No authentication, account cookies, or personal identifiers are sent. PhoneXray does not solve CAPTCHAs, evade blocks, or retry around anti-bot responses.

## Matching policy

A result is eligible only when all of the following are present in the Torob product title:

- Brand (with a small, explicit Persian/English alias map)
- Complete model phrase
- Exact RAM capacity
- Exact internal storage capacity

If no result or more than one exact product remains, the endpoint returns `new_price: null`. It never chooses the first ranked near-match. Capacity values must come from explicit installed-capacity diagnostics fields; available/free RAM or used storage are not valid substitutes.

Seller offers with non-positive prices, missing shop names, explicitly unreliable prices, unavailable stock, non-Torob URLs, or used/refurbished markers are discarded. Prices are treated as Toman, matching the observed Torob response convention.

## Cache and rate limits

- Successful exact-variant price results are cached with Cloudflare Cache API for 30 minutes.
- The Worker market endpoint shares the existing per-client request limiter.
- Upstream requests are GET-only, bounded to one search and one seller request, and are not retried.
- HTTP 403/429/490, anti-bot HTML, malformed JSON, and network failures return no estimate.

## Response

The response includes the exact query, matched Torob product, source shop names, prices, Torob URLs, fetch timestamp, confidence estimate, and a Persian disclaimer. The confidence value is a heuristic about listing coverage and matching, not a statistical guarantee.

## Legal and operational note

This is an unofficial integration against undocumented public endpoints. Public accessibility is not a grant of permission for unlimited reuse or redistribution. Review Torob's current terms and applicable rules before public rollout. Keep this adapter isolated so it can be disabled or replaced with a provider that grants explicit API access.
