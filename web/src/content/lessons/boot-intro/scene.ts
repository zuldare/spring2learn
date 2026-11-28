import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'boot';

const MAIN = 'boot/boot-intro/src/main/java/com/spring2learn/box/bootintro';
const TEST = 'boot/boot-intro/src/test/java/com/spring2learn/box/bootintro';

/*
 * Layout (screen grid): the startup row on top (java -jar → SpringApplication → BoxApplication →
 * auto-configuration → embedded Tomcat); the starters (build time) stand off the platform above the
 * auto-configuration; the runners and the ready listener in the row below. The hand-written
 * bootstrap shares SpringApplication's spot.
 */
const entities: Entity[] = [
  { id: 'dev', kind: 'actor', label: 'java -jar box.jar', ...actorAt(-27, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-14, 0], [22, 0], [-8, 12], [10, 12]]), tone: 'neutral' },
  { id: 'manual', kind: 'block', label: 'ManualBootstrap', ...cell(-14, 0), tone: 'danger', icon: 'warning' },
  { id: 'spring', kind: 'block', label: 'SpringApplication', ...cell(-14, 0), tone: 'accent', icon: 'leaf' },
  { id: 'app', kind: 'block', label: '@SpringBootApplication', ...cell(-2, 0), tone: 'neutral', icon: 'file' },
  { id: 'auto', kind: 'block', label: 'auto-configuration', ...cell(10, 0), tone: 'warn', icon: 'gear' },
  { id: 'tomcat', kind: 'block', label: 'embedded Tomcat', ...cell(22, 0), tone: 'neutral', icon: 'plug' },
  { id: 'starters', kind: 'block', label: 'starters (pom.xml)', ...cell(2, -14, undefined, 0), tone: 'neutral', icon: 'plus' },
  { id: 'runners', kind: 'block', label: 'CommandLine/ApplicationRunner', ...cell(-8, 12), tone: 'neutral', icon: 'timer' },
  { id: 'ready', kind: 'block', label: 'ApplicationReadyEvent', ...cell(10, 12), tone: 'neutral', icon: 'bell' },
];

const BOOT = ['dev', 'context', 'spring', 'app', 'auto', 'tomcat', 'runners', 'ready'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-dev-manual', from: 'dev', to: 'manual', style: 'call' },
    { id: 'l-dev-spring', from: 'dev', to: 'spring', style: 'call' },
    { id: 'l-spring-app', from: 'spring', to: 'app', style: 'call' },
    { id: 'l-app-auto', from: 'app', to: 'auto', style: 'call' },
    { id: 'l-auto-tomcat', from: 'auto', to: 'tomcat', style: 'call' },
    { id: 'l-starters-auto', from: 'starters', to: 'auto', style: 'call' },
    { id: 'l-spring-runners', from: 'spring', to: 'runners', style: 'call' },
    { id: 'l-spring-ready', from: 'spring', to: 'ready', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['dev', 'manual'],
      highlight: ['manual'],
      packets: [{ link: 'l-dev-manual', label: 'new Tomcat() …' }],
      code: { file: `${MAIN}/before/ManualBootstrap.java`, region: 'manual', highlight: [4, 9, 12, 16] },
    },
    {
      id: 'annotation',
      visible: ['dev', 'context', 'spring', 'app', 'auto'],
      highlight: ['app'],
      packets: [{ link: 'l-spring-app', label: 'primary source' }],
      code: { file: `${TEST}/SpringBootApplicationTest.java`, region: 'meta', highlight: [3, 4, 5, 6] },
    },
    {
      id: 'run',
      visible: BOOT,
      highlight: ['spring', 'tomcat'],
      packets: [
        { link: 'l-dev-spring', label: 'run(args)' },
        { link: 'l-app-auto', label: '@EnableAutoConfiguration' },
        { link: 'l-auto-tomcat', label: 'start on :8080' },
      ],
      code: { file: `${TEST}/SpringApplicationTest.java`, region: 'run', highlight: [3, 5, 6, 7] },
    },
    {
      id: 'starters',
      visible: [...BOOT, 'starters'],
      highlight: ['starters'],
      packets: [{ link: 'l-starters-auto', label: 'jars on the classpath' }],
    },
    {
      id: 'runners',
      visible: BOOT,
      highlight: ['runners'],
      packets: [{ link: 'l-spring-runners', label: 'run(args)' }],
      code: { file: `${MAIN}/StartupHooks.java`, region: 'runners', highlight: [2, 3, 8, 9, 10] },
    },
    {
      id: 'events',
      visible: BOOT,
      highlight: ['ready'],
      packets: [{ link: 'l-spring-ready', label: 'ApplicationReadyEvent' }],
      code: { file: `${MAIN}/StartupHooks.java`, region: 'events', highlight: [1] },
    },
    {
      id: 'customize',
      visible: ['dev', 'context', 'spring', 'app', 'auto', 'runners', 'ready'],
      highlight: ['spring'],
      packets: [{ link: 'l-dev-spring', label: 'web(NONE)' }],
      code: { file: `${TEST}/SpringApplicationTest.java`, region: 'customize', highlight: [3, 4, 5, 7] },
    },
    {
      id: 'jar',
      visible: [...BOOT, 'starters'],
      highlight: ['dev'],
      packets: [{ link: 'l-dev-spring', label: 'JarLauncher → main()' }],
    },
    {
      id: 'recap',
      visible: [...BOOT, 'starters'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/BoxApplication.java`, region: 'main', highlight: [1, 5] },
    },
  ],
};

export default scene;
