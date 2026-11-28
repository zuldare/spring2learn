import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'data';

const MAIN = 'data/transactions/src/main/java/com/spring2learn/box/tx';
const TEST = 'data/transactions/src/test/java/com/spring2learn/box/tx';

/*
 * Layout (screen grid): the request row on top (athlete → controller → proxy → RenewalService); the
 * transaction manager below the proxy on the left; the two repositories below the service; the
 * database off the platform at the bottom. ManualTxRenewalService and TransactionTemplate share the
 * proxy's spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-24, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-14, 0], [10, 0], [-12, 12], [2, 14], [20, 12]]), tone: 'neutral' },
  { id: 'controller', kind: 'block', label: 'RenewalController', ...cell(-14, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'manual', kind: 'block', label: 'ManualTxRenewalService', ...cell(-2, 0), tone: 'danger', icon: 'warning' },
  { id: 'proxy', kind: 'block', label: 'RenewalService (proxy)', ...cell(-2, 0), tone: 'accent', icon: 'shield' },
  { id: 'template', kind: 'block', label: 'TransactionTemplate', ...cell(-2, 0), tone: 'accent', icon: 'gear' },
  { id: 'service', kind: 'block', label: 'RenewalService', ...cell(10, 0), tone: 'neutral', icon: 'ticket' },
  { id: 'txm', kind: 'block', label: 'PlatformTransactionManager', ...cell(-12, 12), tone: 'warn', icon: 'gear' },
  { id: 'members', kind: 'block', label: 'MembershipRepository', ...cell(2, 14), tone: 'neutral', icon: 'calendar' },
  { id: 'wallet', kind: 'block', label: 'WalletRepository', ...cell(20, 12), tone: 'neutral', icon: 'tag' },
  { id: 'db', kind: 'block', label: 'H2', ...cell(12, 26, undefined, 0), tone: 'neutral', icon: 'db' },
];

const TX = ['athlete', 'context', 'controller', 'proxy', 'service', 'txm', 'members', 'wallet', 'db'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-controller', from: 'athlete', to: 'controller', style: 'call' },
    { id: 'l-controller-manual', from: 'controller', to: 'manual', style: 'call' },
    { id: 'l-controller-proxy', from: 'controller', to: 'proxy', style: 'call' },
    { id: 'l-manual-txm', from: 'manual', to: 'txm', style: 'call' },
    { id: 'l-proxy-txm', from: 'proxy', to: 'txm', style: 'call' },
    { id: 'l-template-txm', from: 'template', to: 'txm', style: 'call' },
    { id: 'l-proxy-service', from: 'proxy', to: 'service', style: 'call' },
    { id: 'l-template-service', from: 'template', to: 'service', style: 'call' },
    { id: 'l-service-members', from: 'service', to: 'members', style: 'call' },
    { id: 'l-service-wallet', from: 'service', to: 'wallet', style: 'call' },
    { id: 'l-members-db', from: 'members', to: 'db', style: 'call' },
    { id: 'l-wallet-db', from: 'wallet', to: 'db', style: 'call' },
    { id: 'l-txm-db', from: 'txm', to: 'db', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'controller', 'manual', 'txm', 'db'],
      highlight: ['manual'],
      packets: [
        { link: 'l-controller-manual', label: 'renew()' },
        { link: 'l-manual-txm', label: 'getTransaction()' },
      ],
      code: { file: `${MAIN}/before/ManualTxRenewalService.java`, region: 'manual', highlight: [14, 18, 20] },
    },
    {
      id: 'tx-manager',
      visible: TX,
      highlight: ['txm'],
      packets: [{ link: 'l-txm-db', label: 'setAutoCommit(false)' }],
      code: { file: `${TEST}/RenewalServiceTest.java`, region: 'infrastructure', highlight: [3, 4] },
    },
    {
      id: 'transactional',
      visible: TX,
      highlight: ['proxy', 'service'],
      packets: [],
      code: { file: `${MAIN}/RenewalService.java`, region: 'transactional', highlight: [1, 3, 4] },
    },
    {
      id: 'request',
      visible: TX,
      highlight: ['proxy', 'wallet'],
      packets: [
        { link: 'l-controller-proxy', label: 'renew(Leo)' },
        { link: 'l-proxy-txm', label: 'BEGIN' },
        { link: 'l-service-members', label: 'extend()' },
        { link: 'l-service-wallet', label: 'debit() ✗' },
        { link: 'l-proxy-txm', label: 'ROLLBACK', reverse: true },
      ],
      code: { file: `${TEST}/RenewalServiceTest.java`, region: 'rollback', highlight: [3, 4, 6, 7] },
    },
    {
      id: 'checked',
      visible: TX,
      highlight: ['service'],
      packets: [{ link: 'l-proxy-txm', label: 'COMMIT ?!' }],
      code: { file: `${MAIN}/RenewalService.java`, region: 'checked', highlight: [2, 5] },
    },
    {
      id: 'attributes',
      visible: TX,
      highlight: ['proxy', 'txm'],
      packets: [{ link: 'l-proxy-txm', label: 'readOnly · isolation' }],
      code: { file: `${MAIN}/RenewalService.java`, region: 'attributes', highlight: [1, 2, 3] },
    },
    {
      id: 'programmatic',
      visible: ['context', 'template', 'service', 'txm', 'members', 'wallet', 'db'],
      highlight: ['template'],
      packets: [
        { link: 'l-template-txm', label: 'execute()' },
        { link: 'l-template-service', label: 'setRollbackOnly()' },
      ],
      code: { file: `${MAIN}/ProgrammaticRenewalService.java`, region: 'programmatic', highlight: [3, 14, 17] },
    },
    {
      id: 'testing',
      visible: ['context', 'txm', 'members', 'wallet', 'db'],
      highlight: ['txm'],
      packets: [{ link: 'l-txm-db', label: 'ROLLBACK after test' }],
      code: { file: `${TEST}/TransactionalTestTest.java`, region: 'test-rollback', highlight: [2, 10, 11] },
    },
    {
      id: 'recap',
      visible: TX,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/RenewalService.java`, region: 'transactional', highlight: [1] },
    },
  ],
};

export default scene;
