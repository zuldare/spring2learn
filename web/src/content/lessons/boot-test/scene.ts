import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'testing';

const TEST = 'testing/boot-test/src/test/java/com/spring2learn/box/boottest';

/*
 * Layout (screen grid): the test drives the application along one row: the client (MockMvc or
 * TestRestTemplate, same spot) → controller → service → payment gateway. What each kind of test loads
 * is shown by which blocks are visible. The real gateway, its @MockitoBean replacement and the
 * @TestConfiguration fake share one spot, as do the real service and its mock. JacksonTester stands
 * alone below the controller for the JSON slice.
 */
const entities: Entity[] = [
  { id: 'junit', kind: 'actor', label: 'JUnit 5', ...actorAt(-24, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'Test ApplicationContext', ...platformAround([[-12, 0], [24, 0], [0, 12]]), tone: 'neutral' },
  { id: 'mockmvc', kind: 'block', label: 'MockMvc', ...cell(-12, 0), tone: 'accent', icon: 'arrow-in' },
  { id: 'rest', kind: 'block', label: 'TestRestTemplate', ...cell(-12, 0), tone: 'accent', icon: 'plug' },
  { id: 'controller', kind: 'block', label: 'MembershipController', ...cell(0, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'service', kind: 'block', label: 'MembershipService', ...cell(12, 0), tone: 'neutral', icon: 'ticket' },
  { id: 'mockService', kind: 'block', label: '@MockitoBean service', ...cell(12, 0), tone: 'warn', icon: 'tag' },
  { id: 'bank', kind: 'block', label: 'BankPaymentGateway', ...cell(24, 0), tone: 'danger', icon: 'warning' },
  { id: 'mockBank', kind: 'block', label: '@MockitoBean gateway', ...cell(24, 0), tone: 'warn', icon: 'tag' },
  { id: 'fakeBank', kind: 'block', label: '@TestConfiguration bank', ...cell(24, 0), tone: 'warn', icon: 'key' },
  { id: 'json', kind: 'block', label: 'JacksonTester', ...cell(0, 12), tone: 'accent', icon: 'file' },
];

const FULL = ['junit', 'context', 'mockmvc', 'controller', 'service', 'mockBank'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-junit-mockmvc', from: 'junit', to: 'mockmvc', style: 'call' },
    { id: 'l-junit-rest', from: 'junit', to: 'rest', style: 'call' },
    { id: 'l-junit-service', from: 'junit', to: 'service', style: 'call' },
    { id: 'l-junit-json', from: 'junit', to: 'json', style: 'call' },
    { id: 'l-mockmvc-controller', from: 'mockmvc', to: 'controller', style: 'call' },
    { id: 'l-rest-controller', from: 'rest', to: 'controller', style: 'call' },
    { id: 'l-controller-service', from: 'controller', to: 'service', style: 'call' },
    { id: 'l-controller-mockservice', from: 'controller', to: 'mockService', style: 'call' },
    { id: 'l-service-bank', from: 'service', to: 'bank', style: 'call' },
    { id: 'l-service-mockbank', from: 'service', to: 'mockBank', style: 'call' },
    { id: 'l-service-fakebank', from: 'service', to: 'fakeBank', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['junit', 'context', 'controller', 'service', 'bank'],
      highlight: ['bank'],
      packets: [
        { link: 'l-junit-service', label: 'renew("Ana")' },
        { link: 'l-service-bank', label: 'charge() 💥' },
      ],
      code: { file: `${TEST}/before/EverythingTest.java`, region: 'everything', highlight: [2, 9, 10] },
    },
    {
      id: 'spring-boot-test',
      visible: FULL,
      highlight: ['context', 'mockmvc'],
      packets: [{ link: 'l-junit-mockmvc', label: 'perform(post)' }],
      code: { file: `${TEST}/MockMvcFullContextTest.java`, region: 'full-context', highlight: [1, 2] },
    },
    {
      id: 'mockito-bean',
      visible: FULL,
      highlight: ['mockBank'],
      packets: [
        { link: 'l-mockmvc-controller', label: 'POST renew' },
        { link: 'l-controller-service', label: 'renew()' },
        { link: 'l-service-mockbank', label: 'charge() → true' },
      ],
      code: { file: `${TEST}/MockMvcFullContextTest.java`, region: 'full-context', highlight: [7, 8, 12] },
    },
    {
      id: 'web-slice',
      visible: ['junit', 'context', 'mockmvc', 'controller', 'mockService'],
      highlight: ['controller', 'mockmvc'],
      packets: [{ link: 'l-junit-mockmvc', label: 'GET /api/memberships/Ana' }],
      code: { file: `${TEST}/web/MembershipControllerSliceTest.java`, region: 'web-slice', highlight: [1, 4] },
    },
    {
      id: 'mock-service',
      visible: ['junit', 'context', 'mockmvc', 'controller', 'mockService'],
      highlight: ['mockService'],
      packets: [{ link: 'l-controller-mockservice', label: 'given(find).willReturn' }],
      code: { file: `${TEST}/web/MembershipControllerSliceTest.java`, region: 'web-slice', highlight: [6, 7, 11, 12] },
    },
    {
      id: 'real-server',
      visible: ['junit', 'context', 'rest', 'controller', 'service', 'fakeBank'],
      highlight: ['rest'],
      packets: [
        { link: 'l-junit-rest', label: 'postForEntity()' },
        { link: 'l-rest-controller', label: 'HTTP :port' },
      ],
      code: { file: `${TEST}/RealServerTest.java`, region: 'real-server', highlight: [1, 5, 6, 18] },
    },
    {
      id: 'test-configuration',
      visible: ['junit', 'context', 'rest', 'controller', 'service', 'fakeBank'],
      highlight: ['fakeBank'],
      packets: [{ link: 'l-service-fakebank', label: '@Primary fake' }],
      code: { file: `${TEST}/RealServerTest.java`, region: 'real-server', highlight: [3, 8, 10] },
    },
    {
      id: 'slices',
      visible: ['junit', 'context', 'json'],
      highlight: ['json'],
      packets: [{ link: 'l-junit-json', label: 'write · parse' }],
      code: { file: `${TEST}/MembershipJsonTest.java`, region: 'json-slice', highlight: [1, 4, 10, 11] },
    },
    {
      id: 'recap',
      visible: FULL,
      highlight: [],
      packets: [],
      code: { file: `${TEST}/MockMvcFullContextTest.java`, region: 'full-context', highlight: [1, 2, 7] },
    },
  ],
};

export default scene;
