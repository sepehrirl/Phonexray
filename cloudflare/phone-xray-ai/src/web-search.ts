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
}

const MAX_QUERY_CHARS = 1_024;
const MAX_TITLE_CHARS = 180;
const MAX_DESCRIPTION_CHARS = 600;

function isPrivateOrLocalHostname(hostname: string): boolean {
  const host = hostname.toLowerCase().replace(/^\[|\]$/g, "");
  if (
    host === "localhost" ||
    host.endsWith(".localhost") ||
    host.endsWith(".local") ||
    host === "::1" ||
    host === "::" ||
    host === "0.0.0.0"
  ) return true;

  const ipv4 = host.split(".");
  if (ipv4.length !== 4 || ipv4.some(part => !/^\d{1,3}$/.test(part) || Number(part) > 255)) {
    return host.includes(":") && (
      host === "::1" ||
      host.startsWith("fc") ||
      host.startsWith("fd") ||
      host.startsWith("fe80:")
    );
  }
  const [a, b] = ipv4.map(Number);
  return a === 0 || a === 10 || a === 127 ||
    (a === 169 && b === 254) ||
    (a === 172 && b >= 16 && b <= 31) ||
    (a === 192 && b === 168) ||
    a >= 224;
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

function providerFromEnvironment(value: string | undefined): WebSearchProvider {
  return value === "ceramic" || value === "linkup" ? value : "exa";
}

export async function searchWeb(
  env: WebSearchEnvironment,
  query: string,
  limit = 5
): Promise<WebSearchResult> {
  const cleanQuery = query.trim().slice(0, MAX_QUERY_CHARS);
  const binding = env.AI?.websearch;
  if (!binding || !cleanQuery) {
    return { status: "unavailable", query: cleanQuery, items: [] };
  }

  const provider = providerFromEnvironment(env.WEB_SEARCH_PROVIDER);
  try {
    const response = await binding({
      gatewayId: env.WEB_SEARCH_GATEWAY_ID?.trim() || "default",
      query: cleanQuery,
      provider,
      limit: Math.max(1, Math.min(10, Math.floor(limit))),
      ...(env.WEB_SEARCH_BYOK_ALIAS?.trim()
        ? { byokAlias: env.WEB_SEARCH_BYOK_ALIAS.trim() }
        : {})
    });
    if (!response.ok) return { status: "unavailable", query: cleanQuery, provider, items: [] };
    const payload: unknown = await response.json();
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
