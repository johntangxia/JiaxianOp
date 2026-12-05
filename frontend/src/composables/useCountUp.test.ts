import { describe, expect, it } from "vitest";
import { easeOutExpo } from "./useCountUp";

describe("easeOutExpo", () => {
  it("clamps boundaries and rises steeply at the start for crisp KPI settles", () => {
    expect(easeOutExpo(-0.2)).toBe(0);
    expect(easeOutExpo(0)).toBe(0);
    expect(easeOutExpo(1)).toBe(1);
    expect(easeOutExpo(1.5)).toBe(1);
    expect(easeOutExpo(0.3)).toBeGreaterThan(0.85);
  });
});
