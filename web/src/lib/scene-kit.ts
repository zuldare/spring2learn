import type { IsoSize } from '../engine/types';

/**
 * Layout helpers shared by every lesson scene.
 *
 * Scenes are laid out on a *screen grid* instead of raw iso coordinates:
 * - column `c` = x − y: one unit is 32 px to the right;
 * - row `r` = x + y: one unit is 16 px down.
 * Rules of thumb that keep the diagram guard (tests/e2e/diagrams.spec.ts) green:
 * - neighbours in a row: 6+ columns apart (labels are ~7 px per character);
 * - a link that carries a packet: ~180 px or more, and diagonal (a vertical link
 *   parks its packet on top of the figures); 8–10 rows between a row and the next;
 * - a link must not run under another entity's label (labels sit above figures).
 */

/** Platform height: everything inside the Spring context stands on it. */
export const FLOOR = 0.25;
export const BLOCK: IsoSize = { w: 1, d: 1, h: 0.6 };
export const IFACE: IsoSize = { w: 1.4, d: 1.4, h: 0.6 };
export const ACTOR: IsoSize = { w: 1.2, d: 1.2, h: 0.5 };

/** Iso centre of screen cell (c, r). */
export function centre(c: number, r: number): { x: number; y: number } {
  return { x: (r + c) / 2, y: (r - c) / 2 };
}

/** Block of `size` centred on screen cell (c, r), standing on the platform. */
export function cell(c: number, r: number, size: IsoSize = BLOCK, z = FLOOR) {
  const { x, y } = centre(c, r);
  return { pos: { x: x - size.w / 2, y: y - size.d / 2, z }, size };
}

/** Actor on the ground (off the platform) at screen cell (c, r). */
export function actorAt(c: number, r: number) {
  return cell(c, r, ACTOR, 0);
}

/**
 * Platform (a container) covering every listed screen cell with `pad` iso units around:
 * the context the beans live in.
 */
export function platformAround(cells: [number, number][], pad = 1.6) {
  const pts = cells.map(([c, r]) => centre(c, r));
  const minX = Math.min(...pts.map((p) => p.x)) - pad;
  const maxX = Math.max(...pts.map((p) => p.x)) + pad;
  const minY = Math.min(...pts.map((p) => p.y)) - pad;
  const maxY = Math.max(...pts.map((p) => p.y)) + pad;
  return { pos: { x: minX, y: minY }, size: { w: maxX - minX, d: maxY - minY, h: FLOOR } };
}
