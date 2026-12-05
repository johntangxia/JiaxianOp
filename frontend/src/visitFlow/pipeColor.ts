import { sources } from './flow';

/** Apple iOS 27 Native Vibrant palette for visit-flow pipes */
const palette = [
  '#007aff', // System Blue
  '#5856d6', // System Indigo
  '#30b0c7', // Vibrant Teal
  '#ff375f', // Coral Red
  '#ff9500', // Solar Orange
  '#28b454', // Vibrant Green
  '#af52de', // Vibrant Purple
  '#00c7be', // Mint
  '#64748b', // Slate
];
const sourceColors = new Map(sources.map(({ id }, index) => [id, palette[index]]));

export function pipeColor(source: string): string {
  return sourceColors.get(source) ?? '#64748b';
}
