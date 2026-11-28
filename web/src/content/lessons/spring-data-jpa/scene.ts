import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'data';

const MAIN = 'data/spring-data-jpa/src/main/java/com/spring2learn/box/jpa';
const TEST = 'data/spring-data-jpa/src/test/java/com/spring2learn/box/jpa';

/*
 * Layout (screen grid): the request row on top (athlete → controller → service → repository proxy);
 * SimpleJpaRepository, the code behind the proxy, below it with the mapped entity on its left;
 * the EntityManager lower down and the database off the platform. The hand-written DAO shares the
 * repository's spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-26, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-16, 0], [8, 0], [-12, 12], [10, 22]]), tone: 'neutral' },
  { id: 'controller', kind: 'block', label: 'AthleteController', ...cell(-16, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'service', kind: 'block', label: 'AthleteService', ...cell(-4, 0), tone: 'neutral', icon: 'cap' },
  { id: 'repo', kind: 'block', label: 'AthleteRepository (proxy)', ...cell(8, 0), tone: 'accent', icon: 'shield' },
  { id: 'dao', kind: 'block', label: 'JpaAthleteDao', ...cell(8, 0), tone: 'danger', icon: 'warning' },
  { id: 'simple', kind: 'block', label: 'SimpleJpaRepository', ...cell(2, 12), tone: 'neutral', icon: 'gear' },
  { id: 'entity', kind: 'block', label: '@Entity Athlete', ...cell(-12, 12), tone: 'warn', icon: 'tag' },
  { id: 'em', kind: 'block', label: 'EntityManager', ...cell(10, 22), tone: 'neutral', icon: 'board' },
  { id: 'db', kind: 'block', label: 'H2', ...cell(22, 30, undefined, 0), tone: 'neutral', icon: 'db' },
];

const JPA = ['athlete', 'context', 'controller', 'service', 'repo', 'simple', 'entity', 'em', 'db'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-controller', from: 'athlete', to: 'controller', style: 'call' },
    { id: 'l-controller-service', from: 'controller', to: 'service', style: 'call' },
    { id: 'l-service-repo', from: 'service', to: 'repo', style: 'call' },
    { id: 'l-service-dao', from: 'service', to: 'dao', style: 'call' },
    { id: 'l-dao-em', from: 'dao', to: 'em', style: 'call' },
    { id: 'l-repo-simple', from: 'repo', to: 'simple', style: 'call' },
    { id: 'l-simple-em', from: 'simple', to: 'em', style: 'call' },
    { id: 'l-em-entity', from: 'em', to: 'entity', style: 'call' },
    { id: 'l-em-db', from: 'em', to: 'db', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'controller', 'service', 'dao', 'em', 'db'],
      highlight: ['dao'],
      packets: [
        { link: 'l-service-dao', label: 'findByDivision()' },
        { link: 'l-dao-em', label: 'createQuery()' },
      ],
      code: { file: `${MAIN}/before/JpaAthleteDao.java`, region: 'dao', highlight: [10, 14, 20, 23] },
    },
    {
      id: 'entity',
      visible: ['context', 'entity', 'em', 'db'],
      highlight: ['entity'],
      packets: [{ link: 'l-em-db', label: 'table athlete' }],
      code: { file: `${MAIN}/Athlete.java`, region: 'entity', highlight: [1, 3, 4, 7, 13, 16] },
    },
    {
      id: 'repository',
      visible: JPA,
      highlight: ['repo', 'simple'],
      packets: [{ link: 'l-repo-simple', label: 'save() · count()' }],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'repository', highlight: [1, 2] },
    },
    {
      id: 'derived',
      visible: JPA,
      highlight: ['repo'],
      packets: [
        { link: 'l-service-repo', label: 'findByName("Ana")' },
        { link: 'l-simple-em', label: 'JPQL' },
      ],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'derived', highlight: [1, 3, 5, 7, 9] },
    },
    {
      id: 'query',
      visible: JPA,
      highlight: ['repo', 'em'],
      packets: [{ link: 'l-simple-em', label: '@Query' }],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'query', highlight: [1, 4, 7, 8] },
    },
    {
      id: 'paging',
      visible: JPA,
      highlight: ['repo'],
      packets: [{ link: 'l-service-repo', label: 'PageRequest.of(0, 1)' }],
      code: { file: `${TEST}/AthleteRepositoryTest.java`, region: 'paging', highlight: [3, 4, 7, 8, 9] },
    },
    {
      id: 'dirty-checking',
      visible: JPA,
      highlight: ['service', 'em', 'entity'],
      packets: [
        { link: 'l-em-entity', label: 'setName()' },
        { link: 'l-em-db', label: 'UPDATE at commit' },
      ],
      code: { file: `${MAIN}/AthleteService.java`, region: 'dirty-checking', highlight: [1, 3, 4] },
    },
    {
      id: 'boot',
      visible: JPA,
      highlight: ['context', 'repo', 'em'],
      packets: [],
      code: { file: `${TEST}/AthleteRepositoryTest.java`, region: 'proxy', highlight: [3, 4, 5, 6] },
    },
    {
      id: 'recap',
      visible: JPA,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/AthleteRepository.java`, region: 'derived', highlight: [1, 3] },
    },
  ],
};

export default scene;
