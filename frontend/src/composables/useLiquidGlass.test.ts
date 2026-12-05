import { describe, expect, it } from "vitest";
import { clampClarity, computeLiquidGlassTokens, DEFAULT_CLARITY } from "./useLiquidGlass";

describe("useLiquidGlass", () => {
  it("clamps clarity values into 0..100 and falls back on non-finite input", () => {
    expect(clampClarity(-20)).toBe(0);
    expect(clampClarity(140)).toBe(100);
    expect(clampClarity(64.4)).toBe(64);
    expect(clampClarity(Number.NaN)).toBe(DEFAULT_CLARITY);
  });

  it("produces higher opacity in tinted mode (0) and stronger diffusion + edge definition in ultra-clear mode (100)", () => {
    const tinted = computeLiquidGlassTokens(0);
    const clear = computeLiquidGlassTokens(100);

    expect(Number(tinted.glassAlpha)).toBeGreaterThan(Number(clear.glassAlpha));
    expect(parseInt(clear.glassBlur, 10)).toBeGreaterThan(parseInt(tinted.glassBlur, 10));
    expect(parseInt(clear.glassSat, 10)).toBeGreaterThan(parseInt(tinted.glassSat, 10));
    expect(Number(clear.edgeDarkAlpha)).toBeGreaterThan(Number(tinted.edgeDarkAlpha));
    expect(Number(clear.specularAlpha)).toBeGreaterThan(Number(tinted.specularAlpha));
  });
});
