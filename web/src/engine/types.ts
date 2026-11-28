import type { Locale } from '../i18n';
import type { Snippet } from '../lib/snippets';
import type { IconName } from './icons';

export type { Locale };
/** The six sections of the Spring Professional exam (spec §2.1), in exam order. */
export const CATEGORIES = ['core', 'data', 'web', 'testing', 'security', 'boot'] as const;
export type Category = (typeof CATEGORIES)[number];
export type Level = 'beginner' | 'intermediate' | 'advanced';
export type EntityKind = 'actor' | 'block' | 'interface' | 'container';
export type LinkStyle = 'call' | 'implements' | 'injects';
export type Tone = 'neutral' | 'accent' | 'warn' | 'danger';

export type IsoPoint = { x: number; y: number; z?: number };
export type IsoSize = { w: number; d: number; h: number };

export type Entity = {
  id: string;
  kind: EntityKind;
  label: string;
  pos: IsoPoint;
  size: IsoSize;
  tone: Tone;
  /** Decal on blocks, cartridges and sockets (ADR 0001); not allowed on actors or containers. */
  icon?: IconName;
};

export type Link = { id: string; from: string; to: string; style: LinkStyle };

export type Packet = { link: string; label: string; reverse?: boolean };

export type SnippetRef = { file: string; region: string; highlight: number[] };

export type SceneStep = {
  id: string;
  visible: string[];
  highlight: string[];
  packets: Packet[];
  code?: SnippetRef;
};

export type Scene = { entities: Entity[]; links: Link[]; steps: SceneStep[] };

export type StepText = { id: string; title: string; html: string; describe: string };

export type QuizQuestion = { q: string; options: string[]; answer: number; explain: string };

export type Recap = {
  /** The lesson's idea in one or two sentences. */
  intent: string;
  /** Annotations, interfaces and classes the reader must recognise. */
  pieces: string[];
  /** Facts worth memorising for the exam. */
  remember: string[];
  /** Exam traps: what looks right but is not. */
  traps: string[];
  /** Slugs of related lessons. */
  related: string[];
};

export type LessonText = {
  title: string;
  summary: string;
  minutes: number;
  level: Level;
  steps: StepText[];
  recap: Recap;
  quiz: QuizQuestion[];
};

export type Lesson = {
  slug: string;
  category: Category;
  scene: Scene;
  texts: Record<Locale, LessonText>;
  /** Loaded code snippets keyed `${file}#${region}`. */
  snippets: Map<string, Snippet>;
};

export type ResolvedStep = SceneStep & { text: StepText; snippet?: Snippet };
