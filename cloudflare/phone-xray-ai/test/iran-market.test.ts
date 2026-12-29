import { describe, expect, it } from "vitest";
import { isKnownTorobModelCode, isStrongTorobProductMatch, isTorobProductCandidate, isTorobProductCandidateForDetails, isUsedProductTitle, normalizeTorobText } from "../src/iran-market";

const query = { brand: "Samsung", model: "Galaxy A15 4G", storageGb: 128, ramGb: 6 };

describe("Torob exact variant matching", () => {
  it("normalizes Persian and Arabic digits and Persian characters", () => {
    expect(normalizeTorobText("سامسونگ ۱۲۸ گیگابایت")).toContain("128");
    expect(normalizeTorobText("كالا")).toBe("کالا");
  });

  it("accepts only a title containing brand, complete model, RAM and storage", () => {
    expect(isStrongTorobProductMatch("Samsung Galaxy A15 4G 6GB RAM 128GB", query)).toBe(true);
    expect(isStrongTorobProductMatch("Samsung Galaxy A15 4G 6GB RAM 256GB", query)).toBe(false);
    expect(isStrongTorobProductMatch("Samsung Galaxy A14 6GB RAM 128GB", query)).toBe(false);
    expect(isStrongTorobProductMatch("Samsung Galaxy A15 4G 128GB", query)).toBe(false);
  });

  it("resolves Samsung SM-A155F as the 4G Galaxy A15 without matching the 5G variant", () => {
    const modelCodeQuery = { brand: "Samsung", model: "SM-A155F", storageGb: 128, ramGb: 6 };
    expect(isStrongTorobProductMatch("Samsung Galaxy A15 4G 6GB RAM 128GB", modelCodeQuery)).toBe(true);
    expect(isStrongTorobProductMatch("Samsung Galaxy A15 5G 6GB RAM 128GB", modelCodeQuery)).toBe(false);
  });

  it("allows a Torob family title only for follow-up network-spec verification", () => {
    const modelCodeQuery = { brand: "Samsung", model: "SM-A155F", storageGb: 128, ramGb: 6 };
    expect(isKnownTorobModelCode(modelCodeQuery.brand, modelCodeQuery.model)).toBe(true);
    expect(isTorobProductCandidate("گوشی سامسونگ Galaxy A15 4G حافظه ۱۲۸ رم ۶ گیگابایت", modelCodeQuery)).toBe(true);
    expect(isTorobProductCandidate("گوشی سامسونگ Galaxy A15 حافظه ۱۲۸ رم ۶ گیگابایت", modelCodeQuery)).toBe(false);
    expect(isTorobProductCandidateForDetails("گوشی سامسونگ Galaxy A15 حافظه ۱۲۸ رم ۶ گیگابایت", modelCodeQuery)).toBe(true);
    expect(isTorobProductCandidate("گوشی سامسونگ Galaxy A15 5G حافظه ۱۲۸ رم ۶ گیگابایت", modelCodeQuery)).toBe(false);
    expect(isTorobProductCandidate("گوشی سامسونگ Galaxy A15 حافظه ۲۵۶ رم ۶ گیگابایت", modelCodeQuery)).toBe(false);
  });

  it("accepts compact RAM/storage notation with GB suffixes", () => {
    expect(isTorobProductCandidate("Samsung Galaxy A15 4G 6GB/128GB", query)).toBe(true);
    expect(isTorobProductCandidate("Samsung Galaxy A15 4G 6/128", query)).toBe(true);
  });

  it("matches Samsung model codes to common A15 retailer title formats", () => {
    const modelCodeQuery = { ...query, model: "SM-A155F" };
    expect(isTorobProductCandidate("Samsung A15 4G 128GB/6GB", modelCodeQuery)).toBe(true);
    expect(isTorobProductCandidate("Samsung Galaxy A15 5G 128GB/6GB", modelCodeQuery)).toBe(false);
  });

  it("supports Persian brand spelling when the model and variant are explicit", () => {
    expect(isStrongTorobProductMatch("گوشی سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت", query)).toBe(true);
  });

  it("rejects used and refurbished product titles before price matching", () => {
    expect(isUsedProductTitle("Samsung Galaxy A15 4G 6GB RAM 128GB کارکرده")).toBe(true);
    expect(isUsedProductTitle("Samsung Galaxy A15 4G 6GB RAM 128GB دست دوم")).toBe(true);
    expect(isUsedProductTitle("Samsung Galaxy A15 4G 6GB RAM 128GB refurbished")).toBe(true);
    expect(isTorobProductCandidate("Samsung Galaxy A15 4G 6GB RAM 128GB used", query)).toBe(false);
    expect(isTorobProductCandidate("Samsung Galaxy A15 4G 6GB RAM 128GB", query)).toBe(true);
  });

  it("returns false when any required variant field is missing", () => {
    expect(isStrongTorobProductMatch("Samsung Galaxy A15 4G 6GB RAM 128GB", { ...query, ramGb: null })).toBe(false);
  });
});
