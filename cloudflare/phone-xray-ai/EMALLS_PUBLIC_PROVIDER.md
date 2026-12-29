# Emalls public market fallback

PhoneXray 1.3.0 adds Emalls as a third, read-only Iran-market source after Torob and Digikala.

## Request behavior

- Uses Emalls' public phone category search endpoint with ordinary HTTPS form requests.
- No account, API key, cookies, user identifier, or purchase action is used.
- Search includes the device brand, model, RAM, and storage class.
- A price is returned only when exactly one new-product listing matches the brand, model, RAM, and storage.
- Known Samsung model codes are checked against the public product page before a price is accepted.
- Multiple matches, incomplete specifications, used/refurbished listings, unavailable prices, and non-success HTTP responses produce no price.
- The result links directly to the Emalls product page and labels the value as the lowest listing shown by Emalls, not as an independently verified checkout price.
- Requests stop on access blocks, redirects, or provider errors. PhoneXray does not solve challenges, rotate proxies, or bypass access controls.

## Free-use and availability

The integration uses a public no-key endpoint and adds no paid API or subscription requirement. This does not guarantee that Emalls will keep the endpoint free, available, or unchanged forever. If the public service changes or blocks ordinary requests, the provider is marked unavailable and the app continues to other configured sources; it never invents a price.

## Attribution

Emalls is an independent price-comparison service and is not affiliated with PhoneXray. The app displays Emalls as the source and links directly to the relevant Emalls product page.
