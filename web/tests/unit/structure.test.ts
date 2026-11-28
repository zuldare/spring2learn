import { readdirSync } from 'node:fs';
import { resolve } from 'node:path';
import { structureOf } from '../../src/lib/structure';

const lessons = readdirSync(resolve(__dirname, '../../src/content/lessons')).filter(s => !s.startsWith('_'));
const KINDS = ['classDiagram', 'sequenceDiagram', 'flowchart LR', 'flowchart TB', 'stateDiagram-v2'];

describe.each(lessons)('%s structure.mmd', slug => {
  const src = structureOf(slug) ?? '';
  test('exists and is a Mermaid UML diagram (class, sequence, flowchart or state)', () => {
    expect(KINDS).toContain(src.split('\n')[0].trim());
  });
  test('class diagrams give every class body a stereotype', () => {
    if (!src.startsWith('classDiagram')) return;
    for (const [, name, body] of src.matchAll(/^\s*class (\w+) \{([^}]*)\}/gm)) {
      expect(body.match(/<<[^>]+>>/g) ?? [], name).toHaveLength(1);
    }
  });
});
