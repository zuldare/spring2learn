import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'web';

const MAIN = 'web/rest-controllers/src/main/java/com/spring2learn/box/rest';
const TEST = 'web/rest-controllers/src/test/java/com/spring2learn/box/rest';

/*
 * Layout (screen grid): the request row on top (client → DispatcherServlet → BookingController →
 * BookingStore); the DispatcherServlet's collaborators for REST in the row below: the Jackson
 * converter, Bean Validation and the @RestControllerAdvice. The naive controller shares
 * BookingController's spot.
 */
const entities: Entity[] = [
  { id: 'client', kind: 'actor', label: 'API client', ...actorAt(-26, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-14, 0], [14, 0], [-22, 12], [8, 12]]), tone: 'neutral' },
  { id: 'dispatcher', kind: 'block', label: 'DispatcherServlet', ...cell(-14, 0), tone: 'neutral', icon: 'gear' },
  { id: 'naive', kind: 'block', label: 'NaiveBookingController', ...cell(0, 0), tone: 'danger', icon: 'warning' },
  { id: 'controller', kind: 'block', label: 'BookingController', ...cell(0, 0), tone: 'accent', icon: 'arrow-in' },
  { id: 'store', kind: 'block', label: 'BookingStore', ...cell(14, 0), tone: 'neutral', icon: 'db' },
  { id: 'converter', kind: 'block', label: 'Jackson converter', ...cell(-22, 12), tone: 'warn', icon: 'tag' },
  { id: 'validator', kind: 'block', label: 'Bean Validation', ...cell(-8, 12), tone: 'warn', icon: 'shield' },
  { id: 'advice', kind: 'block', label: 'ApiErrors (advice)', ...cell(8, 12), tone: 'warn', icon: 'warning' },
];

const REST = ['client', 'context', 'dispatcher', 'controller', 'store', 'converter', 'validator', 'advice'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-client-dispatcher', from: 'client', to: 'dispatcher', style: 'call' },
    { id: 'l-dispatcher-naive', from: 'dispatcher', to: 'naive', style: 'call' },
    { id: 'l-dispatcher-controller', from: 'dispatcher', to: 'controller', style: 'call' },
    { id: 'l-controller-store', from: 'controller', to: 'store', style: 'call' },
    { id: 'l-dispatcher-converter', from: 'dispatcher', to: 'converter', style: 'call' },
    { id: 'l-dispatcher-validator', from: 'dispatcher', to: 'validator', style: 'call' },
    { id: 'l-dispatcher-advice', from: 'dispatcher', to: 'advice', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['client', 'dispatcher', 'naive'],
      highlight: ['naive'],
      packets: [
        { link: 'l-client-dispatcher', label: 'GET /getBooking/2' },
        { link: 'l-dispatcher-naive', label: '200 "not found"', reverse: true },
      ],
      code: { file: `${MAIN}/before/NaiveBookingController.java`, region: 'naive', highlight: [4, 7] },
    },
    {
      id: 'resource',
      visible: REST,
      highlight: ['controller'],
      packets: [
        { link: 'l-client-dispatcher', label: 'GET /api/bookings/1' },
        { link: 'l-dispatcher-controller', label: 'one(1)' },
      ],
      code: { file: `${MAIN}/web/BookingController.java`, region: 'resource', highlight: [1, 2, 10, 11, 15] },
    },
    {
      id: 'request-body',
      visible: REST,
      highlight: ['converter'],
      packets: [
        { link: 'l-client-dispatcher', label: 'POST {json}' },
        { link: 'l-dispatcher-converter', label: 'JSON → record' },
      ],
      code: { file: `${MAIN}/web/BookingController.java`, region: 'create', highlight: [1, 2] },
    },
    {
      id: 'created',
      visible: REST,
      highlight: ['controller', 'store'],
      packets: [
        { link: 'l-controller-store', label: 'add()' },
        { link: 'l-client-dispatcher', label: '201 + Location', reverse: true },
      ],
      code: { file: `${MAIN}/web/BookingController.java`, region: 'create', highlight: [4, 5, 6] },
    },
    {
      id: 'status',
      visible: REST,
      highlight: ['controller'],
      packets: [{ link: 'l-client-dispatcher', label: '204 · 409', reverse: true }],
      code: { file: `${MAIN}/web/BookingController.java`, region: 'update-delete', highlight: [1, 3, 6, 7] },
    },
    {
      id: 'validation',
      visible: REST,
      highlight: ['validator'],
      packets: [{ link: 'l-dispatcher-validator', label: '@Valid ✗' }],
      code: { file: `${TEST}/web/BookingApiTest.java`, region: 'validation-test', highlight: [4, 5, 6] },
    },
    {
      id: 'advice',
      visible: REST,
      highlight: ['advice'],
      packets: [{ link: 'l-dispatcher-advice', label: 'BookingNotFound' }],
      code: { file: `${MAIN}/web/ApiErrors.java`, region: 'advice', highlight: [1, 4, 5, 6, 9] },
    },
    {
      id: 'negotiation',
      visible: REST,
      highlight: ['dispatcher', 'converter'],
      packets: [{ link: 'l-client-dispatcher', label: '415 · 406 · 405', reverse: true }],
      code: { file: `${TEST}/web/BookingApiTest.java`, region: 'negotiation', highlight: [3, 4, 5, 6, 7, 8] },
    },
    {
      id: 'recap',
      visible: REST,
      highlight: [],
      packets: [],
      code: { file: `${TEST}/web/BookingApiTest.java`, region: 'created-test', highlight: [4, 5, 8, 10] },
    },
  ],
};

export default scene;
