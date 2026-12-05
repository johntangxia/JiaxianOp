import { describe, expect, it } from "vitest";
import { computeDropletKinematics, computeMagneticPull } from "./useFluidDroplet";

describe("useFluidDroplet physics helpers", () => {
  it("scales elongation with travel distance while conserving droplet volume", () => {
    const shortHop = computeDropletKinematics(0, 60, 64, 60);
    const longHop = computeDropletKinematics(0, 60, 320, 72);

    expect(longHop.stretchX).toBeGreaterThan(shortHop.stretchX);
    expect(longHop.stretchY).toBeLessThan(shortHop.stretchY);
    expect(longHop.stretchX).toBeLessThanOrEqual(1.24);
    expect(longHop.stretchY).toBeGreaterThanOrEqual(0.81);
    expect(longHop.wakeLeft).toBe(0);
    expect(longHop.wakeWidth).toBe(392);
  });

  it("computes subtle directional magnetic pull toward hovered neighbor", () => {
    expect(computeMagneticPull(100, 102)).toBe(0);
    const rightPull = computeMagneticPull(100, 220);
    const leftPull = computeMagneticPull(220, 100);
    expect(rightPull).toBeGreaterThan(0);
    expect(rightPull).toBeLessThanOrEqual(2.6);
    expect(leftPull).toBeLessThan(0);
    expect(Math.abs(leftPull)).toBeCloseTo(rightPull, 2);
  });
});
