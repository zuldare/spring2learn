import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, IFACE, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/aop-concepts/src/main/java/com/spring2learn/box/aop';
const TEST = 'core/aop-concepts/src/test/java/com/spring2learn/box/aop';

/*
 * Layout (screen grid): the request row on top (athlete → controller → proxy → target); the aspect
 * below the proxy with its named pointcuts on the left and the audit log further down. The tangled
 * "before" service and the JDK proxy share the proxy's spot; MembershipService shares the target's.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-21, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-10, 0], [15, 0], [-19, 12], [6, 22], [15, 12]]), tone: 'neutral' },
  { id: 'controller', kind: 'block', label: 'BookingController', ...cell(-10, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'tangled', kind: 'block', label: 'LoggingBookingService', ...cell(2, 0), tone: 'danger', icon: 'warning' },
  { id: 'proxy', kind: 'block', label: 'BookingService (proxy)', ...cell(2, 0), tone: 'accent', icon: 'shield' },
  { id: 'jdk', kind: 'block', label: 'JDK proxy', ...cell(2, 0), tone: 'accent', icon: 'shield' },
  { id: 'target', kind: 'block', label: 'BookingService', ...cell(15, 0), tone: 'neutral', icon: 'calendar' },
  { id: 'membership', kind: 'block', label: 'MembershipService', ...cell(15, 0), tone: 'neutral', icon: 'ticket' },
  { id: 'renewals', kind: 'interface', label: 'Renewals', ...cell(15, 12, IFACE), tone: 'neutral' },
  { id: 'aspect', kind: 'block', label: 'AuditAspect', ...cell(-6, 12), tone: 'warn', icon: 'gear' },
  { id: 'pointcuts', kind: 'block', label: 'BoxPointcuts', ...cell(-19, 12), tone: 'neutral', icon: 'file' },
  { id: 'log', kind: 'block', label: 'AuditLog', ...cell(6, 22), tone: 'neutral', icon: 'db' },
];

const AOP = ['athlete', 'context', 'controller', 'proxy', 'target', 'aspect', 'pointcuts', 'log'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-controller', from: 'athlete', to: 'controller', style: 'call' },
    { id: 'l-controller-tangled', from: 'controller', to: 'tangled', style: 'call' },
    { id: 'l-controller-proxy', from: 'controller', to: 'proxy', style: 'call' },
    { id: 'l-proxy-target', from: 'proxy', to: 'target', style: 'call' },
    { id: 'l-proxy-aspect', from: 'proxy', to: 'aspect', style: 'call' },
    { id: 'l-pointcuts-aspect', from: 'pointcuts', to: 'aspect', style: 'call' },
    { id: 'l-aspect-log', from: 'aspect', to: 'log', style: 'call' },
    { id: 'l-controller-jdk', from: 'controller', to: 'jdk', style: 'call' },
    { id: 'l-jdk-membership', from: 'jdk', to: 'membership', style: 'call' },
    { id: 'l-jdk-renewals', from: 'jdk', to: 'renewals', style: 'implements' },
    { id: 'l-membership-renewals', from: 'membership', to: 'renewals', style: 'implements' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'controller', 'tangled'],
      highlight: ['tangled'],
      packets: [
        { link: 'l-athlete-controller', label: 'POST booking' },
        { link: 'l-controller-tangled', label: 'book()' },
      ],
      code: { file: `${MAIN}/before/LoggingBookingService.java`, region: 'tangled', highlight: [6, 11, 14] },
    },
    {
      id: 'vocabulary',
      visible: ['context', 'controller', 'proxy', 'target', 'aspect'],
      highlight: ['proxy', 'aspect'],
      packets: [],
      code: { file: `${MAIN}/service/BookingService.java`, region: 'target', highlight: [2, 4] },
    },
    {
      id: 'aspect',
      visible: AOP,
      highlight: ['aspect'],
      packets: [{ link: 'l-aspect-log', label: 'add()' }],
      code: { file: `${MAIN}/aspect/AuditAspect.java`, region: 'aspect', highlight: [1, 2, 10, 11] },
    },
    {
      id: 'pointcuts',
      visible: AOP,
      highlight: ['pointcuts'],
      packets: [{ link: 'l-pointcuts-aspect', label: 'serviceLayer()' }],
      code: { file: `${MAIN}/aspect/BoxPointcuts.java`, region: 'pointcuts', highlight: [4, 5, 7, 10] },
    },
    {
      id: 'expressions',
      visible: AOP,
      highlight: ['pointcuts'],
      packets: [],
      code: { file: `${TEST}/PointcutExpressionTest.java`, region: 'expressions', highlight: [3, 4, 5, 6, 7, 8] },
    },
    {
      id: 'request',
      visible: AOP,
      highlight: ['proxy'],
      packets: [
        { link: 'l-athlete-controller', label: 'POST booking' },
        { link: 'l-controller-proxy', label: 'book()' },
        { link: 'l-proxy-aspect', label: '@Before' },
        { link: 'l-proxy-target', label: 'book()' },
      ],
      code: { file: `${TEST}/AspectTest.java`, region: 'request', highlight: [7, 8, 9] },
    },
    {
      id: 'self-invocation',
      visible: AOP,
      highlight: ['target'],
      packets: [{ link: 'l-proxy-target', label: 'bookBoth()' }],
      code: { file: `${TEST}/AspectTest.java`, region: 'self-invocation', highlight: [4, 7] },
    },
    {
      id: 'jdk-cglib',
      visible: ['context', 'controller', 'jdk', 'membership', 'renewals'],
      highlight: ['jdk', 'renewals'],
      packets: [{ link: 'l-controller-jdk', label: 'renew()' }],
      code: { file: `${TEST}/AspectTest.java`, region: 'jdk-proxy', highlight: [6, 7, 8] },
    },
    {
      id: 'recap',
      visible: AOP,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/AopConfig.java`, region: 'enable', highlight: [2] },
    },
  ],
};

export default scene;
