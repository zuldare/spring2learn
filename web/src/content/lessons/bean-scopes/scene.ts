import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/bean-scopes/src/main/java/com/spring2learn/box/scopes';
const TEST = 'core/bean-scopes/src/test/java/com/spring2learn/box/scopes';

/*
 * Layout (screen grid): three singletons along the top row (CoachBoard, the leaderboard/heat
 * service spot, TraceController); the prototypes they get in the row below; the request-scoped
 * proxy and its per-request targets on the right. LazyReport borrows CoachBoard's spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Athlete', ...actorAt(-22, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-17, 10], [23, 20], [-12, 0], [12, 0]]), tone: 'neutral' },
  { id: 'coach', kind: 'block', label: 'CoachBoard', ...cell(-12, 0), tone: 'neutral', icon: 'board' },
  { id: 'lazy', kind: 'block', label: 'LazyReport', ...cell(-12, 0), tone: 'warn', icon: 'file' },
  { id: 'leaderboard', kind: 'block', label: 'Leaderboard', ...cell(0, 0), tone: 'accent', icon: 'medal' },
  { id: 'heat', kind: 'block', label: 'HeatService', ...cell(0, 0), tone: 'accent', icon: 'timer' },
  { id: 'lookup', kind: 'block', label: 'LookupHeatService', ...cell(0, 0), tone: 'accent', icon: 'timer' },
  { id: 'traceCtl', kind: 'block', label: 'TraceController', ...cell(12, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'timer1', kind: 'block', label: 'WodTimer #1', ...cell(-17, 10), tone: 'warn', icon: 'timer' },
  { id: 'timer2', kind: 'block', label: 'WodTimer #2', ...cell(-5, 10), tone: 'warn', icon: 'timer' },
  { id: 'timer3', kind: 'block', label: 'WodTimer #3', ...cell(5, 10), tone: 'warn', icon: 'timer' },
  { id: 'proxy', kind: 'block', label: 'RequestTrace (proxy)', ...cell(17, 10), tone: 'accent', icon: 'shield' },
  { id: 'req1', kind: 'block', label: 'trace of request 1', ...cell(10, 20), tone: 'neutral', icon: 'tag' },
  { id: 'req2', kind: 'block', label: 'trace of request 2', ...cell(24, 20), tone: 'neutral', icon: 'tag' },
];

const RECAP = ['context', 'coach', 'heat', 'traceCtl', 'timer1', 'timer2', 'timer3', 'proxy'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-leaderboard', from: 'athlete', to: 'leaderboard', style: 'call' },
    { id: 'l-athlete-trace', from: 'athlete', to: 'traceCtl', style: 'call' },
    { id: 'l-timer1-coach', from: 'timer1', to: 'coach', style: 'injects' },
    { id: 'l-heat-timer2', from: 'heat', to: 'timer2', style: 'call' },
    { id: 'l-heat-timer3', from: 'heat', to: 'timer3', style: 'call' },
    { id: 'l-lookup-timer2', from: 'lookup', to: 'timer2', style: 'call' },
    { id: 'l-lookup-timer3', from: 'lookup', to: 'timer3', style: 'call' },
    { id: 'l-proxy-trace', from: 'proxy', to: 'traceCtl', style: 'injects' },
    { id: 'l-proxy-req1', from: 'proxy', to: 'req1', style: 'call' },
    { id: 'l-proxy-req2', from: 'proxy', to: 'req2', style: 'call' },
  ],
  steps: [
    {
      id: 'singleton',
      visible: ['athlete', 'context', 'leaderboard'],
      highlight: ['leaderboard'],
      packets: [{ link: 'l-athlete-leaderboard', label: 'record()' }],
      code: { file: `${MAIN}/Leaderboard.java`, region: 'singleton', highlight: [1, 3] },
    },
    {
      id: 'prototype',
      visible: ['context', 'timer1', 'timer2', 'timer3'],
      highlight: ['timer1', 'timer2', 'timer3'],
      packets: [],
      code: { file: `${MAIN}/WodTimer.java`, region: 'prototype', highlight: [2, 8] },
    },
    {
      id: 'no-destroy',
      visible: ['context', 'timer1', 'timer2', 'timer3'],
      highlight: [],
      packets: [],
      code: { file: `${TEST}/ScopesTest.java`, region: 'prototype-test', highlight: [5, 6, 7, 8, 9] },
    },
    {
      id: 'trap',
      visible: ['context', 'coach', 'timer1'],
      highlight: ['coach', 'timer1'],
      packets: [{ link: 'l-timer1-coach', label: 'only once' }],
      code: { file: `${MAIN}/CoachBoard.java`, region: 'prototype-in-singleton', highlight: [3, 5, 10] },
    },
    {
      id: 'provider',
      visible: ['context', 'coach', 'timer1', 'heat', 'timer2', 'timer3'],
      highlight: ['heat', 'timer2', 'timer3'],
      packets: [
        { link: 'l-heat-timer2', label: 'getObject()' },
        { link: 'l-heat-timer3', label: 'getObject()' },
      ],
      code: { file: `${MAIN}/HeatService.java`, region: 'provider', highlight: [3, 10] },
    },
    {
      id: 'lookup',
      visible: ['context', 'lookup', 'timer2', 'timer3'],
      highlight: ['lookup'],
      packets: [
        { link: 'l-lookup-timer2', label: 'newTimer()' },
        { link: 'l-lookup-timer3', label: 'newTimer()' },
      ],
      code: { file: `${MAIN}/LookupHeatService.java`, region: 'lookup', highlight: [2, 4, 5] },
    },
    {
      id: 'request-scope',
      visible: ['athlete', 'context', 'traceCtl', 'proxy', 'req1', 'req2'],
      highlight: ['proxy'],
      packets: [
        { link: 'l-athlete-trace', label: 'GET /api/trace' },
        { link: 'l-proxy-req1', label: 'id()' },
      ],
      code: { file: `${MAIN}/web/RequestTrace.java`, region: 'request-scope', highlight: [2, 4] },
    },
    {
      id: 'lazy',
      visible: ['context', 'lazy', 'heat', 'traceCtl'],
      highlight: ['lazy'],
      packets: [],
      code: { file: `${TEST}/LazyTest.java`, region: 'lazy-test', highlight: [5, 6, 7] },
    },
    {
      id: 'recap',
      visible: RECAP,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/HeatService.java`, region: 'provider', highlight: [3, 10] },
    },
  ],
};

export default scene;
