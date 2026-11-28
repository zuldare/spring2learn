import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'web';

const MAIN = 'web/rest-client/src/main/java/com/spring2learn/box/client';
const TEST = 'web/rest-client/src/test/java/com/spring2learn/box/client';

/*
 * Layout (screen grid): the box's request row on top (athlete → WodController → the HTTP client);
 * the external whiteboard API stands off the platform on the right (MockRestServiceServer takes its
 * place in the tests); the client's helpers below: message converters and the status handling.
 * The three client flavours (HttpURLConnection, RestTemplate, RestClient) share one spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-24, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-12, 0], [2, 0], [-6, 12], [10, 12]]), tone: 'neutral' },
  { id: 'controller', kind: 'block', label: 'WodController', ...cell(-12, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'raw', kind: 'block', label: 'UrlConnectionWodClient', ...cell(2, 0), tone: 'danger', icon: 'warning' },
  { id: 'legacy', kind: 'block', label: 'LegacyWodClient (RestTemplate)', ...cell(2, 0), tone: 'neutral', icon: 'plug' },
  { id: 'client', kind: 'block', label: 'WodClient (RestClient)', ...cell(2, 0), tone: 'accent', icon: 'plug' },
  { id: 'external', kind: 'block', label: 'Whiteboard API', ...cell(25, 6, undefined, 0), tone: 'neutral', icon: 'board' },
  { id: 'mock', kind: 'block', label: 'MockRestServiceServer', ...cell(25, 6, undefined, 0), tone: 'warn', icon: 'board' },
  { id: 'converters', kind: 'block', label: 'HttpMessageConverters', ...cell(-6, 12), tone: 'warn', icon: 'tag' },
  { id: 'status', kind: 'block', label: 'status handlers', ...cell(10, 12), tone: 'warn', icon: 'warning' },
];

const MODERN = ['athlete', 'context', 'controller', 'client', 'external', 'converters', 'status'];
const LEGACY = ['athlete', 'context', 'controller', 'legacy', 'external', 'converters', 'status'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-controller', from: 'athlete', to: 'controller', style: 'call' },
    { id: 'l-controller-raw', from: 'controller', to: 'raw', style: 'call' },
    { id: 'l-controller-legacy', from: 'controller', to: 'legacy', style: 'call' },
    { id: 'l-controller-client', from: 'controller', to: 'client', style: 'call' },
    { id: 'l-raw-external', from: 'raw', to: 'external', style: 'call' },
    { id: 'l-legacy-external', from: 'legacy', to: 'external', style: 'call' },
    { id: 'l-client-external', from: 'client', to: 'external', style: 'call' },
    { id: 'l-client-mock', from: 'client', to: 'mock', style: 'call' },
    { id: 'l-legacy-converters', from: 'legacy', to: 'converters', style: 'call' },
    { id: 'l-client-converters', from: 'client', to: 'converters', style: 'call' },
    { id: 'l-legacy-status', from: 'legacy', to: 'status', style: 'call' },
    { id: 'l-client-status', from: 'client', to: 'status', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'controller', 'raw', 'external'],
      highlight: ['raw'],
      packets: [
        { link: 'l-controller-raw', label: 'todayAsJson()' },
        { link: 'l-raw-external', label: 'openConnection()' },
      ],
      code: { file: `${MAIN}/before/UrlConnectionWodClient.java`, region: 'raw', highlight: [10, 13, 17] },
    },
    {
      id: 'rest-template',
      visible: LEGACY,
      highlight: ['legacy', 'converters'],
      packets: [
        { link: 'l-legacy-external', label: 'GET /wods/today' },
        { link: 'l-legacy-converters', label: 'JSON → Wod' },
      ],
      code: { file: `${MAIN}/LegacyWodClient.java`, region: 'read', highlight: [2, 6, 10] },
    },
    {
      id: 'write',
      visible: LEGACY,
      highlight: ['legacy'],
      packets: [{ link: 'l-legacy-external', label: 'POST · PUT · DELETE' }],
      code: { file: `${MAIN}/LegacyWodClient.java`, region: 'write', highlight: [2, 6, 10, 14, 15] },
    },
    {
      id: 'errors',
      visible: LEGACY,
      highlight: ['status'],
      packets: [{ link: 'l-legacy-status', label: '404 → exception' }],
      code: { file: `${TEST}/LegacyWodClientTest.java`, region: 'errors', highlight: [6, 7, 8, 9] },
    },
    {
      id: 'rest-client',
      visible: MODERN,
      highlight: ['client'],
      packets: [
        { link: 'l-controller-client', label: 'today()' },
        { link: 'l-client-external', label: 'get().retrieve()' },
      ],
      code: { file: `${MAIN}/WodClient.java`, region: 'fluent', highlight: [2, 3, 5, 6, 11, 17] },
    },
    {
      id: 'on-status',
      visible: MODERN,
      highlight: ['status', 'client'],
      packets: [{ link: 'l-client-status', label: 'onStatus(404)' }],
      code: { file: `${MAIN}/WodClient.java`, region: 'on-status', highlight: [4, 5] },
    },
    {
      id: 'builder',
      visible: MODERN,
      highlight: ['context', 'client', 'converters'],
      packets: [{ link: 'l-client-converters', label: 'customized builder' }],
      code: { file: `${MAIN}/WodClient.java`, region: 'builder', highlight: [1, 2] },
    },
    {
      id: 'testing',
      visible: ['context', 'client', 'mock', 'converters', 'status'],
      highlight: ['mock'],
      packets: [{ link: 'l-client-mock', label: 'expected request' }],
      code: { file: `${TEST}/WodClientTest.java`, region: 'mock-server', highlight: [1, 5, 9, 10, 13, 14] },
    },
    {
      id: 'recap',
      visible: MODERN,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/WodClient.java`, region: 'fluent', highlight: [2, 5, 6] },
    },
  ],
};

export default scene;
