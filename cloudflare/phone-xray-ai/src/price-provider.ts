export interface DevicePriceQuery {
  brand: string;
  model: string;
  storageGb: number | null;
  ramGb: number | null;
  color?: string | null;
}

export interface ProviderOffer {
  shop: string;
  priceToman: number;
  url: string;
  title: string;
  observedAt: string;
}

export interface ProviderSearchResult {
  matchedProductTitle: string | null;
  productUrl: string | null;
  offers: ProviderOffer[];
  shopCount?: number;
  fetchedAt: string;
  confidence: number;
}

export interface PriceProvider {
  readonly id: string;
  search(query: DevicePriceQuery): Promise<ProviderSearchResult>;
}
