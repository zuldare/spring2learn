import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'testing';

const TEST = 'testing/spring-test/src/test/java/com/spring2learn/box/testing';

/*
 * Layout (screen grid): JUnit on the left calls into the Spring TestContext pipeline along the top row
 * (SpringExtension → TestContextManager → context cache); the cached contexts hang below the cache;
 * the unit-test corner (service + Mockito mock) sits on the lower left and the SQL script below the
 * first context. The hand-built context shares the extension's spot.
 */
const entities: Entity[] = [
  { id: 'junit', kind: 'actor', label: 'JUnit 5', ...actorAt(-24, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'Test JVM', ...platformAround([[-12, 0], [12, 0], [-22, 12], [18, 12], [-4, 22]]), tone: 'neutral' },
  { id: 'manual', kind: 'block', label: 'new …ApplicationContext()', ...cell(-12, 0), tone: 'danger', icon: 'warning' },
  { id: 'extension', kind: 'block', label: 'SpringExtension', ...cell(-12, 0), tone: 'accent', icon: 'plug' },
  { id: 'manager', kind: 'block', label: 'TestContextManager', ...cell(0, 0), tone: 'neutral', icon: 'gear' },
  { id: 'cache', kind: 'block', label: 'context cache', ...cell(12, 0), tone: 'warn', icon: 'db' },
  { id: 'ctx1', kind: 'block', label: 'context #1', ...cell(4, 12), tone: 'neutral', icon: 'leaf' },
  { id: 'ctx2', kind: 'block', label: 'context #2', ...cell(18, 12), tone: 'neutral', icon: 'leaf' },
  { id: 'service', kind: 'block', label: 'LeaderboardService', ...cell(-10, 12), tone: 'neutral', icon: 'medal' },
  { id: 'mock', kind: 'block', label: 'mock(ResultRepository)', ...cell(-22, 12), tone: 'warn', icon: 'tag' },
  { id: 'sql', kind: 'block', label: 'fran-results.sql', ...cell(-4, 22), tone: 'neutral', icon: 'file' },
];

const PIPE = ['junit', 'context', 'extension', 'manager', 'cache', 'ctx1'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-junit-manual', from: 'junit', to: 'manual', style: 'call' },
    { id: 'l-junit-extension', from: 'junit', to: 'extension', style: 'call' },
    { id: 'l-extension-manager', from: 'extension', to: 'manager', style: 'call' },
    { id: 'l-manager-cache', from: 'manager', to: 'cache', style: 'call' },
    { id: 'l-cache-ctx1', from: 'cache', to: 'ctx1', style: 'call' },
    { id: 'l-cache-ctx2', from: 'cache', to: 'ctx2', style: 'call' },
    { id: 'l-junit-service', from: 'junit', to: 'service', style: 'call' },
    { id: 'l-service-mock', from: 'service', to: 'mock', style: 'call' },
    { id: 'l-sql-ctx1', from: 'sql', to: 'ctx1', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['junit', 'manual'],
      highlight: ['manual'],
      packets: [{ link: 'l-junit-manual', label: 'build · refresh · close' }],
      code: { file: `${TEST}/before/ManualContextTest.java`, region: 'manual', highlight: [3, 6, 7, 10] },
    },
    {
      id: 'unit',
      visible: ['junit', 'context', 'service', 'mock'],
      highlight: ['service', 'mock'],
      packets: [
        { link: 'l-junit-service', label: 'podium("Fran")' },
        { link: 'l-service-mock', label: 'fastest()' },
      ],
      code: { file: `${TEST}/LeaderboardServiceUnitTest.java`, region: 'unit', highlight: [2, 3, 7, 15] },
    },
    {
      id: 'junit-config',
      visible: PIPE,
      highlight: ['extension', 'manager'],
      packets: [
        { link: 'l-junit-extension', label: '@SpringJUnitConfig' },
        { link: 'l-extension-manager', label: 'prepare test' },
      ],
      code: { file: `${TEST}/LeaderboardIntegrationTest.java`, region: 'junit-config', highlight: [1, 5, 6] },
    },
    {
      id: 'cache',
      visible: PIPE,
      highlight: ['cache', 'ctx1'],
      packets: [{ link: 'l-cache-ctx1', label: 'same key: reuse' }],
      code: { file: `${TEST}/cache/FirstCachedTest.java`, region: 'cache', highlight: [1, 5, 9, 10] },
    },
    {
      id: 'dirties',
      visible: [...PIPE, 'ctx2'],
      highlight: ['ctx2'],
      packets: [{ link: 'l-cache-ctx2', label: '@DirtiesContext → new' }],
      code: { file: `${TEST}/DirtiesContextTest.java`, region: 'dirties', highlight: [18, 26, 27] },
    },
    {
      id: 'profiles',
      visible: [...PIPE, 'ctx2'],
      highlight: ['cache'],
      packets: [{ link: 'l-manager-cache', label: 'key: classes + profiles + props' }],
      code: { file: `${TEST}/LeaderboardIntegrationTest.java`, region: 'junit-config', highlight: [2, 3] },
    },
    {
      id: 'sql',
      visible: [...PIPE, 'sql'],
      highlight: ['sql', 'ctx1'],
      packets: [{ link: 'l-sql-ctx1', label: 'INSERT … then ROLLBACK' }],
      code: { file: `${TEST}/LeaderboardIntegrationTest.java`, region: 'sql', highlight: [2, 3, 5, 11] },
    },
    {
      id: 'nested',
      visible: PIPE,
      highlight: ['manager'],
      packets: [{ link: 'l-extension-manager', label: 'static nested @Configuration' }],
      code: { file: `${TEST}/DirtiesContextTest.java`, region: 'dirties', highlight: [1, 6, 7] },
    },
    {
      id: 'recap',
      visible: [...PIPE, 'ctx2', 'sql', 'service', 'mock'],
      highlight: [],
      packets: [],
      code: { file: `${TEST}/LeaderboardIntegrationTest.java`, region: 'junit-config', highlight: [1, 2, 3] },
    },
  ],
};

export default scene;
