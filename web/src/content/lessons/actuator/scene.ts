import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'boot';

const MAIN = 'boot/actuator/src/main/java/com/spring2learn/box/actuator';
const TEST = 'boot/actuator/src/test/java/com/spring2learn/box/actuator';

/*
 * Layout (screen grid): operations call the Actuator entry point on the left; the endpoints fan out
 * in the row below it (health, info, metrics) with the custom boxstatus endpoint above; what feeds each
 * endpoint sits one row lower (health indicator, info contributor, meter registry) and the box itself
 * (rowers, booking service) at the bottom. The hand-made status controller shares Actuator's spot.
 */
const entities: Entity[] = [
  { id: 'ops', kind: 'actor', label: 'Ops / load balancer', ...actorAt(-27, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-14, 0], [6, -8], [-24, 20], [22, 28], [-14, 30]]), tone: 'neutral' },
  { id: 'actuator', kind: 'block', label: '/actuator', ...cell(-14, 0), tone: 'accent', icon: 'gear' },
  { id: 'legacy', kind: 'block', label: 'StatusController', ...cell(-14, 0), tone: 'danger', icon: 'warning' },
  { id: 'health', kind: 'block', label: 'health', ...cell(-18, 10), tone: 'neutral', icon: 'heart' },
  { id: 'info', kind: 'block', label: 'info', ...cell(-6, 10), tone: 'neutral', icon: 'file' },
  { id: 'metrics', kind: 'block', label: 'metrics', ...cell(6, 10), tone: 'neutral', icon: 'board' },
  { id: 'custom', kind: 'block', label: 'boxstatus @Endpoint', ...cell(6, -8), tone: 'accent', icon: 'plug' },
  { id: 'indicator', kind: 'block', label: 'EquipmentHealthIndicator', ...cell(-24, 20), tone: 'warn', icon: 'heart' },
  { id: 'contributor', kind: 'block', label: 'BoxInfoContributor', ...cell(-2, 22), tone: 'warn', icon: 'tag' },
  { id: 'registry', kind: 'block', label: 'MeterRegistry', ...cell(12, 20), tone: 'warn', icon: 'timer' },
  { id: 'rowers', kind: 'block', label: 'Equipment (rowers)', ...cell(-14, 30), tone: 'neutral', icon: 'gear' },
  { id: 'booking', kind: 'block', label: 'BookingService', ...cell(22, 28), tone: 'neutral', icon: 'calendar' },
];

const ACT = ['ops', 'context', 'actuator', 'health', 'info', 'metrics'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-ops-actuator', from: 'ops', to: 'actuator', style: 'call' },
    { id: 'l-ops-legacy', from: 'ops', to: 'legacy', style: 'call' },
    { id: 'l-actuator-health', from: 'actuator', to: 'health', style: 'call' },
    { id: 'l-actuator-info', from: 'actuator', to: 'info', style: 'call' },
    { id: 'l-actuator-metrics', from: 'actuator', to: 'metrics', style: 'call' },
    { id: 'l-actuator-custom', from: 'actuator', to: 'custom', style: 'call' },
    { id: 'l-health-indicator', from: 'health', to: 'indicator', style: 'call' },
    { id: 'l-info-contributor', from: 'info', to: 'contributor', style: 'call' },
    { id: 'l-metrics-registry', from: 'metrics', to: 'registry', style: 'call' },
    { id: 'l-indicator-rowers', from: 'indicator', to: 'rowers', style: 'call' },
    { id: 'l-booking-registry', from: 'booking', to: 'registry', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['ops', 'legacy'],
      highlight: ['legacy'],
      packets: [{ link: 'l-ops-legacy', label: 'GET /legacy/status' }],
      code: { file: `${MAIN}/before/StatusController.java`, region: 'hand-made', highlight: [6] },
    },
    {
      id: 'endpoints',
      visible: ACT,
      highlight: ['actuator'],
      packets: [{ link: 'l-ops-actuator', label: 'GET /actuator' }],
      code: { file: `${TEST}/ActuatorTest.java`, region: 'exposure-test', highlight: [3] },
    },
    {
      id: 'exposure',
      visible: ACT,
      highlight: ['actuator', 'health', 'info', 'metrics'],
      packets: [{ link: 'l-actuator-health', label: 'exposed' }],
      code: { file: `${TEST}/ActuatorTest.java`, region: 'exposure-test', highlight: [4] },
    },
    {
      id: 'health',
      visible: [...ACT, 'indicator', 'rowers'],
      highlight: ['indicator'],
      packets: [
        { link: 'l-health-indicator', label: 'health()' },
        { link: 'l-indicator-rowers', label: 'workingRowers' },
      ],
      code: { file: `${MAIN}/EquipmentHealthIndicator.java`, region: 'health', highlight: [2, 10, 12, 13] },
    },
    {
      id: 'health-status',
      visible: [...ACT, 'indicator', 'rowers'],
      highlight: ['health', 'rowers'],
      packets: [{ link: 'l-ops-actuator', label: '503 DOWN', reverse: true }],
      code: { file: `${TEST}/ActuatorTest.java`, region: 'health-test', highlight: [5, 6, 8, 10, 11] },
    },
    {
      id: 'info',
      visible: [...ACT, 'contributor'],
      highlight: ['info', 'contributor'],
      packets: [{ link: 'l-info-contributor', label: 'contribute()' }],
      code: { file: `${MAIN}/BoxInfoContributor.java`, region: 'info', highlight: [2, 5] },
    },
    {
      id: 'metrics',
      visible: [...ACT, 'registry', 'booking'],
      highlight: ['registry', 'booking'],
      packets: [
        { link: 'l-booking-registry', label: 'box.bookings +1' },
        { link: 'l-metrics-registry', label: '?tag=wod:Fran' },
      ],
      code: { file: `${MAIN}/BookingService.java`, region: 'metrics', highlight: [3, 8, 12, 13, 14] },
    },
    {
      id: 'custom',
      visible: [...ACT, 'custom'],
      highlight: ['custom'],
      packets: [{ link: 'l-actuator-custom', label: 'GET · POST' }],
      code: { file: `${MAIN}/BoxStatusEndpoint.java`, region: 'endpoint', highlight: [2, 10, 15] },
    },
    {
      id: 'recap',
      visible: [...ACT, 'custom', 'indicator', 'contributor', 'registry', 'rowers', 'booking'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/EquipmentHealthIndicator.java`, region: 'health', highlight: [2, 12] },
    },
  ],
};

export default scene;
