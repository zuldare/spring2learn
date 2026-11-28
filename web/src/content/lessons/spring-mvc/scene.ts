import type { Category, Entity, Scene } from '../../../engine/types';
import { actorAt, cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'web';

const MAIN = 'web/spring-mvc/src/main/java/com/spring2learn/box/mvc';
const TEST = 'web/spring-mvc/src/test/java/com/spring2learn/box/mvc';

/*
 * Layout (screen grid): the request row on top (athlete → embedded Tomcat → DispatcherServlet →
 * controller → service); the DispatcherServlet's helpers below it: HandlerMapping on the left,
 * ViewResolver (or the HttpMessageConverter, same spot) in the middle and the rendered template on
 * the right. The hand-written servlet shares the DispatcherServlet's spot.
 */
const entities: Entity[] = [
  { id: 'athlete', kind: 'actor', label: 'Browser', ...actorAt(-26, -9), tone: 'neutral' },
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-16, 0], [22, 0], [-12, 12], [14, 14]]), tone: 'neutral' },
  { id: 'tomcat', kind: 'block', label: 'Embedded Tomcat', ...cell(-16, 0), tone: 'neutral', icon: 'plug' },
  { id: 'servlet', kind: 'block', label: 'ClassesServlet', ...cell(-4, 0), tone: 'danger', icon: 'warning' },
  { id: 'dispatcher', kind: 'block', label: 'DispatcherServlet', ...cell(-4, 0), tone: 'accent', icon: 'gear' },
  { id: 'controller', kind: 'block', label: 'ScheduleController', ...cell(10, 0), tone: 'neutral', icon: 'arrow-in' },
  { id: 'service', kind: 'block', label: 'ScheduleService', ...cell(22, 0), tone: 'neutral', icon: 'calendar' },
  { id: 'mapping', kind: 'block', label: 'HandlerMapping', ...cell(-12, 12), tone: 'warn', icon: 'board' },
  { id: 'resolver', kind: 'block', label: 'ViewResolver', ...cell(2, 12), tone: 'warn', icon: 'file' },
  { id: 'converter', kind: 'block', label: 'HttpMessageConverter', ...cell(2, 12), tone: 'warn', icon: 'tag' },
  { id: 'view', kind: 'block', label: 'schedule.html', ...cell(14, 14), tone: 'neutral', icon: 'file' },
];

const MVC = ['athlete', 'context', 'tomcat', 'dispatcher', 'controller', 'service', 'mapping', 'resolver', 'view'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-athlete-tomcat', from: 'athlete', to: 'tomcat', style: 'call' },
    { id: 'l-tomcat-servlet', from: 'tomcat', to: 'servlet', style: 'call' },
    { id: 'l-tomcat-dispatcher', from: 'tomcat', to: 'dispatcher', style: 'call' },
    { id: 'l-dispatcher-mapping', from: 'dispatcher', to: 'mapping', style: 'call' },
    { id: 'l-dispatcher-controller', from: 'dispatcher', to: 'controller', style: 'call' },
    { id: 'l-controller-service', from: 'controller', to: 'service', style: 'call' },
    { id: 'l-dispatcher-resolver', from: 'dispatcher', to: 'resolver', style: 'call' },
    { id: 'l-dispatcher-converter', from: 'dispatcher', to: 'converter', style: 'call' },
    { id: 'l-resolver-view', from: 'resolver', to: 'view', style: 'call' },
  ],
  steps: [
    {
      id: 'problem',
      visible: ['athlete', 'tomcat', 'servlet'],
      highlight: ['servlet'],
      packets: [
        { link: 'l-athlete-tomcat', label: 'GET /classes/2' },
        { link: 'l-tomcat-servlet', label: 'doGet()' },
      ],
      code: { file: `${MAIN}/before/ClassesServlet.java`, region: 'servlet', highlight: [5, 8, 10, 14] },
    },
    {
      id: 'front-controller',
      visible: MVC,
      highlight: ['dispatcher', 'mapping'],
      packets: [
        { link: 'l-tomcat-dispatcher', label: 'every request' },
        { link: 'l-dispatcher-mapping', label: 'who handles /schedule?' },
      ],
      code: { file: `${TEST}/DispatcherTest.java`, region: 'front-controller', highlight: [3, 4, 5, 6] },
    },
    {
      id: 'controller',
      visible: MVC,
      highlight: ['controller'],
      packets: [
        { link: 'l-dispatcher-controller', label: 'day("mon", model)' },
        { link: 'l-controller-service', label: 'on("mon")' },
      ],
      code: { file: `${MAIN}/web/ScheduleController.java`, region: 'controller', highlight: [1, 2, 10, 11, 12, 14] },
    },
    {
      id: 'params',
      visible: MVC,
      highlight: ['dispatcher', 'controller'],
      packets: [{ link: 'l-dispatcher-controller', label: 'id=2, X-Box=Sur' }],
      code: { file: `${MAIN}/web/ScheduleController.java`, region: 'params', highlight: [1, 3, 4, 5] },
    },
    {
      id: 'view',
      visible: MVC,
      highlight: ['resolver', 'view'],
      packets: [
        { link: 'l-dispatcher-resolver', label: '"schedule"' },
        { link: 'l-resolver-view', label: 'render(model)' },
      ],
      code: { file: `${TEST}/web/ScheduleControllerTest.java`, region: 'view', highlight: [5, 6, 7] },
    },
    {
      id: 'response-body',
      visible: ['athlete', 'context', 'tomcat', 'dispatcher', 'controller', 'service', 'mapping', 'converter'],
      highlight: ['converter'],
      packets: [{ link: 'l-dispatcher-converter', label: 'WodClass → JSON' }],
      code: { file: `${MAIN}/web/ScheduleController.java`, region: 'params', highlight: [2, 11] },
    },
    {
      id: 'errors',
      visible: MVC,
      highlight: ['dispatcher'],
      packets: [{ link: 'l-tomcat-dispatcher', label: '400 · 404' }],
      code: { file: `${TEST}/web/ScheduleControllerTest.java`, region: 'errors', highlight: [3, 4, 5, 6, 7, 8] },
    },
    {
      id: 'boot',
      visible: MVC,
      highlight: ['tomcat', 'dispatcher'],
      packets: [],
      code: { file: `${TEST}/DispatcherTest.java`, region: 'front-controller', highlight: [3] },
    },
    {
      id: 'recap',
      visible: MVC,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/web/ScheduleController.java`, region: 'controller', highlight: [1, 10, 14] },
    },
  ],
};

export default scene;
