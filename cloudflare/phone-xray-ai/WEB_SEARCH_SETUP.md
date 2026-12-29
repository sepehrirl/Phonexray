# Cloudflare Web Search setup

PhoneXray uses the Workers AI `env.AI.websearch()` binding through the account's AI Gateway. Web search is disabled by default until the account has working search billing or provider credentials.

## Prerequisites

The Cloudflare account must have either:
- AI Gateway credits and an available payment setup, or
- a provider API key (Exa, Linkup, or Ceramic.ai) stored in AI Gateway Provider Keys.

Provider keys must never be stored in source code, `wrangler.toml`, or the Android APK.

## Enablement

1. In Cloudflare Dashboard, open AI > AI Gateway and choose the gateway used by this Worker (the documented default is `default`).
2. Add a supported provider key using alias `default`, or ensure AI Gateway credits are available.
3. Deploy the Worker with `WEB_SEARCH_ENABLED=true`. If needed, set `WEB_SEARCH_BYOK_ALIAS` to the alias configured in the gateway.
4. Verify `GET /v1/device-value/status` reports `webSearchConfigured: true` and `webSearchBindingAvailable: true`; the first field is false until the explicit enable flag is deployed.
5. Run real queries from PhoneXray AI and Device Value; verify source links and provider logs in AI Gateway.

If credentials or credits are not configured, leave `WEB_SEARCH_ENABLED=false`. The app reports that web search is unavailable instead of claiming internet search is active.

Official docs: https://developers.cloudflare.com/web-search/how-to-use/
