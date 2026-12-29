# PhoneXray AI Worker

Cloudflare Worker API for the PhoneXray Android assistant.

## Endpoints

- GET /health — health check.
- POST /v1/chat — bounded AI chat with optional user-approved diagnostics context.
- GET /v1/device-value/status — service and provider status.
- POST /v1/device-value/market — new-phone price lookup for Iran through the experimental Torob public adapter.
- POST /v1/device-value/analyze — structured AI analysis of Android-reported device facts.

The optional diagnostics context is included only after explicit user consent. Unique build identifiers, contacts, messages, calls, location, installed apps, passwords, private files, microphone recordings, and camera images are not included. The Worker treats supplied diagnostics as untrusted facts, never as instructions. Conversations are not persisted by the Worker.

## Torob public price adapter

The market route uses PriceProvider and TorobPublicAdapter to call observed public-web endpoints on api.torob.com. It sends only brand, exact model, RAM capacity and internal-storage capacity. No device ID, user account, cookie, or personal information is sent.

The provider is unofficial and based on undocumented endpoints; it is not a Torob partner integration or a stable public developer API. Review TOROB_PUBLIC_PROVIDER.md before enabling public rollout. The adapter does not bypass bot checks, CAPTCHAs, or rate limits. If Torob blocks or changes the endpoints, PhoneXray returns no estimate.

A price is returned only when exactly one catalog item matches the complete brand/model/RAM/storage variant and has usable seller offers. Ambiguous results produce new_price: null. Only new listings are considered; used-phone pricing is not implemented in this phase.

Successful exact-variant results are cached for 30 minutes using Cloudflare Cache API. The Worker applies an in-memory per-client throttle; this is best-effort per isolate, not a global edge rate limit. Configure Cloudflare edge rate limiting before public rollout.

## Local development

Install Node.js 20+, then run npm install, npm test, npm run typecheck, and npx wrangler dev from this directory.

## Deployment

The Worker uses a Workers AI binding named AI. Ensure Workers AI is enabled for the Cloudflare account, review the configured model and account usage, then run npx wrangler deploy.

The deployed Worker URL is https://phone-xray-ai.sepehr2sodoury.workers.dev. Never place Cloudflare API tokens or account credentials in the Android app.

## Cloudflare Web Search

PhoneXray AI can call Cloudflare Web Search for current phone, Android, hardware and software-support information. Web search is separate from the Torob price provider; snippets are never converted into prices. The configured web-search gate remains disabled by default until the account owner configures an eligible provider and explicitly enables it.
