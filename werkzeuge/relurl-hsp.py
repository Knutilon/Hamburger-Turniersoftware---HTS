# Link „neues GitHub-Release“ für HSP mit Titel und Text aus README („## Neu in x.y.z“).
import os, sys, re, urllib.parse
v = sys.argv[1]
readme = open(os.environ.get('HSP', '/home/claude/hsp---hamburger-spieltagsprogramm') + '/README.md', encoding='utf-8').read()
m = re.search(r'## Neu in ' + re.escape(v) + r'\n\n(.*?)(\n\n## |\Z)', readme, re.S)
body = re.sub(r'\n  ', ' ', m.group(1).strip())
body += ('\n\n**Download:** Windows: `hsp-%s-windows.zip` entpacken und „HSP starten.bat“ ausführen. Linux: `hsp-%s-linux.tar.gz` '
         'entpacken und „HSP starten.sh“ ausführen. macOS (M-Chip): `hsp-%s-macos.tar.gz` entpacken, beim ersten Mal Rechtsklick auf '
         '„HSP starten.command“ → „Öffnen“. Java ist jeweils enthalten.' % (v, v, v))
q = urllib.parse.quote
print('https://github.com/Knutilon/HSP---Hamburger-Spieltagsprogramm/releases/new?tag=v%s&target=main&title=%s&body=%s'
      % (v, q('HSP ' + v, safe=''), q(body, safe='')))
