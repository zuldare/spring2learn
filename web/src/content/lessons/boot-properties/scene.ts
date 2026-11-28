import type { Category, Entity, Scene } from '../../../engine/types';
import { cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'boot';

const MAIN = 'boot/boot-properties/src/main/java/com/spring2learn/box/bootprops';
const TEST = 'boot/boot-properties/src/test/java/com/spring2learn/box/bootprops';

/*
 * Layout (screen grid): the property sources stand off the platform on the left (application.yml,
 * application-prod.yml, command line and system properties); inside, the Environment hands them to
 * the Binder, which fills BoxProperties (validated by Bean Validation, below) and BoxProperties is
 * injected into BoxInfoService on the right. The @Value-based settings share BoxProperties' spot.
 */
const entities: Entity[] = [
  { id: 'yml', kind: 'block', label: 'application.yml', ...cell(-24, -6, undefined, 0), tone: 'neutral', icon: 'file' },
  { id: 'prod', kind: 'block', label: 'application-prod.yml', ...cell(-24, 6, undefined, 0), tone: 'neutral', icon: 'file' },
  { id: 'args', kind: 'block', label: '--args · -D', ...cell(-24, 18, undefined, 0), tone: 'warn', icon: 'key' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-10, 6], [26, 6], [2, 0], [8, 16]]), tone: 'neutral' },
  { id: 'env', kind: 'block', label: 'Environment', ...cell(-10, 6), tone: 'neutral', icon: 'gear' },
  { id: 'binder', kind: 'block', label: 'Binder', ...cell(2, 0), tone: 'accent', icon: 'plug' },
  { id: 'props', kind: 'block', label: 'BoxProperties', ...cell(14, 6), tone: 'accent', icon: 'board' },
  { id: 'value', kind: 'block', label: 'ValueBasedSettings', ...cell(14, 6), tone: 'danger', icon: 'warning' },
  { id: 'validator', kind: 'block', label: 'Bean Validation', ...cell(8, 16), tone: 'warn', icon: 'shield' },
  { id: 'service', kind: 'block', label: 'BoxInfoService', ...cell(26, 6), tone: 'neutral', icon: 'calendar' },
];

const BIND = ['yml', 'context', 'env', 'binder', 'props', 'service'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-yml-env', from: 'yml', to: 'env', style: 'call' },
    { id: 'l-prod-env', from: 'prod', to: 'env', style: 'call' },
    { id: 'l-args-env', from: 'args', to: 'env', style: 'call' },
    { id: 'l-env-binder', from: 'env', to: 'binder', style: 'call' },
    { id: 'l-env-value', from: 'env', to: 'value', style: 'call' },
    { id: 'l-binder-props', from: 'binder', to: 'props', style: 'call' },
    { id: 'l-binder-validator', from: 'binder', to: 'validator', style: 'call' },
    { id: 'l-props-service', from: 'props', to: 'service', style: 'injects' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['yml', 'context', 'env', 'value'],
      highlight: ['value'],
      packets: [{ link: 'l-env-value', label: '@Value × N' }],
      code: { file: `${MAIN}/before/ValueBasedSettings.java`, region: 'value', highlight: [3, 4, 5, 6] },
    },
    {
      id: 'files',
      visible: BIND,
      highlight: ['yml', 'env'],
      packets: [{ link: 'l-yml-env', label: 'loaded at startup' }],
      code: { file: `${TEST}/BindingTest.java`, region: 'binding', highlight: [4, 5, 6, 7] },
    },
    {
      id: 'configuration-properties',
      visible: BIND,
      highlight: ['binder', 'props'],
      packets: [
        { link: 'l-env-binder', label: 'box.*' },
        { link: 'l-binder-props', label: 'new BoxProperties(…)' },
      ],
      code: { file: `${MAIN}/BoxProperties.java`, region: 'properties', highlight: [1, 3, 4, 5] },
    },
    {
      id: 'types',
      visible: BIND,
      highlight: ['props'],
      packets: [{ link: 'l-binder-props', label: '"60m" → Duration' }],
      code: { file: `${MAIN}/BoxProperties.java`, region: 'properties', highlight: [6, 7, 8, 10] },
    },
    {
      id: 'relaxed',
      visible: BIND,
      highlight: ['binder'],
      packets: [{ link: 'l-env-binder', label: 'maxAthletes = max-athletes' }],
      code: { file: `${TEST}/RelaxedBindingTest.java`, region: 'relaxed', highlight: [2, 3] },
    },
    {
      id: 'profiles',
      visible: [...BIND, 'prod'],
      highlight: ['prod'],
      packets: [{ link: 'l-prod-env', label: 'max-athletes: 20' }],
      code: { file: `${TEST}/ProfileFileTest.java`, region: 'profile-file', highlight: [2, 9, 10] },
    },
    {
      id: 'precedence',
      visible: [...BIND, 'prod', 'args'],
      highlight: ['args', 'env'],
      packets: [{ link: 'l-args-env', label: '--box.max-athletes=40' }],
      code: { file: `${TEST}/PrecedenceAndValidationTest.java`, region: 'precedence', highlight: [3, 5, 7, 8] },
    },
    {
      id: 'validation',
      visible: [...BIND, 'validator'],
      highlight: ['validator'],
      packets: [{ link: 'l-binder-validator', label: '@Min(1) ✗' }],
      code: { file: `${TEST}/PrecedenceAndValidationTest.java`, region: 'validation', highlight: [3, 4, 5] },
    },
    {
      id: 'recap',
      visible: [...BIND, 'prod', 'args', 'validator'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/BoxProperties.java`, region: 'properties', highlight: [1, 2] },
    },
  ],
};

export default scene;
