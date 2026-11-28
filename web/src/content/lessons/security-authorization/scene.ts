import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'security';

const MAIN = 'security/security-authorization/src/main/java/com/spring2learn/box/authz';
const TEST = 'security/security-authorization/src/test/java/com/spring2learn/box/authz';

/*
 * Layout (screen grid): the request row on top (athlete → SecurityFilterChain → AuthorizationFilter →
 * controller → ResultService proxy); the helpers in the row below: the CSRF filter on the left, the
 * ExceptionTranslationFilter that turns denials into 401/403, the SecurityContext with the
 * authorities, and the real ResultService behind its method-security proxy. The if-based controller
 * shares the controller's spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-27, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-16, 0], [20, 0], [-24, 12], [26, 12]]), tone: 'neutral' },
  { id: 'chain', kind: 'block', label: 'SecurityFilterChain', ...cell(-16, 0), tone: 'neutral', icon: 'shield' },
  { id: 'authz', kind: 'block', label: 'AuthorizationFilter', ...cell(-4, 0), tone: 'accent', icon: 'key' },
  { id: 'controller', kind: 'block', label: 'WodController', ...cell(8, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'ifBased', kind: 'block', label: 'IfBasedWodController', ...cell(8, 0), tone: 'danger', icon: 'warning' },
  { id: 'proxy', kind: 'block', label: 'ResultService (proxy)', ...cell(20, 0), tone: 'accent', icon: 'shield' },
  { id: 'csrf', kind: 'block', label: 'CsrfFilter', ...cell(-24, 12), tone: 'warn', icon: 'ticket' },
  { id: 'translation', kind: 'block', label: 'ExceptionTranslationFilter', ...cell(-10, 12), tone: 'warn', icon: 'warning' },
  { id: 'holder', kind: 'block', label: 'SecurityContext', ...cell(6, 12), tone: 'neutral', icon: 'board' },
  { id: 'service', kind: 'block', label: 'ResultService', ...cell(26, 12), tone: 'neutral', icon: 'medal' },
];

const AUTHZ = ['athlete', 'context', 'chain', 'authz', 'controller', 'proxy', 'translation', 'holder', 'service'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-chain', from: 'athlete', to: 'chain', style: 'call' },
    { id: 'l-athlete-ifbased', from: 'athlete', to: 'ifBased', style: 'call' },
    { id: 'l-chain-authz', from: 'chain', to: 'authz', style: 'call' },
    { id: 'l-authz-controller', from: 'authz', to: 'controller', style: 'call' },
    { id: 'l-controller-proxy', from: 'controller', to: 'proxy', style: 'call' },
    { id: 'l-proxy-service', from: 'proxy', to: 'service', style: 'call' },
    { id: 'l-chain-csrf', from: 'chain', to: 'csrf', style: 'call' },
    { id: 'l-authz-translation', from: 'authz', to: 'translation', style: 'call' },
    { id: 'l-authz-holder', from: 'authz', to: 'holder', style: 'call' },
    { id: 'l-proxy-holder', from: 'proxy', to: 'holder', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'ifBased'],
      highlight: ['ifBased'],
      packets: [{ link: 'l-athlete-ifbased', label: 'DELETE wod (as COACH)' }],
      code: { file: `${MAIN}/before/IfBasedWodController.java`, region: 'if-based', highlight: [4, 11] },
    },
    {
      id: 'url-rules',
      visible: AUTHZ,
      highlight: ['authz'],
      packets: [
        { link: 'l-chain-authz', label: 'POST /api/wods' },
        { link: 'l-authz-holder', label: 'ROLE_COACH?' },
      ],
      code: { file: `${MAIN}/SecurityConfig.java`, region: 'url-rules', highlight: [4, 5, 6, 7, 9] },
    },
    {
      id: 'roles',
      visible: AUTHZ,
      highlight: ['holder'],
      packets: [{ link: 'l-authz-holder', label: 'hasRole("ADMIN") = ROLE_ADMIN' }],
      code: { file: `${MAIN}/SecurityConfig.java`, region: 'url-rules', highlight: [6, 8] },
    },
    {
      id: 'denied',
      visible: AUTHZ,
      highlight: ['translation'],
      packets: [{ link: 'l-authz-translation', label: 'AccessDenied → 403' }],
      code: { file: `${TEST}/UrlAuthorizationTest.java`, region: 'url-test', highlight: [4, 6, 7, 10, 11] },
    },
    {
      id: 'pre-authorize',
      visible: AUTHZ,
      highlight: ['proxy'],
      packets: [
        { link: 'l-controller-proxy', label: 'history("leo")' },
        { link: 'l-proxy-holder', label: '#athlete == name?' },
      ],
      code: { file: `${MAIN}/ResultService.java`, region: 'pre-authorize', highlight: [1] },
    },
    {
      id: 'post-authorize',
      visible: AUTHZ,
      highlight: ['proxy', 'service'],
      packets: [{ link: 'l-proxy-service', label: 'result(2) → check returnObject' }],
      code: { file: `${MAIN}/ResultService.java`, region: 'post-authorize', highlight: [1, 6, 11] },
    },
    {
      id: 'own-data',
      visible: AUTHZ,
      highlight: ['proxy'],
      packets: [{ link: 'l-controller-proxy', label: 'as ana' }],
      code: { file: `${TEST}/MethodSecurityTest.java`, region: 'method-test', highlight: [4, 5, 6, 7, 8] },
    },
    {
      id: 'csrf',
      visible: [...AUTHZ, 'csrf'],
      highlight: ['csrf'],
      packets: [{ link: 'l-chain-csrf', label: 'POST without token' }],
      code: { file: `${TEST}/UrlAuthorizationTest.java`, region: 'csrf-test', highlight: [4, 5, 6, 7, 8] },
    },
    {
      id: 'recap',
      visible: [...AUTHZ, 'csrf'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/SecurityConfig.java`, region: 'url-rules', highlight: [5, 6, 7, 9] },
    },
  ],
};

export default scene;
