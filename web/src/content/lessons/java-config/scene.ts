import type { Category, Entity, Scene } from '../../../engine/types';
import { cell, platformAround } from '../../../lib/scene-kit';

export const category: Category = 'core';

const MAIN = 'core/java-config/src/main/java/com/spring2learn/box/javaconfig';
const TEST = 'core/java-config/src/test/java/com/spring2learn/box/javaconfig';

/*
 * Layout (screen grid): BoxConfig on top, the two imported configuration classes in the middle row,
 * the beans they create in the bottom row (diagonal links only: a vertical link leaves no room for its packet). The configuration spot on the left is shared by
 * PricingConfig, its CGLIB proxy, the lite version, FirstConfig and the final class; the right one by
 * ClockConfig and SecondConfig; the "greeting" bean borrows DropInService's spot.
 */
const entities: Entity[] = [
  { id: 'context', kind: 'container', label: 'ApplicationContext', ...platformAround([[-18, 2], [11, 12], [0, -6], [-15, 12]]), tone: 'neutral' },
  { id: 'box', kind: 'block', label: 'BoxConfig', ...cell(0, -6), tone: 'accent', icon: 'file' },
  { id: 'pricing', kind: 'block', label: 'PricingConfig', ...cell(-6, 2), tone: 'neutral', icon: 'file' },
  { id: 'proxy', kind: 'block', label: 'PricingConfig$$SpringCGLIB', ...cell(-6, 2), tone: 'accent', icon: 'shield' },
  { id: 'lite', kind: 'block', label: 'LitePricingConfig', ...cell(-6, 2), tone: 'warn', icon: 'file' },
  { id: 'finalCfg', kind: 'block', label: 'final FinalConfig', ...cell(-6, 2), tone: 'danger', icon: 'warning' },
  { id: 'first', kind: 'block', label: 'FirstConfig', ...cell(-6, 2), tone: 'neutral', icon: 'file' },
  { id: 'clockConfig', kind: 'block', label: 'ClockConfig', ...cell(8, 2), tone: 'neutral', icon: 'file' },
  { id: 'second', kind: 'block', label: 'SecondConfig', ...cell(8, 2), tone: 'danger', icon: 'file' },
  { id: 'membership', kind: 'block', label: 'MembershipService', ...cell(-15, 12), tone: 'neutral', icon: 'ticket' },
  { id: 'priceList', kind: 'block', label: 'PriceList', ...cell(-9, 12), tone: 'neutral', icon: 'tag' },
  { id: 'priceList2', kind: 'block', label: 'PriceList (copy)', ...cell(-18, 2), tone: 'warn', icon: 'tag' },
  { id: 'dropIn', kind: 'block', label: 'DropInService', ...cell(-3, 12), tone: 'neutral', icon: 'ten' },
  { id: 'greeting', kind: 'block', label: 'greeting', ...cell(-3, 12), tone: 'warn', icon: 'tag' },
  { id: 'clock', kind: 'block', label: 'boxClock', ...cell(11, 12), tone: 'neutral', icon: 'timer' },
];

const BEANS = ['context', 'priceList', 'membership', 'dropIn'];
const ALL = ['context', 'box', 'pricing', 'clockConfig', 'priceList', 'membership', 'dropIn', 'clock'];

const scene: Scene = {
  entities,
  links: [
    { id: 'l-box-pricing', from: 'box', to: 'pricing', style: 'call' },
    { id: 'l-box-clockconfig', from: 'box', to: 'clockConfig', style: 'call' },
    { id: 'l-pricing-pricelist', from: 'pricing', to: 'priceList', style: 'call' },
    { id: 'l-pricing-membership', from: 'pricing', to: 'membership', style: 'call' },
    { id: 'l-pricing-dropin', from: 'pricing', to: 'dropIn', style: 'call' },
    { id: 'l-proxy-pricelist', from: 'proxy', to: 'priceList', style: 'call' },
    { id: 'l-lite-pricelist', from: 'lite', to: 'priceList', style: 'call' },
    { id: 'l-lite-pricelist2', from: 'lite', to: 'priceList2', style: 'call' },
    { id: 'l-pricelist-membership', from: 'priceList', to: 'membership', style: 'injects' },
    { id: 'l-pricelist-dropin', from: 'priceList', to: 'dropIn', style: 'injects' },
    { id: 'l-pricelist2-membership', from: 'priceList2', to: 'membership', style: 'injects' },
    { id: 'l-clockconfig-clock', from: 'clockConfig', to: 'clock', style: 'call' },
    { id: 'l-first-greeting', from: 'first', to: 'greeting', style: 'call' },
    { id: 'l-second-greeting', from: 'second', to: 'greeting', style: 'call' },
    { id: 'l-final-pricelist', from: 'finalCfg', to: 'priceList', style: 'call' },
  ],
  steps: [
    {
      id: 'bean-method',
      visible: ['context', 'pricing', 'priceList'],
      highlight: ['pricing', 'priceList'],
      packets: [{ link: 'l-pricing-pricelist', label: 'new' }],
      code: { file: `${MAIN}/PricingConfig.java`, region: 'pricing-config', highlight: [1, 4, 5, 6] },
    },
    {
      id: 'inter-bean',
      visible: [...BEANS, 'pricing'],
      highlight: ['pricing'],
      packets: [
        { link: 'l-pricing-membership', label: 'priceList()' },
        { link: 'l-pricing-dropin', label: 'priceList()' },
      ],
      code: { file: `${MAIN}/PricingConfig.java`, region: 'pricing-config', highlight: [11, 16] },
    },
    {
      id: 'cglib',
      visible: [...BEANS, 'proxy'],
      highlight: ['proxy', 'priceList'],
      packets: [
        { link: 'l-pricelist-membership', label: 'same' },
        { link: 'l-pricelist-dropin', label: 'same' },
      ],
      code: { file: `${TEST}/ProxyBeanMethodsTest.java`, region: 'cglib', highlight: [4, 6, 7, 8, 9] },
    },
    {
      id: 'lite',
      visible: ['context', 'lite', 'priceList', 'priceList2', 'membership', 'dropIn'],
      highlight: ['lite', 'priceList2'],
      packets: [{ link: 'l-lite-pricelist2', label: 'new again' }],
      code: { file: `${MAIN}/LitePricingConfig.java`, region: 'lite', highlight: [1, 11, 14, 15] },
    },
    {
      id: 'import',
      visible: ALL,
      highlight: ['box'],
      packets: [
        { link: 'l-box-pricing', label: '@Import' },
        { link: 'l-box-clockconfig', label: '@Import' },
      ],
      code: { file: `${MAIN}/BoxConfig.java`, region: 'import', highlight: [1, 2] },
    },
    {
      id: 'naming',
      visible: ALL,
      highlight: ['clockConfig', 'clock'],
      packets: [{ link: 'l-clockconfig-clock', label: '2 names' }],
      code: { file: `${MAIN}/ClockConfig.java`, region: 'naming', highlight: [4, 5] },
    },
    {
      id: 'overriding',
      visible: ['context', 'first', 'second', 'greeting'],
      highlight: ['second', 'greeting'],
      packets: [
        { link: 'l-first-greeting', label: '"first"' },
        { link: 'l-second-greeting', label: '"second"' },
      ],
      code: { file: `${TEST}/OverridingTest.java`, region: 'overriding', highlight: [3, 4, 10, 13, 14] },
    },
    {
      id: 'final-trap',
      visible: ['context', 'finalCfg', 'priceList'],
      highlight: ['finalCfg'],
      packets: [],
      code: { file: `${TEST}/FinalConfigTest.java`, region: 'final', highlight: [2, 11, 12, 13] },
    },
    {
      id: 'recap',
      visible: ALL,
      highlight: [],
      packets: [],
      code: { file: `${MAIN}/BoxConfig.java`, region: 'import', highlight: [1, 2] },
    },
  ],
};

export default scene;
