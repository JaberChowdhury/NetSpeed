#!/usr/bin/env python3
"""Generate CHANGELOG.md / release notes from git tags + commit subjects.
Usage: changelog.py            -> writes CHANGELOG.md (all tags, newest first)
       changelog.py --notes v0.1.2 -> prints that release's section only"""
import subprocess, sys, re
def git(*a): return subprocess.check_output(['git',*a],text=True).strip()
def tags():
    t=[x for x in git('tag','--list','v*').splitlines() if re.fullmatch(r'v\d+\.\d+\.\d+',x)]
    return sorted(t,key=lambda x:[int(n) for n in x[1:].split('.')])
def section(tag,prev):
    rng=f'{prev}..{tag}' if prev else tag
    date=git('log','-1','--format=%cs',tag)
    lines=[l for l in git('log',rng,'--format=%s','--no-merges').splitlines() if l]
    groups={'Features':[],'Fixes':[],'Changes':[]}
    for l in lines:
        m=re.match(r'(feat|fix|feature|bugfix)(\(.+\))?:\s*(.+)',l,re.I)
        if m: groups['Features' if m.group(1).lower().startswith('feat') else 'Fixes'].append(m.group(3).capitalize())
        elif re.search(r'\bfix',l,re.I): groups['Fixes'].append(l)
        elif re.search(r'\badd|implement|introduce',l,re.I): groups['Features'].append(l)
        else: groups['Changes'].append(l)
    out=[f'## {tag} — {date}','']
    for g,items in groups.items():
        if items: out+=[f'### {g}','']+[f'- {i}' for i in items]+['']
    return '\n'.join(out).rstrip()+'\n'
ts=tags()
if '--notes' in sys.argv:
    tag=sys.argv[sys.argv.index('--notes')+1]
    i=ts.index(tag) if tag in ts else len(ts)
    print(section(tag,ts[i-1] if i>0 else None))
else:
    body='\n'.join(section(t,ts[i-1] if i>0 else None) for i,t in reversed(list(enumerate(ts))))
    open('CHANGELOG.md','w').write('# Changelog\n\n'+body)
    print('CHANGELOG.md written:',', '.join(reversed(ts)))
