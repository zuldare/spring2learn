import type { Category, Entity, Scene } from '../../../engine/types';
import { cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/properties-profiles/src/main/java/com/spring2learn/box/props';
const TEST = 'core/properties-profiles/src/test/java/com/spring2learn/box/props';

/*
 * Layout (screen grid): the property sources stand off the platform on the left (the file and the
 * JVM system properties); inside, the Environment feeds BoxSettings and WelcomeService; the two
 * mailers (one per profile) sit in the bottom row under WelcomeService. HardcodedSettings shares
 * BoxSettings' spot.
 */
const entities: Entity[] = [
  { id: 'file', kind: 'block', label: 'box.properties', ...cell(-21, -7, undefined, 0), tone: 'neutral', icon: 'file' },
  { id: 'sys', kind: 'block', label: '-Dbox.name=…', ...cell(-21, 7, undefined, 0), tone: 'warn', icon: 'key' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-9, 0], [16, -8], [0, 22], [14, 22]]), tone: 'neutral' },
  { id: 'env', kind: 'block', label: 'Environment', ...cell(-9, 0), tone: 'accent', icon: 'gear' },
  { id: 'settings', kind: 'block', label: 'BoxSettings', ...cell(5, 0), tone: 'neutral', icon: 'board' },
  { id: 'hardcoded', kind: 'block', label: 'HardcodedSettings', ...cell(5, 0), tone: 'danger', icon: 'warning' },
  { id: 'roster', kind: 'block', label: 'coachRoster', ...cell(16, -8), tone: 'neutral', icon: 'cap' },
  { id: 'pspc', kind: 'block', label: 'PlaceholderConfigurer', ...cell(-9, 11), tone: 'warn', icon: 'gear' },
  { id: 'welcome', kind: 'block', label: 'WelcomeService', ...cell(7, 11), tone: 'neutral', icon: 'bell' },
  { id: 'console', kind: 'block', label: 'ConsoleMailer (dev, default)', ...cell(0, 22), tone: 'neutral', icon: 'bell' },
  { id: 'smtp', kind: 'block', label: 'SmtpMailer (prod)', ...cell(14, 22), tone: 'neutral', icon: 'bell' },
];

const CORE = ['file', 'context', 'env', 'settings'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-file-env', from: 'file', to: 'env', style: 'call' },
    { id: 'l-sys-env', from: 'sys', to: 'env', style: 'call' },
    { id: 'l-env-settings', from: 'env', to: 'settings', style: 'injects' },
    { id: 'l-roster-settings', from: 'roster', to: 'settings', style: 'injects' },
    { id: 'l-pspc-settings', from: 'pspc', to: 'settings', style: 'call' },
    { id: 'l-env-welcome', from: 'env', to: 'welcome', style: 'injects' },
    { id: 'l-console-welcome', from: 'console', to: 'welcome', style: 'injects' },
    { id: 'l-smtp-welcome', from: 'smtp', to: 'welcome', style: 'injects' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['context', 'hardcoded'],
      highlight: ['hardcoded'],
      packets: [],
      code: { file: `${MAIN}/before/HardcodedSettings.java`, region: 'hardcoded', highlight: [4, 8] },
    },
    {
      id: 'property-source',
      visible: CORE,
      highlight: ['file', 'env'],
      packets: [{ link: 'l-file-env', label: '@PropertySource' }],
      code: { file: `${MAIN}/PropsConfig.java`, region: 'property-source', highlight: [4] },
    },
    {
      id: 'value',
      visible: CORE,
      highlight: ['settings'],
      packets: [{ link: 'l-env-settings', label: '${box.name}' }],
      code: { file: `${MAIN}/BoxSettings.java`, region: 'value', highlight: [1, 2] },
    },
    {
      id: 'spel',
      visible: [...CORE, 'roster'],
      highlight: ['settings', 'roster'],
      packets: [{ link: 'l-roster-settings', label: '#{coachRoster.size()}' }],
      code: { file: `${MAIN}/BoxSettings.java`, region: 'value', highlight: [3, 4, 5, 6] },
    },
    {
      id: 'precedence',
      visible: [...CORE, 'sys'],
      highlight: ['sys', 'env'],
      packets: [{ link: 'l-sys-env', label: 'CrossFit Sur' }],
      code: { file: `${TEST}/EnvironmentTest.java`, region: 'precedence', highlight: [3, 7, 9, 10] },
    },
    {
      id: 'placeholder-trap',
      visible: [...CORE, 'pspc'],
      highlight: ['pspc'],
      packets: [{ link: 'l-pspc-settings', label: 'resolve ${…}' }],
      code: { file: `${TEST}/PlaceholderTest.java`, region: 'placeholder-trap', highlight: [4, 11, 13] },
    },
    {
      id: 'profiles',
      visible: [...CORE, 'welcome', 'console', 'smtp'],
      highlight: ['console', 'smtp'],
      packets: [{ link: 'l-console-welcome', label: 'default' }],
      code: { file: `${MAIN}/mail/ConsoleMailer.java`, region: 'profiles', highlight: [2] },
    },
    {
      id: 'activate',
      visible: [...CORE, 'welcome', 'smtp'],
      highlight: ['smtp', 'welcome'],
      packets: [{ link: 'l-smtp-welcome', label: 'prod' }],
      code: { file: `${TEST}/ProfileTest.java`, region: 'activate', highlight: [4, 5, 6, 8] },
    },
    {
      id: 'recap',
      visible: [...CORE, 'sys', 'roster', 'welcome', 'console', 'smtp'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/BoxSettings.java`, region: 'value', highlight: [1, 2, 3, 4, 5, 6] },
    },
  ],
};

export default scene;
