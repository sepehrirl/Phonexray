# Digikala public market-price fallback

PhoneXray's Iran-only new-phone price lookup uses a provider chain:

1. Torob's public, undocumented endpoints are tried first.
2. If Torob is blocked, unavailable, or has no exact match, Digikala's public product search is tried.

## Digikala endpoints

- Search: `https://api.digikala.com/v1/search/?q=<query>&page=1`
- Product details: `https://api.digikala.com/v2/product/<product-id>/`

These are public web endpoints, not a supported commercial API contract. Their response shapes, availability, access policies and terms may change. The adapter uses GET only, a bounded response size and request timeout, and does not send account credentials, cookies, device identifiers, or personal data.

## Exact-match rules

- Brand, model, RAM and internal storage must all be explicitly matched.
- Ambiguous duplicate matches are rejected rather than selecting the first ranked result.
- Known Samsung model codes require the exact code to appear in the product-details response.
- Out-of-stock or missing-price products are not converted into estimates.
- Digikala reports prices in Rial; PhoneXray converts to Toman by dividing by ten.
- A single Digikala product listing is shown as one observed offer, not as a multi-shop market average.
- Product links are restricted to HTTPS Digikala product pages.

## Cache and privacy

Successful exact matches are cached for 30 minutes. Failed or ambiguous results are not cached. Only brand, model, RAM and storage are sent to the public provider endpoints after the user consents in the app. No unique device ID or personal data is sent.

## Operational limitation

A successful Worker health/status response means the PhoneXray route is deployed; it does not guarantee that Digikala will return a result for every model or region. The UI must report unavailable data honestly and must never fabricate a price.

## References

- Digikala public search endpoint and product details endpoint are documented in community-maintained integration references; they are not official stable API documentation.
- Confirm every observed listing's current price and availability on the Digikala product page.
