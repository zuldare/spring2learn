import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/aop-advice/src/main/java/com/spring2learn/box/advice';
const TEST = 'core/aop-advice/src/test/java/com/spring2learn/box/advice';

/*
 * Layout (screen grid): the request row on top (athlete → controller → proxy → target); the advice
 * types fan out in a row below the proxy, "on the way in" on the left (outer, around, before) and
 * "on the way out" on the right (after returning, after throwing, after). The retry step reuses the
 * proxy, target and around spots for the gateway.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-23, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-12, 0], [13, 0], [-21, 12], [23, 12]]), tone: 'neutral' },
  { id: 'controller', kind: 'block', label: 'PaymentController', ...cell(-12, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'manual', kind: 'block', label: 'ManualPaymentService', ...cell(1, 0), tone: 'danger', icon: 'warning' },
  { id: 'proxy', kind: 'block', label: 'PaymentService (proxy)', ...cell(1, 0), tone: 'accent', icon: 'shield' },
  { id: 'gwProxy', kind: 'block', label: 'GatewayClient (proxy)', ...cell(1, 0), tone: 'accent', icon: 'shield' },
  { id: 'target', kind: 'block', label: 'PaymentService', ...cell(13, 0), tone: 'neutral', icon: 'key' },
  { id: 'gateway', kind: 'block', label: 'GatewayClient', ...cell(13, 0), tone: 'warn', icon: 'plug' },
  { id: 'outer', kind: 'block', label: '@Order(1) outer', ...cell(-21, 12), tone: 'neutral', icon: 'shield' },
  { id: 'around', kind: 'block', label: '@Around', ...cell(-12, 12), tone: 'warn', icon: 'timer' },
  { id: 'retry', kind: 'block', label: 'RetryAspect @Around', ...cell(-12, 12), tone: 'warn', icon: 'timer' },
  { id: 'before', kind: 'block', label: '@Before', ...cell(-3, 12), tone: 'warn', icon: 'arrow-in' },
  { id: 'returning', kind: 'block', label: '@AfterReturning', ...cell(6, 12), tone: 'warn', icon: 'ticket' },
  { id: 'throwing', kind: 'block', label: '@AfterThrowing', ...cell(15, 12), tone: 'warn', icon: 'warning' },
  { id: 'after', kind: 'block', label: '@After', ...cell(23, 12), tone: 'warn', icon: 'bell' },
];

const ADVICE = ['outer', 'around', 'before', 'returning', 'throwing', 'after'];
const ALL = ['athlete', 'context', 'controller', 'proxy', 'target', ...ADVICE];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-controller', from: 'athlete', to: 'controller', style: 'call' },
    { id: 'l-controller-manual', from: 'controller', to: 'manual', style: 'call' },
    { id: 'l-controller-proxy', from: 'controller', to: 'proxy', style: 'call' },
    { id: 'l-proxy-target', from: 'proxy', to: 'target', style: 'call' },
    { id: 'l-proxy-outer', from: 'proxy', to: 'outer', style: 'call' },
    { id: 'l-proxy-around', from: 'proxy', to: 'around', style: 'call' },
    { id: 'l-proxy-before', from: 'proxy', to: 'before', style: 'call' },
    { id: 'l-proxy-returning', from: 'proxy', to: 'returning', style: 'call' },
    { id: 'l-proxy-throwing', from: 'proxy', to: 'throwing', style: 'call' },
    { id: 'l-proxy-after', from: 'proxy', to: 'after', style: 'call' },
    { id: 'l-gwproxy-retry', from: 'gwProxy', to: 'retry', style: 'call' },
    { id: 'l-gwproxy-gateway', from: 'gwProxy', to: 'gateway', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'controller', 'manual'],
      highlight: ['manual'],
      packets: [
        { link: 'l-athlete-controller', label: 'POST payment' },
        { link: 'l-controller-manual', label: 'charge()' },
      ],
      code: { file: `${MAIN}/before/ManualPaymentService.java`, region: 'manual', highlight: [4, 7, 10, 13] },
    },
    {
      id: 'before',
      visible: ['context', 'proxy', 'target', 'before'],
      highlight: ['before'],
      packets: [{ link: 'l-proxy-before', label: 'args(athlete, amount)' }],
      code: { file: `${MAIN}/aspect/PaymentAspect.java`, region: 'before', highlight: [1, 2, 5] },
    },
    {
      id: 'after',
      visible: ['context', 'proxy', 'target', 'before', 'returning', 'throwing', 'after'],
      highlight: ['returning', 'throwing', 'after'],
      packets: [{ link: 'l-proxy-returning', label: 'receipt' }],
      code: { file: `${MAIN}/aspect/PaymentAspect.java`, region: 'after-returning', highlight: [1, 2, 6, 7, 11] },
    },
    {
      id: 'around',
      visible: ['context', 'proxy', 'target', 'around', 'before', 'returning', 'throwing', 'after'],
      highlight: ['around'],
      packets: [{ link: 'l-proxy-around', label: 'proceed()' }],
      code: { file: `${MAIN}/aspect/PaymentAspect.java`, region: 'around', highlight: [1, 2, 6] },
    },
    {
      id: 'success',
      visible: ALL,
      highlight: ['proxy', 'target'],
      packets: [
        { link: 'l-athlete-controller', label: 'POST payment' },
        { link: 'l-controller-proxy', label: 'charge()' },
        { link: 'l-proxy-target', label: 'charge()' },
        { link: 'l-proxy-returning', label: 'receipt' },
      ],
      code: { file: `${TEST}/AdviceOrderTest.java`, region: 'success', highlight: [6, 7, 8, 9, 10, 11, 12] },
    },
    {
      id: 'failure',
      visible: ALL,
      highlight: ['throwing', 'after'],
      packets: [{ link: 'l-proxy-throwing', label: 'CardDeclined' }],
      code: { file: `${TEST}/AdviceOrderTest.java`, region: 'failure', highlight: [4, 8, 9, 17, 18] },
    },
    {
      id: 'order',
      visible: ALL,
      highlight: ['outer'],
      packets: [{ link: 'l-proxy-outer', label: '@Order(1)' }],
      code: { file: `${MAIN}/aspect/OuterAspect.java`, region: 'order', highlight: [3] },
    },
    {
      id: 'retry',
      visible: ['context', 'gwProxy', 'gateway', 'retry'],
      highlight: ['retry', 'gateway'],
      packets: [
        { link: 'l-gwproxy-retry', label: 'proceed() ×3' },
        { link: 'l-gwproxy-gateway', label: 'timeout, timeout, ok' },
      ],
      code: { file: `${MAIN}/aspect/RetryAspect.java`, region: 'retry', highlight: [6, 10, 11, 13] },
    },
    {
      id: 'recap',
      visible: ALL,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/aspect/PaymentAspect.java`, region: 'around', highlight: [1, 2, 6] },
    },
  ],
};

export default scene;
