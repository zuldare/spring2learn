import type { Category, Entity, Scene } from '../../../engine/types';
import { cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'boot';

const MAIN = 'boot/auto-configuration/src/main/java/com/spring2learn/box/autoconfig';
const TEST = 'boot/auto-configuration/src/test/java/com/spring2learn/box/autoconfig';

/*
 * Layout (screen grid): the discovery row on top (@EnableAutoConfiguration → imports file →
 * ScoreboardAutoConfiguration → condition report); the conditions in the middle, fed by the classpath
 * on the left and the app's own beans on the right; the beans the auto-configuration may contribute
 * in the bottom row. The copy-pasted configuration shares the auto-configuration's spot.
 */
const entities: Entity[] = [
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-16, 0], [20, 0], [-12, 12], [20, 22], [-4, 22]]), tone: 'neutral' },
  { id: 'app', kind: 'block', label: '@EnableAutoConfiguration', ...cell(-16, 0), tone: 'neutral', icon: 'leaf' },
  { id: 'imports', kind: 'block', label: 'AutoConfiguration.imports', ...cell(-4, 0), tone: 'neutral', icon: 'file' },
  { id: 'auto', kind: 'block', label: 'ScoreboardAutoConfiguration', ...cell(8, 0), tone: 'accent', icon: 'gear' },
  { id: 'copy', kind: 'block', label: 'CopyPastedScoreboardConfig', ...cell(8, 0), tone: 'danger', icon: 'warning' },
  { id: 'report', kind: 'block', label: 'condition report', ...cell(20, 0), tone: 'neutral', icon: 'board' },
  { id: 'classpath', kind: 'block', label: 'classpath', ...cell(-12, 12), tone: 'neutral', icon: 'plug' },
  { id: 'conditions', kind: 'block', label: '@ConditionalOn…', ...cell(2, 12), tone: 'warn', icon: 'shield' },
  { id: 'userBean', kind: 'block', label: 'your own Scoreboard', ...cell(16, 12), tone: 'neutral', icon: 'medal' },
  { id: 'console', kind: 'block', label: 'ConsoleScoreboard', ...cell(-4, 22), tone: 'accent', icon: 'medal' },
  { id: 'web', kind: 'block', label: 'ScoreboardController', ...cell(8, 24), tone: 'accent', icon: 'arrow-in' },
  { id: 'jdbc', kind: 'block', label: 'JdbcScoreboard (skipped)', ...cell(20, 22), tone: 'danger', icon: 'db' },
];

const CORE = ['context', 'app', 'imports', 'auto', 'conditions', 'console'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-app-imports', from: 'app', to: 'imports', style: 'call' },
    { id: 'l-imports-auto', from: 'imports', to: 'auto', style: 'call' },
    { id: 'l-auto-report', from: 'auto', to: 'report', style: 'call' },
    { id: 'l-auto-conditions', from: 'auto', to: 'conditions', style: 'call' },
    { id: 'l-classpath-conditions', from: 'classpath', to: 'conditions', style: 'call' },
    { id: 'l-userbean-conditions', from: 'userBean', to: 'conditions', style: 'call' },
    { id: 'l-conditions-console', from: 'conditions', to: 'console', style: 'call' },
    { id: 'l-conditions-web', from: 'conditions', to: 'web', style: 'call' },
    { id: 'l-conditions-jdbc', from: 'conditions', to: 'jdbc', style: 'call' },
    { id: 'l-copy-console', from: 'copy', to: 'console', style: 'call' },
    { id: 'l-copy-web', from: 'copy', to: 'web', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['context', 'copy', 'console', 'web'],
      highlight: ['copy'],
      packets: [
        { link: 'l-copy-console', label: 'always' },
        { link: 'l-copy-web', label: 'always' },
      ],
      code: { file: `${MAIN}/before/CopyPastedScoreboardConfig.java`, region: 'copy-paste', highlight: [5, 10] },
    },
    {
      id: 'imports',
      visible: ['context', 'app', 'imports', 'auto'],
      highlight: ['imports', 'auto'],
      packets: [
        { link: 'l-app-imports', label: 'load candidates' },
        { link: 'l-imports-auto', label: 'one line per class' },
      ],
      code: { file: `${MAIN}/scoreboard/ScoreboardAutoConfiguration.java`, region: 'auto', highlight: [1, 2, 3] },
    },
    {
      id: 'conditions',
      visible: CORE,
      highlight: ['conditions'],
      packets: [
        { link: 'l-auto-conditions', label: 'evaluate' },
        { link: 'l-conditions-console', label: 'match → @Bean' },
      ],
      code: { file: `${MAIN}/scoreboard/ScoreboardAutoConfiguration.java`, region: 'auto', highlight: [2, 3, 6, 7] },
    },
    {
      id: 'back-off',
      visible: [...CORE, 'userBean'],
      highlight: ['userBean'],
      packets: [{ link: 'l-userbean-conditions', label: 'already a Scoreboard' }],
      code: { file: `${TEST}/ScoreboardAutoConfigurationTest.java`, region: 'back-off', highlight: [4, 15, 17, 18] },
    },
    {
      id: 'classpath',
      visible: [...CORE, 'classpath', 'web', 'jdbc'],
      highlight: ['classpath', 'web', 'jdbc'],
      packets: [
        { link: 'l-classpath-conditions', label: 'DispatcherServlet ✓ JdbcTemplate ✗' },
        { link: 'l-conditions-web', label: 'web app' },
      ],
      code: { file: `${MAIN}/scoreboard/ScoreboardAutoConfiguration.java`, region: 'web', highlight: [2, 3, 12] },
    },
    {
      id: 'runner',
      visible: [...CORE, 'classpath', 'userBean'],
      highlight: ['auto', 'conditions'],
      packets: [{ link: 'l-auto-conditions', label: 'one tiny context per case' }],
      code: { file: `${TEST}/ScoreboardAutoConfigurationTest.java`, region: 'runner', highlight: [1, 2, 6, 8] },
    },
    {
      id: 'report',
      visible: [...CORE, 'report', 'classpath', 'web', 'jdbc'],
      highlight: ['report'],
      packets: [{ link: 'l-auto-report', label: 'positive · negative matches' }],
      code: { file: `${TEST}/app/BootIntegrationTest.java`, region: 'report', highlight: [3, 5, 7, 8] },
    },
    {
      id: 'exclude',
      visible: ['context', 'app', 'imports', 'auto'],
      highlight: ['auto'],
      packets: [{ link: 'l-imports-auto', label: 'spring.autoconfigure.exclude' }],
      code: { file: `${TEST}/app/BootIntegrationTest.java`, region: 'exclude', highlight: [5, 7] },
    },
    {
      id: 'recap',
      visible: [...CORE, 'report', 'classpath', 'userBean', 'web', 'jdbc'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/scoreboard/ScoreboardAutoConfiguration.java`, region: 'auto', highlight: [1, 7] },
    },
  ],
};

export default scene;
