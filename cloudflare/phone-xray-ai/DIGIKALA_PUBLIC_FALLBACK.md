# Digikala public market-price fallback

PhoneXray's Iran-only new-phone price lookup uses a layered provider chain:

1. The Worker tries Torob first, then Digikala if Torob is unavailable or has no exact match.
2. If the Worker cannot return an exact listing, the Android app makes one read-only request to Digikala's public API directly from the device network. This avoids depending on the Worker's outbound route; it does not solve or bypass anti-bot challenges.

## Digikala endpoints

- Search: `https://api.digikala.com/discovery/api/v2/search?q=<query>&columns_per_page=2`
- Product details: `https://api.digikala.com/product/v1/products/<product-id>/`

These are public web endpoints, not a supported commercial API contract. The previous `/v1/search/`, `/v1/autocomplete/`, and `/v2/product/{id}/` paths have been retired or changed; Digikala moved search to its Discovery API and product details to the `product/v1` namespace. Their response shapes, availability, access policies and terms may change. The adapter reads only the `vertical_product_listing` widget and ignores sponsored-product widgets. It uses GET only, a bounded response size and request timeout, and does not send account credentials, cookies, device identifiers, or personal data.

## Exact-match rules

- Brand, model, RAM and internal storage must all be explicitly matched.
- Ambiguous duplicate matches are rejected rather than selecting the first ranked result.
- Known Samsung model codes require the exact code to appear in the product-details response.
- Out-of-stock or missing-price products are not converted into estimates.
- Digikala reports prices in Rial; PhoneXray converts to Toman by dividing by ten.
- A single Digikala product listing is shown as one observed offer, not as a multi-shop market average.
- Product links are restricted to HTTPS Digikala product pages.

## Cache and privacy

Successful exact matches returned by the Worker are cached for 30 minutes. Failed or ambiguous results are not cached. Only brand, model, RAM and storage are sent to the public provider endpoints after the user consents in the app. If the Worker has no exact result, the same fields are sent directly from the Android device to Digikala. No unique device ID or personal data is sent.

## Operational limitation

A successful Worker health/status response means the PhoneXray route is deployed; it does not guarantee that either marketplace will return a result for every model or region. Digikala may redirect or deny requests from some server networks. The Android fallback uses normal public access only; if Digikala presents a block or challenge, PhoneXray stops and reports unavailable data rather than bypassing it. The UI must never fabricate a price.

## References

- Digikala public search endpoint and product details endpoint are documented in community-maintained integration references; they are not official stable API documentation.
- Confirm every observed listing's current price and availability on the Digikala product page.
