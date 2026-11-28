import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, IFACE, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/component-scan/src/main/java/com/spring2learn/box/scan';
const TEST = 'core/component-scan/src/test/java/com/spring2learn/box/scan';

/*
 * Layout (screen grid): the scan configuration on top; CheckoutService and MembershipRepository
 * in the upper row; the PaymentMethod contract below the service; the four annotated
 * implementations along the bottom row. ManualPaymentConfig shares the configuration spot and
 * Receipts (the ambiguous consumer) shares CheckoutService's spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-21, -7), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-18, 10], [10, 18], [0, -6], [-14, 18], [8, 2]]), tone: 'neutral' },
  { id: 'config', kind: 'block', label: 'BoxScanConfig', ...cell(0, -6), tone: 'accent', icon: 'file' },
  { id: 'manual', kind: 'block', label: 'ManualPaymentConfig', ...cell(0, -6), tone: 'danger', icon: 'file' },
  { id: 'checkout', kind: 'block', label: 'CheckoutService', ...cell(-10, 2), tone: 'neutral', icon: 'ticket' },
  { id: 'receipts', kind: 'block', label: 'Receipts', ...cell(-10, 2), tone: 'danger', icon: 'warning' },
  { id: 'repo', kind: 'block', label: 'MembershipRepository', ...cell(8, 2), tone: 'neutral', icon: 'db' },
  { id: 'iface', kind: 'interface', label: 'PaymentMethod', ...cell(-2, 10, IFACE), tone: 'neutral' },
  { id: 'loyalty', kind: 'interface', label: 'LoyaltyProgram?', ...cell(-18, 10, IFACE), tone: 'warn' },
  { id: 'card', kind: 'block', label: 'cardPayment', ...cell(-14, 18), tone: 'neutral', icon: 'key' },
  { id: 'cash', kind: 'block', label: 'cashPayment', ...cell(-6, 18), tone: 'neutral', icon: 'ticket' },
  { id: 'bizum', kind: 'block', label: 'bizum', ...cell(2, 18), tone: 'neutral', icon: 'bell' },
  { id: 'legacy', kind: 'block', label: 'LegacyPayment', ...cell(10, 18), tone: 'danger', icon: 'warning' },
];

const BEANS = ['context', 'config', 'checkout', 'repo', 'iface', 'card', 'cash', 'bizum'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-checkout', from: 'athlete', to: 'checkout', style: 'call' },
    { id: 'l-manual-card', from: 'manual', to: 'card', style: 'call' },
    { id: 'l-manual-cash', from: 'manual', to: 'cash', style: 'call' },
    { id: 'l-manual-bizum', from: 'manual', to: 'bizum', style: 'call' },
    { id: 'l-config-card', from: 'config', to: 'card', style: 'call' },
    { id: 'l-config-repo', from: 'config', to: 'repo', style: 'call' },
    { id: 'l-config-legacy', from: 'config', to: 'legacy', style: 'call' },
    { id: 'l-card-iface', from: 'card', to: 'iface', style: 'implements' },
    { id: 'l-cash-iface', from: 'cash', to: 'iface', style: 'implements' },
    { id: 'l-bizum-iface', from: 'bizum', to: 'iface', style: 'implements' },
    { id: 'l-iface-checkout', from: 'iface', to: 'checkout', style: 'injects' },
    { id: 'l-iface-receipts', from: 'iface', to: 'receipts', style: 'injects' },
    { id: 'l-repo-checkout', from: 'repo', to: 'checkout', style: 'injects' },
    { id: 'l-loyalty-checkout', from: 'loyalty', to: 'checkout', style: 'injects' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['manual', 'card', 'cash', 'bizum'],
      highlight: ['manual'],
      packets: [
        { link: 'l-manual-card', label: '@Bean' },
        { link: 'l-manual-bizum', label: '@Bean' },
      ],
      code: { file: `${MAIN}/before/ManualPaymentConfig.java`, region: 'manual', highlight: [4, 9, 14, 18] },
    },
    {
      id: 'scan',
      visible: [...BEANS, 'legacy'],
      highlight: ['config', 'legacy'],
      packets: [
        { link: 'l-config-card', label: 'found' },
        { link: 'l-config-legacy', label: 'excluded' },
      ],
      code: { file: `${MAIN}/BoxScanConfig.java`, region: 'scan', highlight: [2, 3, 4] },
    },
    {
      id: 'stereotypes',
      visible: BEANS,
      highlight: ['repo', 'checkout'],
      packets: [{ link: 'l-config-repo', label: '@Repository' }],
      code: { file: `${MAIN}/members/MembershipRepository.java`, region: 'stereotype', highlight: [1] },
    },
    {
      id: 'ambiguous',
      visible: ['context', 'receipts', 'iface', 'cash', 'bizum'],
      highlight: ['receipts', 'cash', 'bizum'],
      packets: [{ link: 'l-iface-receipts', label: 'which one?' }],
      code: { file: `${TEST}/AmbiguityTest.java`, region: 'ambiguous', highlight: [3, 9, 10, 11] },
    },
    {
      id: 'primary',
      visible: BEANS,
      highlight: ['card', 'checkout'],
      packets: [{ link: 'l-iface-checkout', label: '@Primary' }],
      code: { file: `${MAIN}/payments/CardPayment.java`, region: 'card', highlight: [1, 2] },
    },
    {
      id: 'qualifier',
      visible: BEANS,
      highlight: ['checkout', 'iface'],
      packets: [{ link: 'l-iface-checkout', label: 'List · Map' }],
      code: { file: `${MAIN}/CheckoutService.java`, region: 'inject', highlight: [3, 4, 5, 6] },
    },
    {
      id: 'optional',
      visible: [...BEANS, 'loyalty'],
      highlight: ['loyalty'],
      packets: [{ link: 'l-loyalty-checkout', label: 'empty' }],
      code: { file: `${MAIN}/CheckoutService.java`, region: 'collections', highlight: [11, 12] },
    },
    {
      id: 'request',
      visible: ['athlete', ...BEANS],
      highlight: ['checkout'],
      packets: [
        { link: 'l-athlete-checkout', label: 'method=bizum' },
        { link: 'l-iface-checkout', label: 'charge()', reverse: true },
      ],
      code: { file: `${TEST}/ScanTest.java`, region: 'resolution', highlight: [6, 7, 8, 9, 10] },
    },
    {
      id: 'recap',
      visible: BEANS,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/CheckoutService.java`, region: 'inject', highlight: [2, 3, 4, 5, 6, 7] },
    },
  ],
};

export default scene;
