"""Quote YAML list items / scalars in lesson frontmatter that contain ': ' or start with special chars."""
import sys, re
for path in sys.argv[1:]:
    src = open(path).read()
    end = src.index('\n---\n', 4)
    fm, body = src[:end], src[end:]
    out = []
    changed = 0
    for line in fm.split('\n'):
        m = re.match(r'^(\s*-\s+|\s*(?:q|explain|intent|summary|title):\s+)(.*)$', line)
        if m and not re.match(r'^\s*-\s+(q|options|answer|explain):', line):
            head, val = m.group(1), m.group(2)
            if val and val[0] not in '"\'[{' and (': ' in val or val.endswith(':') or val[0] in '@`*&!%|>#' or ' #' in val or val.strip().isdigit() or val.strip() in ('true', 'false', 'null', 'yes', 'no')):
                val = '"' + val.replace('\\', '\\\\').replace('"', '\\"') + '"'
                line = head + val
                changed += 1
        out.append(line)
    if changed:
        open(path, 'w').write('\n'.join(out) + body)
    print(f'{path}: {changed} quoted')
