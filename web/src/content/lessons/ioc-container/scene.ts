import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, IFACE, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/ioc-container/src/main/java/com/spring2learn/box/ioc';
const TEST = 'core/ioc-container/src/test/java/com/spring2learn/box/ioc';

/*
 * Layout (screen grid, see scene-kit): controller → service → BoxConfig along the top row,
 * the two contracts in the middle row and their implementations in the bottom row.
 * NewingBookingService shares the service spot; the fakes share the implementations' spots;
 * Coach and Schedule (the cycle) share the contracts' spots. Never visible together.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-12, -5), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-6, 0], [6, 0], [-4, 12], [10, 12]]), tone: 'neutral' },
  { id: 'controller', kind: 'block', label: 'BookingController', ...cell(-6, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'newing', kind: 'block', label: 'NewingBookingService', ...cell(0, 0), tone: 'danger', icon: 'warning' },
  { id: 'service', kind: 'block', label: 'BookingService', ...cell(0, 0), tone: 'accent', icon: 'calendar' },
  { id: 'config', kind: 'block', label: 'BoxConfig', ...cell(7, 0), tone: 'accent', icon: 'file' },
  { id: 'spots', kind: 'interface', label: 'SpotRepository', ...cell(-4, 6, IFACE), tone: 'neutral' },
  { id: 'notifier', kind: 'interface', label: 'Notifier', ...cell(4, 6, IFACE), tone: 'neutral' },
  { id: 'memRepo', kind: 'block', label: 'InMemorySpotRepository', ...cell(-4, 12), tone: 'neutral', icon: 'db' },
  { id: 'email', kind: 'block', label: 'EmailNotifier', ...cell(4, 12), tone: 'neutral', icon: 'bell' },
  { id: 'sms', kind: 'block', label: 'smsNotifier', ...cell(10, 12), tone: 'warn', icon: 'bell' },
  { id: 'fakeRepo', kind: 'block', label: 'wod -> 0', ...cell(-4, 12), tone: 'warn', icon: 'tag' },
  { id: 'fakeNotifier', kind: 'block', label: 'recorder', ...cell(4, 12), tone: 'warn', icon: 'tag' },
  { id: 'coach', kind: 'block', label: 'Coach', ...cell(-4, 6), tone: 'danger', icon: 'cap' },
  { id: 'schedule', kind: 'block', label: 'Schedule', ...cell(4, 6), tone: 'danger', icon: 'calendar' },
];

const DI = ['athlete', 'controller', 'service', 'spots', 'notifier', 'memRepo', 'email'];
const SPRING = ['context', 'config', ...DI];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-controller', from: 'athlete', to: 'controller', style: 'call' },
    { id: 'l-controller-newing', from: 'controller', to: 'newing', style: 'call' },
    { id: 'l-newing-memrepo', from: 'newing', to: 'memRepo', style: 'call' },
    { id: 'l-newing-email', from: 'newing', to: 'email', style: 'call' },
    { id: 'l-controller-service', from: 'controller', to: 'service', style: 'call' },
    { id: 'l-spots-service', from: 'spots', to: 'service', style: 'injects' },
    { id: 'l-notifier-service', from: 'notifier', to: 'service', style: 'injects' },
    { id: 'l-memrepo-spots', from: 'memRepo', to: 'spots', style: 'implements' },
    { id: 'l-email-notifier', from: 'email', to: 'notifier', style: 'implements' },
    { id: 'l-sms-notifier', from: 'sms', to: 'notifier', style: 'implements' },
    { id: 'l-fakerepo-spots', from: 'fakeRepo', to: 'spots', style: 'implements' },
    { id: 'l-fakenotifier-notifier', from: 'fakeNotifier', to: 'notifier', style: 'implements' },
    { id: 'l-config-service', from: 'config', to: 'service', style: 'call' },
    { id: 'l-coach-schedule', from: 'coach', to: 'schedule', style: 'call' },
    { id: 'l-schedule-coach', from: 'schedule', to: 'coach', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'controller', 'newing', 'memRepo', 'email'],
      highlight: ['newing'],
      packets: [
        { link: 'l-athlete-controller', label: 'POST booking' },
        { link: 'l-controller-newing', label: 'book()' },
      ],
      code: { file: `${MAIN}/before/NewingBookingService.java`, region: 'newing', highlight: [3, 4] },
    },
    {
      id: 'smell',
      visible: ['athlete', 'controller', 'newing', 'memRepo', 'email'],
      highlight: ['memRepo', 'email'],
      packets: [
        { link: 'l-newing-memrepo', label: 'new' },
        { link: 'l-newing-email', label: 'new' },
      ],
      code: { file: `${MAIN}/before/NewingBookingService.java`, region: 'newing', highlight: [3, 4] },
    },
    {
      id: 'injection',
      visible: DI,
      highlight: ['service', 'spots', 'notifier'],
      packets: [],
      code: { file: `${MAIN}/BookingService.java`, region: 'constructor-injection', highlight: [2, 3, 6, 7, 8, 9] },
    },
    {
      id: 'container',
      visible: SPRING,
      highlight: ['context', 'config'],
      packets: [{ link: 'l-config-service', label: '@Bean' }],
      code: { file: `${MAIN}/BoxConfig.java`, region: 'config', highlight: [1, 4, 9, 14, 15] },
    },
    {
      id: 'request',
      visible: SPRING,
      highlight: ['service'],
      packets: [
        { link: 'l-athlete-controller', label: 'POST booking' },
        { link: 'l-controller-service', label: 'book()' },
        { link: 'l-spots-service', label: 'takeSpot()', reverse: true },
        { link: 'l-notifier-service', label: 'send()', reverse: true },
      ],
      code: { file: `${TEST}/ContainerTest.java`, region: 'container', highlight: [3, 4, 5, 10] },
    },
    {
      id: 'plain-test',
      visible: ['service', 'spots', 'notifier', 'fakeRepo', 'fakeNotifier'],
      highlight: ['fakeRepo', 'fakeNotifier'],
      packets: [],
      code: { file: `${TEST}/BookingServiceTest.java`, region: 'plain-test', highlight: [4, 5, 7] },
    },
    {
      id: 'lookup',
      visible: [...SPRING, 'sms'],
      highlight: ['notifier', 'email', 'sms'],
      packets: [],
      code: { file: `${TEST}/ContainerTest.java`, region: 'lookup-errors', highlight: [4, 5, 6, 7] },
    },
    {
      id: 'cycle',
      visible: ['context', 'coach', 'schedule'],
      highlight: ['coach', 'schedule'],
      packets: [
        { link: 'l-coach-schedule', label: 'needs' },
      ],
      code: { file: `${TEST}/CircularDependencyTest.java`, region: 'cycle', highlight: [3, 8, 13, 14] },
    },
    {
      id: 'recap',
      visible: SPRING,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/BoxConfig.java`, region: 'config', highlight: [14, 15] },
    },
  ],
};

export default scene;
