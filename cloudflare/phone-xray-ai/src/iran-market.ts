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

function hasStorage(title: string, value: number): boolean {
  const n = String(value);
  return new RegExp(`(?:^|\\s)${n}\\s*(?:gb|گیگابایت|گیگ)(?:$|\\s)`, "i").test(title);
}

function hasRam(title: string, value: number, storage: number): boolean {
  const n = String(value);
  return new RegExp(`(?:^|\\s)${n}\\s*(?:gb\\s*)?ram(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)ram\\s*${n}(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)${n}\\s*گیگ(?:ابایت)?\\s*رم(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)رم\\s*${n}\\s*(?:گیگ(?:ابایت)?)?(?:$|\\s)`, "i").test(title) ||
    new RegExp(`(?:^|\\s)${n}\\s*\\/\\s*${storage}(?:$|\\s)`).test(title);
}

export function isStrongTorobProductMatch(candidateTitle: string, query: DevicePriceQuery): boolean {
  if (!query.brand.trim() || !query.model.trim() ||
      query.storageGb === null || !Number.isSafeInteger(query.storageGb) || query.storageGb <= 0 ||
      query.ramGb === null || !Number.isSafeInteger(query.ramGb) || query.ramGb <= 0) return false;

  const title = normalizeTorobText(candidateTitle);
  const model = normalizeTorobText(query.model);
  if (!title || !model || !brandMatches(title, query.brand) || !title.includes(model)) return false;
  return hasStorage(title, query.storageGb) && hasRam(title, query.ramGb, query.storageGb);
}
