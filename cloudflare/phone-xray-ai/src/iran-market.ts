import type { DevicePriceQuery } from "./price-provider";

export function normalizeTorobText(value: string): string {
  const digits = value
    .replace(/[۰-۹]/g, digit => String("۰۱۲۳۴۵۶۷۸۹".indexOf(digit)))
    .replace(/[٠-٩]/g, digit => String("٠١٢٣٤٥٦٧٨٩".indexOf(digit)));
  return digits.normalize("NFKC").toLocaleLowerCase("en-US")
    .replace(/[يى]/g, "ی")
    .replace(/ك/g, "ک")
    .replace(/[^a-z0-9\u0600-\u06ff]+/g, " ")
    .trim()
    .replace(/\s+/g, " ");
}

const USED_PRODUCT_MARKERS = [
  "کارکرده", "دست دوم", "استوک", "used", "refurbished", "renewed"
];

export function isUsedProductTitle(candidateTitle: string): boolean {
  const normalized = normalizeTorobText(candidateTitle);
  return USED_PRODUCT_MARKERS.some(marker => normalized.includes(normalizeTorobText(marker)));
}

function brandMatches(title: string, brand: string): boolean {
  const aliases: Record<string, string[]> = {
    samsung: ["samsung", "سامسونگ"],
    apple: ["apple", "اپل"],
    xiaomi: ["xiaomi", "شیائومی", "شیاومی"],
    poco: ["poco", "پوکو"],
    redmi: ["redmi", "ردمی"],
    huawei: ["huawei", "هواوی"],
    honor: ["honor", "آنر"],
    motorola: ["motorola", "موتورولا"],
    nokia: ["nokia", "نوکیا"],
    google: ["google", "گوگل"],
    realme: ["realme", "ریلمی"],
    oneplus: ["oneplus", "وان پلاس"]
  };
  const normalizedBrand = normalizeTorobText(brand);
  return (aliases[normalizedBrand] || [normalizedBrand])
    .some(alias => title.includes(normalizeTorobText(alias)));
}

function hasStorage(title: string, value: number, ram: number): boolean {
  const n = String(value);
  const ramText = String(ram);
  const compactVariant = new RegExp(
    `(?:^|\\s)(?:${ramText}\\s*(?:gb\\s*)?${n}|${n}\\s*(?:gb\\s*)?${ramText})(?:\\s*gb)?(?:$|\\s)`,
    "i"
  ).test(title);
  return compactVariant ||
    new RegExp(`(?:^|\\s)${n}\\s*(?:gb|گیگابایت|گیگ)(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:حافظه|storage|memory)\\s*${n}(?:$|\\s)`, "i").test(title);
}

function hasRam(title: string, value: number, storage: number): boolean {
  const n = String(value);
  return new RegExp(`(?:^|\\s)${n}\\s*(?:gb\\s*)?ram(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)ram\\s*${n}(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)${n}\\s*گیگ(?:ابایت)?\\s*رم(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)رم\\s*${n}\\s*(?:گیگ(?:ابایت)?)?(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)${n}\\s*(?:gb\\s*)?${storage}\\s*(?:gb)?(?:$|\\s)`).test(title) ||
    new RegExp(`(?:^|\\s)${storage}\\s*(?:gb\\s*)?${n}\\s*(?:gb)?(?:$|\\s)`).test(title);
}

const MODEL_CODE_CANDIDATES: Record<string, { aliases: string[]; familyAliases: string[]; rejectMarkers?: string[] }> = {
  "samsung sm a155f": { aliases: ["galaxy a15 4g", "a15 4g"], familyAliases: ["galaxy a15", "a15"], rejectMarkers: ["5g"] },
  "samsung sm a156b": { aliases: ["galaxy a15 5g", "a15 5g"], familyAliases: ["galaxy a15", "a15"] }
};

export function isKnownTorobModelCode(brand: string, model: string): boolean {
  const fullQuery = `${normalizeTorobText(brand)} ${normalizeTorobText(model)}`;
  return Object.keys(MODEL_CODE_CANDIDATES).some(code => fullQuery.includes(code));
}

export function isTorobProductCandidate(candidateTitle: string, query: DevicePriceQuery): boolean {
  if (!query.brand.trim() || !query.model.trim() ||
      query.storageGb === null || !Number.isSafeInteger(query.storageGb) || query.storageGb <= 0 ||
      query.ramGb === null || !Number.isSafeInteger(query.ramGb) || query.ramGb <= 0) return false;
  const title = normalizeTorobText(candidateTitle);
  const normalizedModel = normalizeTorobText(query.model);
  const fullQuery = `${normalizeTorobText(query.brand)} ${normalizedModel}`;
  const code = Object.entries(MODEL_CODE_CANDIDATES).find(([key]) => fullQuery.includes(key));
  const candidates = code ? [normalizedModel, ...code[1].aliases.map(normalizeTorobText)] : [normalizedModel];
  if (!title || isUsedProductTitle(title) || !brandMatches(title, query.brand) ||
      !candidates.some(candidate => title.includes(candidate))) return false;
  if (code?.[1].rejectMarkers?.some(marker => title.includes(normalizeTorobText(marker)))) return false;
  return hasStorage(title, query.storageGb, query.ramGb) && hasRam(title, query.ramGb, query.storageGb);
}

export function isTorobProductCandidateForDetails(candidateTitle: string, query: DevicePriceQuery): boolean {
  if (isTorobProductCandidate(candidateTitle, query)) return true;
  if (!query.brand.trim() || !query.model.trim() ||
      query.storageGb === null || !Number.isSafeInteger(query.storageGb) || query.storageGb <= 0 ||
      query.ramGb === null || !Number.isSafeInteger(query.ramGb) || query.ramGb <= 0) return false;

  const title = normalizeTorobText(candidateTitle);
  const fullQuery = `${normalizeTorobText(query.brand)} ${normalizeTorobText(query.model)}`;
  const code = Object.entries(MODEL_CODE_CANDIDATES).find(([key]) => fullQuery.includes(key));
  const familyAliases = code?.[1].familyAliases ?? [];
  if (!title || !code || isUsedProductTitle(title) || !brandMatches(title, query.brand) ||
      !familyAliases.some(alias => title.includes(normalizeTorobText(alias)))) return false;
  if (code[1].rejectMarkers?.some(marker => title.includes(normalizeTorobText(marker)))) return false;
  return hasStorage(title, query.storageGb, query.ramGb) && hasRam(title, query.ramGb, query.storageGb);
}

export function isStrongTorobProductMatch(candidateTitle: string, query: DevicePriceQuery): boolean {
  if (!query.brand.trim() || !query.model.trim() ||
      query.storageGb === null || !Number.isSafeInteger(query.storageGb) || query.storageGb <= 0 ||
      query.ramGb === null || !Number.isSafeInteger(query.ramGb) || query.ramGb <= 0) return false;

  const title = normalizeTorobText(candidateTitle);
  const model = normalizeTorobText(query.model);
  const normalizedBrand = normalizeTorobText(query.brand);
  const knownModelAliases: Record<string, string[]> = {
    "samsung sm a155f": ["galaxy a15 4g"],
    "samsung sm a156b": ["galaxy a15 5g"]
  };
  const fullQuery = `${normalizedBrand} ${model}`;
  const aliasEntry = Object.entries(knownModelAliases).find(([code]) => fullQuery.includes(code));
  const modelCandidates = [model, ...(aliasEntry?.[1] ?? []).map(normalizeTorobText)].filter(Boolean);
  if (!title || isUsedProductTitle(title) || modelCandidates.length === 0 || !brandMatches(title, query.brand) ||
      !modelCandidates.some(candidate => title.includes(candidate))) return false;
  return hasStorage(title, query.storageGb, query.ramGb) && hasRam(title, query.ramGb, query.storageGb);
}
