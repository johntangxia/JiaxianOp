import { sources } from './flow';

const palette = ['#087e66', '#2c73bc', '#aa622b', '#8662b3', '#4f7b87', '#a04378', '#aa534b', '#6a8032', '#687484'];
const sourceColors = new Map(sources.map(({ id }, index) => [id, palette[index]]));

export function pipeColor(source: string): string {
  return sourceColors.get(source) ?? '#687484';
}
