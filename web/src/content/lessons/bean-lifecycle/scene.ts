import type { Category, Entity, Scene } from '../../../engine/types';
import { cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/bean-lifecycle/src/main/java/com/spring2learn/box/lifecycle';
const TEST = 'core/bean-lifecycle/src/test/java/com/spring2learn/box/lifecycle';

/*
 * Layout (screen grid): a staircase that follows the lifecycle. The configuration (the recipes) at
 * the top left, the BeanFactoryPostProcessor that edits them, the DoorController being built in the
 * middle with the Clock it needs on the right, and the BeanPostProcessor below. EagerDoor shares the
 * door's spot; AuditingPostProcessor shares the BPP's spot and hands out the CheckInDesk proxy.
 */
const entities: Entity[] = [
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-16, -8], [20, -4], [-4, 12], [8, 20]]), tone: 'neutral' },
  { id: 'config', kind: 'block', label: 'LifecycleConfig', ...cell(-16, -8), tone: 'neutral', icon: 'file' },
  { id: 'bfpp', kind: 'block', label: 'CapacityPostProcessor', ...cell(-4, -4), tone: 'warn', icon: 'gear' },
  { id: 'door', kind: 'block', label: 'DoorController', ...cell(8, 4), tone: 'accent', icon: 'key' },
  { id: 'eager', kind: 'block', label: 'EagerDoor', ...cell(8, 4), tone: 'danger', icon: 'warning' },
  { id: 'clock', kind: 'block', label: 'Clock', ...cell(20, -4), tone: 'neutral', icon: 'timer' },
  { id: 'bpp', kind: 'block', label: 'LoggingBeanPostProcessor', ...cell(-4, 12), tone: 'warn', icon: 'gear' },
  { id: 'auditor', kind: 'block', label: 'AuditingPostProcessor', ...cell(-4, 12), tone: 'warn', icon: 'shield' },
  { id: 'desk', kind: 'block', label: 'CheckInDesk (proxy)', ...cell(8, 20), tone: 'accent', icon: 'shield' },
];

const MAINLINE = ['context', 'config', 'bfpp', 'door', 'clock', 'bpp'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-config-bfpp', from: 'config', to: 'bfpp', style: 'call' },
    { id: 'l-bfpp-door', from: 'bfpp', to: 'door', style: 'call' },
    { id: 'l-clock-door', from: 'clock', to: 'door', style: 'injects' },
    { id: 'l-clock-eager', from: 'clock', to: 'eager', style: 'injects' },
    { id: 'l-bpp-door', from: 'bpp', to: 'door', style: 'call' },
    { id: 'l-auditor-desk', from: 'auditor', to: 'desk', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['context', 'eager', 'clock'],
      highlight: ['eager'],
      packets: [{ link: 'l-clock-eager', label: 'too late' }],
      code: { file: `${MAIN}/before/EagerDoor.java`, region: 'eager', highlight: [7, 10, 11] },
    },
    {
      id: 'definitions',
      visible: ['context', 'config', 'bfpp', 'door'],
      highlight: ['config', 'bfpp'],
      packets: [{ link: 'l-config-bfpp', label: 'BeanDefinition' }],
      code: { file: `${MAIN}/CapacityPostProcessor.java`, region: 'bfpp', highlight: [2, 5, 6] },
    },
    {
      id: 'build',
      visible: MAINLINE,
      highlight: ['door', 'clock'],
      packets: [
        { link: 'l-bfpp-door', label: 'capacity=20' },
        { link: 'l-clock-door', label: 'setClock()' },
      ],
      code: { file: `${MAIN}/DoorController.java`, region: 'build', highlight: [1, 5, 6, 11, 17] },
    },
    {
      id: 'bpp',
      visible: MAINLINE,
      highlight: ['bpp'],
      packets: [{ link: 'l-bpp-door', label: 'before / after' }],
      code: { file: `${MAIN}/LoggingBeanPostProcessor.java`, region: 'bpp', highlight: [2, 4, 10, 12] },
    },
    {
      id: 'init',
      visible: MAINLINE,
      highlight: ['door'],
      packets: [],
      code: { file: `${MAIN}/DoorController.java`, region: 'init', highlight: [1, 3, 8, 12] },
    },
    {
      id: 'proxy',
      visible: ['context', 'auditor', 'desk', 'door'],
      highlight: ['auditor', 'desk'],
      packets: [{ link: 'l-auditor-desk', label: 'getProxy()' }],
      code: { file: `${MAIN}/AuditingPostProcessor.java`, region: 'proxy', highlight: [6, 10, 16] },
    },
    {
      id: 'order',
      visible: MAINLINE,
      highlight: ['bfpp', 'door', 'bpp'],
      packets: [],
      code: { file: `${TEST}/LifecycleOrderTest.java`, region: 'order', highlight: [10, 11, 12, 13, 14, 15, 16] },
    },
    {
      id: 'destroy',
      visible: ['context', 'door', 'clock'],
      highlight: ['door'],
      packets: [],
      code: { file: `${MAIN}/DoorController.java`, region: 'destroy', highlight: [1, 7, 11] },
    },
    {
      id: 'recap',
      visible: MAINLINE,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/LifecycleConfig.java`, region: 'config', highlight: [4, 5, 24] },
    },
  ],
};

export default scene;
