import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'data';

const MAIN = 'data/tx-propagation/src/main/java/com/spring2learn/box/propagation';
const TEST = 'data/tx-propagation/src/test/java/com/spring2learn/box/propagation';

/*
 * Layout (screen grid): the services on top (BookingService calls AuditService on its right and
 * LoyaltyService below); the physical transactions as blocks in the lower row, transaction #1 on
 * the left and #2 on the right; the database off the platform at the bottom. InvoiceService shares
 * BookingService's spot and StrictServices shares transaction #2's.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-22, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-10, 0], [8, 0], [-20, 12], [16, 12], [-2, 12]]), tone: 'neutral' },
  { id: 'booking', kind: 'block', label: 'BookingService', ...cell(-10, 0), tone: 'accent', icon: 'calendar' },
  { id: 'invoice', kind: 'block', label: 'InvoiceService', ...cell(-10, 0), tone: 'accent', icon: 'file' },
  { id: 'audit', kind: 'block', label: 'AuditService', ...cell(8, 0), tone: 'neutral', icon: 'board' },
  { id: 'loyalty', kind: 'block', label: 'LoyaltyService', ...cell(-2, 12), tone: 'neutral', icon: 'medal' },
  { id: 'tx1', kind: 'block', label: 'transaction #1', ...cell(-20, 12), tone: 'warn', icon: 'key' },
  { id: 'tx2', kind: 'block', label: 'transaction #2', ...cell(16, 12), tone: 'warn', icon: 'key' },
  { id: 'strict', kind: 'block', label: 'StrictServices', ...cell(16, 12), tone: 'neutral', icon: 'shield' },
  { id: 'db', kind: 'block', label: 'H2', ...cell(-2, 25, undefined, 0), tone: 'neutral', icon: 'db' },
];

const BASE = ['athlete', 'context', 'booking', 'audit', 'tx1', 'db'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-booking', from: 'athlete', to: 'booking', style: 'call' },
    { id: 'l-booking-audit', from: 'booking', to: 'audit', style: 'call' },
    { id: 'l-booking-loyalty', from: 'booking', to: 'loyalty', style: 'call' },
    { id: 'l-booking-strict', from: 'booking', to: 'strict', style: 'call' },
    { id: 'l-booking-tx1', from: 'booking', to: 'tx1', style: 'call' },
    { id: 'l-invoice-tx1', from: 'invoice', to: 'tx1', style: 'call' },
    { id: 'l-audit-tx1', from: 'audit', to: 'tx1', style: 'call' },
    { id: 'l-audit-tx2', from: 'audit', to: 'tx2', style: 'call' },
    { id: 'l-loyalty-tx1', from: 'loyalty', to: 'tx1', style: 'call' },
    { id: 'l-tx1-db', from: 'tx1', to: 'db', style: 'call' },
    { id: 'l-tx2-db', from: 'tx2', to: 'db', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: BASE,
      highlight: ['audit'],
      packets: [
        { link: 'l-athlete-booking', label: 'book(full)' },
        { link: 'l-booking-audit', label: 'logRequired()' },
        { link: 'l-tx1-db', label: 'ROLLBACK' },
      ],
      code: { file: `${MAIN}/BookingService.java`, region: 'problem', highlight: [4, 5] },
    },
    {
      id: 'required',
      visible: BASE,
      highlight: ['tx1'],
      packets: [
        { link: 'l-booking-tx1', label: 'BEGIN' },
        { link: 'l-audit-tx1', label: 'joins' },
      ],
      code: { file: `${MAIN}/AuditService.java`, region: 'required', highlight: [1] },
    },
    {
      id: 'requires-new',
      visible: [...BASE, 'tx2'],
      highlight: ['audit', 'tx2'],
      packets: [
        { link: 'l-booking-audit', label: 'logRequiresNew()' },
        { link: 'l-audit-tx2', label: 'BEGIN · COMMIT' },
        { link: 'l-booking-tx1', label: 'ROLLBACK' },
      ],
      code: { file: `${MAIN}/AuditService.java`, region: 'requires-new', highlight: [1, 4] },
    },
    {
      id: 'rollback-only',
      visible: ['athlete', 'context', 'booking', 'loyalty', 'tx1', 'db'],
      highlight: ['loyalty', 'tx1'],
      packets: [
        { link: 'l-booking-loyalty', label: 'addPoints() ✗' },
        { link: 'l-loyalty-tx1', label: 'rollback-only' },
      ],
      code: { file: `${MAIN}/BookingService.java`, region: 'rollback-only', highlight: [5, 6, 9] },
    },
    {
      id: 'nested',
      visible: ['athlete', 'context', 'booking', 'loyalty', 'tx1', 'db'],
      highlight: ['loyalty'],
      packets: [{ link: 'l-loyalty-tx1', label: 'SAVEPOINT' }],
      code: { file: `${MAIN}/LoyaltyService.java`, region: 'nested', highlight: [1, 4] },
    },
    {
      id: 'strict',
      visible: ['context', 'booking', 'strict', 'tx1', 'db'],
      highlight: ['strict'],
      packets: [{ link: 'l-booking-strict', label: 'MANDATORY ✓ · NEVER ✗' }],
      code: { file: `${MAIN}/StrictServices.java`, region: 'strict', highlight: [1, 6, 11, 16] },
    },
    {
      id: 'rules',
      visible: ['context', 'invoice', 'tx1', 'db'],
      highlight: ['invoice'],
      packets: [{ link: 'l-invoice-tx1', label: 'rollbackFor' }],
      code: { file: `${MAIN}/InvoiceService.java`, region: 'rules', highlight: [1, 7] },
    },
    {
      id: 'self-call',
      visible: ['athlete', 'context', 'booking', 'tx1', 'db'],
      highlight: ['booking'],
      packets: [{ link: 'l-booking-tx1', label: 'one transaction only' }],
      code: { file: `${TEST}/PropagationTest.java`, region: 'self-test', highlight: [3, 4] },
    },
    {
      id: 'recap',
      visible: [...BASE, 'loyalty', 'tx2'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/AuditService.java`, region: 'requires-new', highlight: [1] },
    },
  ],
};

export default scene;
