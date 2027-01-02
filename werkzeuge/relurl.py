# Erzeugt den Link „neues GitHub-Release“ mit Titel und Text aus README („## Neu in x.y.z“) und Download-Hinweis.
import os, sys, re, urllib.parse
v = sys.argv[1]
readme = open(os.environ.get('HTS', '/home/claude/hamburger-turniersoftware---hts') + '/README.md', encoding='utf-8').read()
m = re.search(r'## Neu in ' + re.escape(v) + r'[^\n]*\n\n(.*?)\n\n## ', readme, re.S)
body = re.sub(r'\n  ', ' ', m.group(1).strip())
body += ('\n\n**Download:** Windows: `hts-%s-windows.zip` entpacken und „HTS starten.bat“ ausführen. Linux: `hts-%s-linux.tar.gz` '
         'entpacken und „HTS starten.sh“ ausführen. macOS (M-Chip): `hts-%s-macos.tar.gz` entpacken, beim ersten Mal Rechtsklick auf '
         '„HTS starten.command“ → „Öffnen“. Java ist jeweils enthalten.' % (v, v, v))
if '--nur-server' in sys.argv:  # reines Server-Release ohne Desktop-Pakete
    body = body.split('\n\n**Download:**')[0]
if '--server' in sys.argv or '--nur-server' in sys.argv:      # nur, wenn sich am Server etwas geändert hat
    body += '\n\n**Live-Server:** `hts-server-%s.tar.gz` mit `./update.sh` einspielen (Anleitung in LIESMICH.txt).' % v
q = urllib.parse.quote
print('https://github.com/Knutilon/Hamburger-Turniersoftware---HTS/releases/new?tag=v%s&target=main&title=%s&body=%s'
      % (v, q('HTS ' + v, safe=''), q(body, safe='')))
