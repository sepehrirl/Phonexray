# PhoneXray AI Worker

Cloudflare Worker API for the PhoneXray Android assistant.

## Endpoints

- `GET /health` — health check only; does not invoke a model.
- `POST /v1/chat` — bounded chat request:
  ```json
  {
    "messages": [
      { "role": "user", "content": "سلام، وضعیت باتری یعنی چه؟" }
    ],
    "diagnosticsContext": "Optional, user-approved and minimized diagnostic summary"
  }
  ```

The optional diagnostics context is never required and is included only after the user explicitly grants consent and leaves device sharing enabled. When enabled, the Android app attaches a fresh, bounded snapshot from readings it already collects: device model and Android version, system/hardware report values, RAM and storage, battery and thermal readings, display, advanced CPU/GPU/camera/network/storage metrics where exposed, and reported sensor names. Unavailable readings remain labelled as unavailable. Unique build identifiers (including build fingerprint, bootloader, build tags, and incremental build), contacts, messages, calls, location, installed apps, passwords, private files, microphone recordings, and camera images are not included. The Worker treats this payload as untrusted facts, never as instructions. The current context limit is 12,000 characters and the full request body is limited to 65,536 bytes. The Worker does not persist conversations or log prompt contents.

## Local development

Install Node.js 20+, then run:

```sh
npm install
npm test
npm run typecheck
npx wrangler dev
```

## Deployment

The Worker uses a Workers AI binding named `AI`. Ensure Workers AI is enabled for the Cloudflare account, review the configured model and account usage, then run:

```sh
npx wrangler deploy
```

The deployed Worker URL is `https://phone-xray-ai.sepehr2sodoury.workers.dev`; it is the Android app's API base URL. Never place Cloudflare API tokens or account credentials in the Android app. The Worker has a best-effort per-isolate in-memory throttle plus request-size, message-count, and message-length bounds. This throttle is not a substitute for Cloudflare edge-level rate limiting; configure an edge rule before public release.


## Cloudflare Web Search

PhoneXray AI can call Cloudflare Web Search when a question needs current phone, Android, software-support, or market information. The Device Value flow also runs a targeted Iranian-market search and returns source links separately from verified price offers.

Requirements:
- Wrangler 4.141.0 or newer.
- The Workers AI binding must use `remote = true` so the runtime supports `env.AI.websearch()`.
- The Cloudflare account's default AI Gateway must have credits available, or a supported search-provider key must be configured on that gateway.
- Optional provider-key aliases belong in the Worker environment only. Never put search-provider credentials in Android source or the APK.

The default provider is Exa through the `default` AI Gateway. Search results are source links and discovery evidence, not a licensed structured price feed. PhoneXray must not convert snippets into verified prices. A separate authorized `IRAN_MARKET_DATA` binding remains required for numeric new/used price ranges.

The configured primary Workers AI model, `@cf/deepseek-ai/deepseek-v4.1-flash-1214`, also requires a Workers Paid plan or prepaid AI Gateway credits. The fallback `@cf/zai-org/glm-4.7-flash` supports function calling. Confirm the account's existing entitlements before enabling live traffic; do not assume the presence of a Worker AI binding means billing is ready.
