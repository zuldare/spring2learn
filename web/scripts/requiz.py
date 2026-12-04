"""Move the correct option of quiz question N (1-based) to position P (0-based) in every locale file."""
import sys, re, yaml
slug, moves = sys.argv[1], [tuple(map(int, m.split(':'))) for m in sys.argv[2:]]
for lang in ('es', 'en', 'fr', 'de'):
    path = f'{slug}/{lang}.md'
    src = open(path).read()
    fm_end = src.index('\n---\n', 4)
    fm, body = src[4:fm_end], src[fm_end:]
    lines = fm.split('\n')
    # locate each question block: "  - q:" lines
    qstarts = [i for i, l in enumerate(lines) if l.startswith('  - q:')]
    for n, pos in moves:
        qi = qstarts[n - 1]
        end = qstarts[n] if n < len(qstarts) else len(lines)
        opt_i = next(i for i in range(qi, end) if lines[i].strip() == 'options:')
        opts = []
        j = opt_i + 1
        while j < end and lines[j].startswith('      - '):
            opts.append(lines[j]); j += 1
        ans_i = next(i for i in range(qi, end) if lines[i].strip().startswith('answer:'))
        ans = int(lines[ans_i].split(':')[1])
        correct = opts.pop(ans)
        opts.insert(pos, correct)
        lines[opt_i + 1:opt_i + 1 + len(opts)] = opts
        lines[ans_i] = re.sub(r'answer: \d+', f'answer: {pos}', lines[ans_i])
    open(path, 'w').write('---\n' + '\n'.join(lines) + body)
    print(path, [int(re.search(r'answer: (\d+)', l).group(1)) for l in lines if l.strip().startswith('answer:')])
