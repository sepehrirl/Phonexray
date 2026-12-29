# Iran device market data adapter

The PhoneXray Worker exposes `POST /v1/device-value/market`. It never invents or estimates a price when no market feed is available.

## Request

```json
{
  "modelKey": "samsung-sm-a155f-128gb",
  "modelLabel": "Samsung Galaxy A15 4G 128GB"
}
```

The Worker fixes the market and currency to `IR` and `TOMAN`; clients cannot override either value.

## Cloudflare service binding contract

Configure an internal service binding named `IRAN_MARKET_DATA` on the PhoneXray Worker. Its service must accept:

- Method: `POST`
- Path: `/v1/search`
- JSON: `{ "market": "IR", "currency": "TOMAN", "modelKey": "...", "modelLabel": "..." }`

It must return JSON with an `offers` array. Every offer must include:

- `providerId`, `providerName`: stable source identity
- `modelKey`: exact normalized model/variant key
- `title`: listing title
- `priceToman`: positive integer in Toman (not Rial)
- `condition`: exactly `new` or `used`
- `observedAt`: ISO-8601 observation time
- `url`: HTTPS source listing URL

The Worker rejects mismatched model keys, invalid/non-positive/non-integer prices, unsupported conditions, non-HTTPS links, future timestamps, and listings older than 48 hours. New and used offers are summarized separately. The response includes offer/provider counts and low/median/high listing prices; these are observed listing ranges, not a guarantee of transaction price or an appraisal of the user's own used phone.

## Provider and legal gate

Do not connect a scraper, unofficial wrapper, or copied marketplace feed as a substitute for provider permission. Before configuring this binding, obtain documented API access or written permission for the chosen Iranian price source, confirm its attribution/display requirements, and record its data freshness and coverage rules. Mobile.ir must not be scraped or have its data copied/displayed without permission.

## Current status

The endpoint and validation layer are implemented. No Iranian market provider is currently configured, so production requests correctly return `market_data_unavailable` (HTTP 503) until an authorized adapter is deployed and bound. This is intentional and prevents fabricated price cards.
