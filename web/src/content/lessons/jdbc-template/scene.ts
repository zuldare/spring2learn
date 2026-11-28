import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'data';

const MAIN = 'data/jdbc-template/src/main/java/com/spring2learn/box/jdbc';
const TEST = 'data/jdbc-template/src/test/java/com/spring2learn/box/jdbc';

/*
 * Layout (screen grid): the request row on top (athlete → controller → repository → JdbcTemplate →
 * DataSource) with the database off the platform on the right; the callbacks JdbcTemplate calls back
 * hang below it, mapper/extractor on the left and callback handler/translator on the right.
 * RawJdbcAthleteDao shares the repository's spot and NamedParameterJdbcTemplate the template's.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-24, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-14, 0], [22, 0], [0, 12], [20, 12]]), tone: 'neutral' },
  { id: 'controller', kind: 'block', label: 'AthleteController', ...cell(-14, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'repo', kind: 'block', label: 'AthleteRepository', ...cell(-2, 0), tone: 'neutral', icon: 'cap' },
  { id: 'raw', kind: 'block', label: 'RawJdbcAthleteDao', ...cell(-2, 0), tone: 'danger', icon: 'warning' },
  { id: 'template', kind: 'block', label: 'JdbcTemplate', ...cell(10, 0), tone: 'accent', icon: 'gear' },
  { id: 'named', kind: 'block', label: 'NamedParameterJdbcTemplate', ...cell(10, 0), tone: 'accent', icon: 'gear' },
  { id: 'ds', kind: 'block', label: 'DataSource', ...cell(22, 0), tone: 'neutral', icon: 'plug' },
  { id: 'db', kind: 'block', label: 'H2', ...cell(33, 10, undefined, 0), tone: 'neutral', icon: 'db' },
  { id: 'mapper', kind: 'block', label: 'RowMapper', ...cell(0, 12), tone: 'warn', icon: 'tag' },
  { id: 'extractor', kind: 'block', label: 'ResultSetExtractor', ...cell(0, 12), tone: 'warn', icon: 'board' },
  { id: 'callback', kind: 'block', label: 'RowCallbackHandler', ...cell(20, 12), tone: 'warn', icon: 'file' },
  { id: 'translator', kind: 'block', label: 'SQLExceptionTranslator', ...cell(20, 12), tone: 'danger', icon: 'warning' },
];

const CORE = ['athlete', 'context', 'controller', 'repo', 'template', 'ds', 'db'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-controller', from: 'athlete', to: 'controller', style: 'call' },
    { id: 'l-controller-repo', from: 'controller', to: 'repo', style: 'call' },
    { id: 'l-controller-raw', from: 'controller', to: 'raw', style: 'call' },
    { id: 'l-raw-ds', from: 'raw', to: 'ds', style: 'call' },
    { id: 'l-repo-template', from: 'repo', to: 'template', style: 'call' },
    { id: 'l-repo-named', from: 'repo', to: 'named', style: 'call' },
    { id: 'l-template-ds', from: 'template', to: 'ds', style: 'call' },
    { id: 'l-named-ds', from: 'named', to: 'ds', style: 'call' },
    { id: 'l-ds-db', from: 'ds', to: 'db', style: 'call' },
    { id: 'l-template-mapper', from: 'template', to: 'mapper', style: 'call' },
    { id: 'l-template-extractor', from: 'template', to: 'extractor', style: 'call' },
    { id: 'l-template-callback', from: 'template', to: 'callback', style: 'call' },
    { id: 'l-template-translator', from: 'template', to: 'translator', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'controller', 'raw', 'ds', 'db'],
      highlight: ['raw'],
      packets: [
        { link: 'l-controller-raw', label: 'findName()' },
        { link: 'l-raw-ds', label: 'getConnection()' },
      ],
      code: { file: `${MAIN}/before/RawJdbcAthleteDao.java`, region: 'raw', highlight: [10, 12, 13, 14, 16, 17] },
    },
    {
      id: 'template',
      visible: CORE,
      highlight: ['template'],
      packets: [
        { link: 'l-repo-template', label: 'queryForObject()' },
        { link: 'l-template-ds', label: 'connection' },
      ],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'template', highlight: [1, 7, 12, 13, 14] },
    },
    {
      id: 'row-mapper',
      visible: [...CORE, 'mapper'],
      highlight: ['mapper'],
      packets: [{ link: 'l-template-mapper', label: 'mapRow(rs, n)' }],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'row-mapper', highlight: [1, 2, 5, 13] },
    },
    {
      id: 'single-row',
      visible: CORE,
      highlight: ['template'],
      packets: [{ link: 'l-repo-template', label: '0 rows? 2 rows?' }],
      code: { file: `${TEST}/JdbcTrapsTest.java`, region: 'single-row', highlight: [3, 5, 6, 8] },
    },
    {
      id: 'update',
      visible: CORE,
      highlight: ['repo', 'db'],
      packets: [
        { link: 'l-athlete-controller', label: 'POST athlete' },
        { link: 'l-repo-template', label: 'update()' },
        { link: 'l-ds-db', label: 'INSERT' },
      ],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'update', highlight: [2, 3, 10, 14] },
    },
    {
      id: 'callbacks',
      visible: [...CORE, 'extractor', 'callback'],
      highlight: ['extractor', 'callback'],
      packets: [
        { link: 'l-template-extractor', label: 'extractData(rs)' },
        { link: 'l-template-callback', label: 'processRow(rs)' },
      ],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'callbacks', highlight: [2, 4, 15, 17] },
    },
    {
      id: 'exceptions',
      visible: [...CORE, 'translator'],
      highlight: ['translator'],
      packets: [{ link: 'l-template-translator', label: 'SQLException' }],
      code: { file: `${TEST}/JdbcTrapsTest.java`, region: 'translation', highlight: [3, 4, 5, 7] },
    },
    {
      id: 'named',
      visible: ['athlete', 'context', 'controller', 'repo', 'named', 'ds', 'db'],
      highlight: ['named'],
      packets: [{ link: 'l-repo-named', label: ':names' }],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'named', highlight: [2, 3] },
    },
    {
      id: 'recap',
      visible: [...CORE, 'mapper', 'callback'],
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'row-mapper', highlight: [1, 2, 5] },
    },
  ],
};

export default scene;
