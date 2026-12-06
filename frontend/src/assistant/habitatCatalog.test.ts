import { describe, expect, it } from 'vitest';
import { PET_HABITAT_CATALOG, PetHabitatDeck } from './habitatCatalog';

describe('PET_HABITAT_CATALOG 64 exclusive habitats', () => {
  it('defines 8 pets x 8 habitats = 64 strictly exclusive non-reusable habitats', () => {
    const pets = Object.keys(PET_HABITAT_CATALOG);
    expect(pets).toHaveLength(8);

    const allIds = new Set<string>();
    const allUrls = new Set<string>();
    for (const pet of pets) {
      const list = PET_HABITAT_CATALOG[pet];
      expect(list).toHaveLength(8);
      for (const h of list) {
        expect(h.petId).toBe(pet);
        expect(allIds.has(h.id)).toBe(false);
        expect(allUrls.has(h.imageUrl)).toBe(false);
        allIds.add(h.id);
        allUrls.add(h.imageUrl);
      }
    }
    expect(allIds.size).toBe(64);
    expect(allUrls.size).toBe(64);
  });

  it('rotates through all 8 exclusive habitats without repeating consecutively', () => {
    const deck = new PetHabitatDeck();
    const firstRound = Array.from({ length: 8 }, () => deck.nextFor('corgi').id);
    expect(new Set(firstRound).size).toBe(8);

    const nextStop = deck.nextFor('corgi').id;
    expect(nextStop).not.toBe(firstRound[7]);
  });
});
