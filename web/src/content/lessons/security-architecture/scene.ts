import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'security';

const MAIN = 'security/security-architecture/src/main/java/com/spring2learn/box/security';
const TEST = 'security/security-architecture/src/test/java/com/spring2learn/box/security';

/*
 * Layout (screen grid): the request row on top (athlete → DelegatingFilterProxy → FilterChainProxy →
 * SecurityFilterChain → controller); authentication goes down a staircase on the left (ProviderManager
 * → DaoAuthenticationProvider → UserDetailsService and PasswordEncoder); the SecurityContextHolder sits
 * on the right, between the chain and the controller. The hand-rolled controller shares the
 * controller's spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-26, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-16, 0], [20, 0], [-22, 24], [2, 30], [18, 14]]), tone: 'neutral' },
  { id: 'proxy', kind: 'block', label: 'DelegatingFilterProxy', ...cell(-16, 0), tone: 'neutral', icon: 'plug' },
  { id: 'fcp', kind: 'block', label: 'FilterChainProxy', ...cell(-4, 0), tone: 'accent', icon: 'shield' },
  { id: 'chain', kind: 'block', label: 'SecurityFilterChain', ...cell(8, 0), tone: 'accent', icon: 'shield' },
  { id: 'controller', kind: 'block', label: 'BoxController', ...cell(20, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'manual', kind: 'block', label: 'ManualAuthController', ...cell(20, 0), tone: 'danger', icon: 'warning' },
  { id: 'manager', kind: 'block', label: 'ProviderManager', ...cell(2, 12), tone: 'warn', icon: 'gear' },
  { id: 'provider', kind: 'block', label: 'DaoAuthenticationProvider', ...cell(-10, 22), tone: 'warn', icon: 'key' },
  { id: 'uds', kind: 'block', label: 'UserDetailsService', ...cell(-22, 24), tone: 'neutral', icon: 'cap' },
  { id: 'encoder', kind: 'block', label: 'PasswordEncoder', ...cell(2, 30), tone: 'neutral', icon: 'key' },
  { id: 'holder', kind: 'block', label: 'SecurityContextHolder', ...cell(18, 14), tone: 'neutral', icon: 'board' },
];

const SEC = ['athlete', 'context', 'proxy', 'fcp', 'chain', 'controller', 'manager', 'provider', 'uds', 'encoder', 'holder'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-proxy', from: 'athlete', to: 'proxy', style: 'call' },
    { id: 'l-athlete-manual', from: 'athlete', to: 'manual', style: 'call' },
    { id: 'l-proxy-fcp', from: 'proxy', to: 'fcp', style: 'call' },
    { id: 'l-fcp-chain', from: 'fcp', to: 'chain', style: 'call' },
    { id: 'l-chain-controller', from: 'chain', to: 'controller', style: 'call' },
    { id: 'l-chain-manager', from: 'chain', to: 'manager', style: 'call' },
    { id: 'l-manager-provider', from: 'manager', to: 'provider', style: 'call' },
    { id: 'l-provider-uds', from: 'provider', to: 'uds', style: 'call' },
    { id: 'l-provider-encoder', from: 'provider', to: 'encoder', style: 'call' },
    { id: 'l-chain-holder', from: 'chain', to: 'holder', style: 'call' },
    { id: 'l-controller-holder', from: 'controller', to: 'holder', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'manual'],
      highlight: ['manual'],
      packets: [{ link: 'l-athlete-manual', label: 'Authorization: Basic …' }],
      code: { file: `${MAIN}/before/ManualAuthController.java`, region: 'manual', highlight: [4, 7, 9] },
    },
    {
      id: 'filters',
      visible: ['athlete', 'context', 'proxy', 'fcp', 'chain', 'controller'],
      highlight: ['proxy', 'fcp', 'chain'],
      packets: [
        { link: 'l-athlete-proxy', label: 'GET /api/me' },
        { link: 'l-proxy-fcp', label: 'springSecurityFilterChain' },
      ],
      code: { file: `${TEST}/ArchitectureTest.java`, region: 'filters', highlight: [3, 5, 6] },
    },
    {
      id: 'filter-chain',
      visible: ['athlete', 'context', 'proxy', 'fcp', 'chain', 'controller'],
      highlight: ['chain'],
      packets: [{ link: 'l-fcp-chain', label: 'matches /**' }],
      code: { file: `${MAIN}/SecurityConfig.java`, region: 'filter-chain', highlight: [2, 5, 6, 7, 9] },
    },
    {
      id: 'manager',
      visible: SEC,
      highlight: ['manager', 'provider'],
      packets: [
        { link: 'l-chain-manager', label: 'authenticate(token)' },
        { link: 'l-manager-provider', label: 'supports? authenticate' },
      ],
      code: { file: `${TEST}/ArchitectureTest.java`, region: 'manager', highlight: [3, 4, 5, 7, 9] },
    },
    {
      id: 'user-details',
      visible: SEC,
      highlight: ['uds'],
      packets: [{ link: 'l-provider-uds', label: 'loadUserByUsername("marta")' }],
      code: { file: `${MAIN}/MemberUserDetailsService.java`, region: 'user-details', highlight: [2, 7, 12, 15] },
    },
    {
      id: 'encoder',
      visible: SEC,
      highlight: ['encoder'],
      packets: [{ link: 'l-provider-encoder', label: 'matches(raw, hash)' }],
      code: { file: `${TEST}/ArchitectureTest.java`, region: 'encoder-test', highlight: [3, 5, 6, 7] },
    },
    {
      id: 'security-context',
      visible: SEC,
      highlight: ['holder'],
      packets: [
        { link: 'l-chain-holder', label: 'setAuthentication()' },
        { link: 'l-controller-holder', label: 'getAuthentication()' },
      ],
      code: { file: `${MAIN}/web/BoxController.java`, region: 'context', highlight: [2, 3, 4] },
    },
    {
      id: 'request',
      visible: SEC,
      highlight: ['chain', 'controller'],
      packets: [
        { link: 'l-athlete-proxy', label: 'GET /api/me' },
        { link: 'l-fcp-chain', label: 'Basic marta:…' },
        { link: 'l-chain-controller', label: '200 · or 401' },
      ],
      code: { file: `${TEST}/AuthenticationTest.java`, region: 'request', highlight: [6, 9, 10, 12] },
    },
    {
      id: 'recap',
      visible: SEC,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/SecurityConfig.java`, region: 'filter-chain', highlight: [2, 7] },
    },
  ],
};

export default scene;
