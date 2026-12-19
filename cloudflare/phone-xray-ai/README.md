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

The optional diagnostics context is never required and should only be included after the user explicitly chooses to share it. The Worker does not persist conversations or log prompt contents.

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

The resulting workers.dev URL is the Android app's API base URL. Never place Cloudflare API tokens or account credentials in the Android app. Configure production rate limiting at the Cloudflare edge before public release; the Worker also enforces request-size, message-count, and message-length bounds.
