export type IranMarketCondition = "new" | "used";

export interface RawMarketOffer {
  providerId: string;
  providerName: string;
  modelKey: string;
  title: string;
  priceToman: number;
  condition: IranMarketCondition;
  observedAt: string;
  url: string;
}

export interface IranMarketOffer extends RawMarketOffer {
  observedAtEpochMs: number;
}

const MAX_OFFER_AGE_MS = 48 * 60 * 60 * 1_000;

export function normalizeIranMarketOffers(
  offers: readonly RawMarketOffer[],
  requestedModelKey: string,
  nowEpochMs = Date.now()
): IranMarketOffer[] {
  const modelKey = requestedModelKey.trim().toLocaleLowerCase("en-US");
  if (!modelKey || !Number.isFinite(nowEpochMs)) return [];

  return offers
    .filter((offer): offer is RawMarketOffer => {
      if (!offer || typeof offer !== "object") return false;
      if (!offer.providerId?.trim() || !offer.providerName?.trim()) return false;
      if (!offer.title?.trim() || typeof offer.modelKey !== "string") return false;
      if (offer.modelKey.trim().toLocaleLowerCase("en-US") !== modelKey) return false;
      if (offer.condition !== "new" && offer.condition !== "used") return false;
      if (!Number.isSafeInteger(offer.priceToman) || offer.priceToman <= 0) return false;
      if (typeof offer.observedAt !== "string") return false;
      const observedAt = Date.parse(offer.observedAt);
      if (!Number.isFinite(observedAt) || observedAt > nowEpochMs) return false;
      if (nowEpochMs - observedAt > MAX_OFFER_AGE_MS) return false;
      try {
        return new URL(offer.url).protocol === "https:";
      } catch {
        return false;
      }
    })
    .map(offer => ({
      ...offer,
      observedAtEpochMs: Date.parse(offer.observedAt)
    }))
    .sort((left, right) => left.priceToman - right.priceToman);
}
