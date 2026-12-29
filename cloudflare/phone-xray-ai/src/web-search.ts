export type WebSearchProvider = "ceramic" | "exa" | "linkup";

export interface WebSearchItem {
  title: string;
  url: string;
  description: string;
  lastModifiedDate?: string;
}

export interface WebSearchResult {
  status: "available" | "unavailable";
  query: string;
  provider?: WebSearchProvider;
  items: WebSearchItem[];
}

export interface WebSearchBinding {
  websearch(input: {
    gatewayId: string;
    query: string;
    provider: WebSearchProvider;
    limit: number;
    byokAlias?: string;
  }): Promise<Response>;
}

export interface WebSearchEnvironment {
  AI?: Partial<WebSearchBinding>;
  WEB_SEARCH_GATEWAY_ID?: string;
  WEB_SEARCH_PROVIDER?: string;
  WEB_SEARCH_BYOK_ALIAS?: string;
  WEB_SEARCH_ENABLED?: string;
}

const MAX_QUERY_CHARS = 1_024;
const MAX_TITLE_CHARS = 180;
const MAX_DESCRIPTION_CHARS = 320;
const MAX_SEARCH_RESPONSE_BYTES = 64 * 1024;

function isPrivateOrLocalHostname(hostname: string): boolean {
  const host = hostname.toLowerCase();
  if (
    host === "localhost" ||
    host.endsWith(".localhost") ||
    host.endsWith(".local") ||
    host.endsWith(".internal") ||
    host.includes(":")
  ) return true;
  const ipv4 = host.split(".");
  return ipv4.length === 4 && ipv4.every(part => /^\d{1,3}$/.test(part) && Number(part) <= 255);
}

function safeHttpsUrl(value: unknown): string | null {
  if (typeof value !== "string" || value.length > 2_048) return null;
  try {
    const url = new URL(value);
    if (url.protocol !== "https:" || !url.hostname || url.username || url.password) return null;
    if (isPrivateOrLocalHostname(url.hostname)) return null;
    return url.toString();
  } catch {
    return null;
  }
}

export function normalizeWebSearchItems(value: unknown, limit = 5): WebSearchItem[] {
  if (!value || typeof value !== "object" || Array.isArray(value)) return [];
  const items = (value as Record<string, unknown>).items;
  if (!Array.isArray(items)) return [];
  const normalized: WebSearchItem[] = [];
  const seen = new Set<string>();

  for (const raw of items) {
    if (!raw || typeof raw !== "object" || Array.isArray(raw)) continue;
    const item = raw as Record<string, unknown>;
    const url = safeHttpsUrl(item.url);
    if (!url || seen.has(url)) continue;
    const title = typeof item.title === "string" && item.title.trim()
      ? item.title.trim().slice(0, MAX_TITLE_CHARS)
      : url;
    const description = typeof item.description === "string"
      ? item.description.trim().slice(0, MAX_DESCRIPTION_CHARS)
      : "";
    const lastModifiedDate = typeof item.lastModifiedDate === "string"
      ? item.lastModifiedDate.slice(0, 64)
      : undefined;
    normalized.push({ title, url, description, ...(lastModifiedDate ? { lastModifiedDate } : {}) });
    seen.add(url);
    if (normalized.length >= Math.max(1, Math.min(10, Math.floor(limit)))) break;
  }
  return normalized;
}

async function readBoundedSearchResponse(
  body: ReadableStream<Uint8Array> | null,
  maxBytes: number
): Promise<string | null> {
  if (!body) return null;
  const reader = body.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const part = await reader.read();
      if (part.done) break;
      total += part.value.byteLength;
      if (total > maxBytes) {
        await reader.cancel();
        return null;
      }
      chunks.push(part.value);
    }
  } finally {
    reader.releaseLock();
  }
  const bytes = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(bytes);
}

function providerFromEnvironment(value: string | undefined): WebSearchProvider {
  return value === "ceramic" || value === "linkup" ? value : "exa";
}

export async function searchWeb(
  env: WebSearchEnvironment,
  query: string,
  limit = 5
): Promise<WebSearchResult> {
  const cleanQuery = query.trim().slice(0, MAX_QUERY_CHARS);
  const ai = env.AI;
  if (env.WEB_SEARCH_ENABLED !== "true" || !ai?.websearch || !cleanQuery) {
    return { status: "unavailable", query: cleanQuery, items: [] };
  }

  const provider = providerFromEnvironment(env.WEB_SEARCH_PROVIDER);
  try {
    const response = await ai.websearch({
      gatewayId: env.WEB_SEARCH_GATEWAY_ID?.trim() || "default",
      query: cleanQuery,
      provider,
      limit: Math.max(1, Math.min(10, Math.floor(limit))),
      ...(env.WEB_SEARCH_BYOK_ALIAS?.trim()
        ? { byokAlias: env.WEB_SEARCH_BYOK_ALIAS.trim() }
        : {})
    });
    if (!response.ok) return { status: "unavailable", query: cleanQuery, provider, items: [] };
    const raw = await readBoundedSearchResponse(response.body, MAX_SEARCH_RESPONSE_BYTES);
    if (raw === null) return { status: "unavailable", query: cleanQuery, provider, items: [] };
    let payload: unknown;
    try { payload = JSON.parse(raw); } catch {
      return { status: "unavailable", query: cleanQuery, provider, items: [] };
    }
    const items = normalizeWebSearchItems(payload, limit);
    return {
      status: items.length > 0 ? "available" : "unavailable",
      query: cleanQuery,
      provider,
      items
    };
  } catch {
    return { status: "unavailable", query: cleanQuery, provider, items: [] };
  }
}

export function formatWebSources(items: WebSearchItem[], language: "fa" | "en"): string {
  if (items.length === 0) return "";
  const heading = language === "fa" ? "منابع بررسی‌شده در وب" : "Web sources";
  return "\n\n" + heading + ":\n" + items
    .map((item, index) => `[${index + 1}] ${item.title}\n${item.url}`)
    .join("\n");
}
