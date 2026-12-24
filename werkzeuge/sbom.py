# HTS – Hamburger Turniersoftware
# Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
#
# SPDX-License-Identifier: AGPL-3.0-or-later
"""1.23.0 (#241): Stückliste (SBOM, CycloneDX 1.5 als JSON) eines fertig gepackten HTS-Pakets.

Aufruf: sbom.py <Paketordner> <windows|linux|macos|server> <Version> <Zieldatei>
Alle Versionen stammen aus den gepackten Dateien selbst; fehlt eine erwartete Angabe, bricht das Packen ab.
"""
import hashlib, json, os, re, struct, sys, uuid, zipfile
from datetime import datetime, timezone

ordner, art, version, ziel = sys.argv[1:5]
desktop = art != 'server'
jar_name = 'hts.jar' if desktop else 'hts-server.jar'
jar = zipfile.ZipFile(os.path.join(ordner, jar_name))
namen = sorted(n for n in jar.namelist() if not n.endswith('/'))
benutzt = set()
# Prüfsumme der Klassen → Version (siehe docs/ABHAENGIGKEITEN.md); nach einem Update ergänzen
BEKANNT = {
    'fc1e6e96a4b6f20247099553903e45154983f36092da9334ed2ab33fcdd47eb9': '1.3.5',
    '9725fa4e72941e5191da0e9614c3c88624547494525105fbe9faadd8669cd2a0': '2.2.0',
}


def lies(name):
    if name not in namen:
        sys.exit(f'SBOM: {name} fehlt in {jar_name}')
    return jar.read(name)


def wert(text, muster, was):
    m = re.search(muster, text, re.M)
    if not m:
        sys.exit(f'SBOM: Version von {was} nicht gefunden')
    return m.group(1).strip()


def summe(eintraege):
    """SHA-256 über „SHA-256 der Datei, zwei Leerzeichen, Pfad“ je Zeile, nach Pfad sortiert (wie „sha256sum … | sha256sum“)."""
    h = hashlib.sha256()
    for name, daten in sorted(eintraege):
        h.update(f'{hashlib.sha256(daten).hexdigest()}  {name}\n'.encode())
    return h.hexdigest()


def aus_jar(*anfaenge, ohne=None):
    treffer = [n for n in namen if n.startswith(anfaenge) and not (ohne and n.startswith(ohne))]
    if not treffer:
        sys.exit(f'SBOM: nichts gefunden für {anfaenge}')
    benutzt.update(treffer)
    return summe((n, jar.read(n)) for n in treffer)


def datei_summe(pfad):
    return hashlib.sha256(open(pfad, 'rb').read()).hexdigest()


def teil(typ, gruppe, name, ver, hersteller, lizenz, hash_, purl=None, hinweis=None, einzeln=False, url=None):
    c = {'type': typ, 'bom-ref': purl or f'hts:{name}@{ver}'}
    if gruppe:
        c['group'] = gruppe
    c.update(name=name, version=ver, supplier={'name': hersteller}, licenses=lizenz, hashes=[{'alg': 'SHA-256', 'content': hash_}])
    if purl:
        c['purl'] = purl
    if hinweis:
        c['description'] = hinweis
    if url:
        c['externalReferences'] = [{'type': 'website', 'url': url}]
    c['properties'] = [{'name': 'hts:sha256', 'value': 'Datei' if einzeln else 'Prüfsumme über die Liste aller enthaltenen Dateien (sha256sum, nach Pfad sortiert)'}]
    return c


def spdx(x):
    return [{'expression': x}] if ' ' in x else [{'license': {'id': x}}]


GPL_CE = spdx('GPL-2.0-only WITH Classpath-exception-2.0')
teile = []
# JavaFX: Module nach Klassenpfad und den Bibliotheken des Betriebssystems
fx = wert(lies('javafx.properties').decode(), r'^javafx\.version=(.+)$', 'JavaFX')
fx_mac_cpu = 'aarch64'
klasse = {'windows': 'win', 'linux': 'linux', 'macos': 'mac-' + fx_mac_cpu, 'server': 'linux'}[art]
if desktop:
    bibliothek = tuple(n for n in namen if '/' not in n and re.search(r'\.(so|dll|dylib)$', n))
    microsoft = re.compile(r'(msvcp|vcruntime|ucrtbase|api-ms-win-)')
    aus = aus_jar('javafx/', 'com/sun/', 'javafx.properties', 'javafx-swt.jar', 'META-INF/substrate/', *(n for n in bibliothek if not microsoft.match(n)))
    for modul in ('javafx-base', 'javafx-graphics', 'javafx-controls'):
        teile.append(teil('framework', 'org.openjfx', modul, fx, 'OpenJFX', GPL_CE, aus, f'pkg:maven/org.openjfx/{modul}@{fx}?classifier={klasse}',
                          'Die drei JavaFX-Module sind in hts.jar zusammengeführt; die Prüfsumme gilt für alle drei gemeinsam.', url='https://openjfx.io/'))
else:
    teile.append(teil('framework', 'org.openjfx', 'javafx-base', fx, 'OpenJFX', GPL_CE, aus_jar('javafx/', 'com/sun/', 'javafx.properties'),
                      f'pkg:maven/org.openjfx/javafx-base@{fx}?classifier={klasse}', 'Nur einzelne Klassen (Datenmodell).', url='https://openjfx.io/'))
if desktop:
    # PDFBox: pdfbox und pdfbox-io haben gemeinsame Pakete; fontbox liegt getrennt. Alle drei erscheinen in derselben Version.
    pb = wert(lies('org/apache/pdfbox/resources/version.properties').decode(), r'^pdfbox\.version=(.+)$', 'PDFBox')
    apache = spdx('Apache-2.0')
    for name, pfade in (('pdfbox-io', ('org/apache/pdfbox/io/',)), ('fontbox', ('org/apache/fontbox/',)), ('pdfbox', ('org/apache/pdfbox/',))):
        teile.append(teil('library', 'org.apache.pdfbox', name, pb, 'The Apache Software Foundation', apache, aus_jar(*pfade, ohne='org/apache/pdfbox/io/' if name == 'pdfbox' else None),
                          f'pkg:maven/org.apache.pdfbox/{name}@{pb}', url='https://pdfbox.apache.org/'))
    # Commons Logging und JSVG tragen im Jar keine Versionsangabe: Version über die bekannte Prüfsumme ihrer Klassen
    for name, gruppe, pfad, firma, liz, url in (
            ('commons-logging', 'commons-logging', 'org/apache/commons/logging/', 'The Apache Software Foundation', 'Apache-2.0', 'https://commons.apache.org/proper/commons-logging/'),
            ('jsvg', 'com.github.weisj', 'com/github/weisj/jsvg/', 'Jannis Weis', 'MIT', 'https://github.com/weisJ/jsvg')):
        pruef = aus_jar(pfad)
        v = BEKANNT.get(pruef)
        if not v:
            sys.exit(f'SBOM: {name} hat unbekannte Klassen ({pruef}) – nach einem Update Version und Prüfsumme in BEKANNT eintragen')
        teile.append(teil('library', gruppe, name, v, firma, spdx(liz), pruef, f'pkg:maven/{gruppe}/{name}@{v}', url=url,
                          hinweis='Version anhand der Prüfsumme der enthaltenen Klassen bestimmt'))
    if art == 'windows':      # Laufzeitbibliotheken von Microsoft, die JavaFX für Windows mitbringt
        for name, muster in (('Microsoft Visual C++ Runtime', r'(msvcp|vcruntime)140.*\.dll$'), ('Microsoft Universal C Runtime', r'(ucrtbase|api-ms-win-.*)\.dll$')):
            dlls = tuple(n for n in bibliothek if re.match(muster, n))
            haupt_dll = jar.read('vcruntime140.dll' if 'Visual' in name else 'ucrtbase.dll')
            p = haupt_dll.find(b'\xbd\x04\xef\xfe')      # VS_FIXEDFILEINFO
            if p < 0:
                sys.exit(f'SBOM: Version von {name} nicht gefunden')
            ms, ls = struct.unpack('<II', haupt_dll[p + 8:p + 16])
            v = f'{ms >> 16}.{ms & 65535}.{ls >> 16}.{ls & 65535}'
            teile.append(teil('library', None, name, v, 'Microsoft Corporation', [{'license': {'name': 'Microsoft Visual Studio Redistributable'}}],
                              aus_jar(*dlls), hinweis='Mit JavaFX für Windows ausgeliefert'))
    # Schrift: Version aus der Namenstabelle der TrueType-Datei
    schrift = lies('de/hts/fonts/ComicNeue-Bold.ttf')
    ver = None
    for i in range(struct.unpack('>H', schrift[4:6])[0]):
        tag, _, off, _ = struct.unpack('>4sIII', schrift[12 + 16 * i:28 + 16 * i])
        if tag == b'name':
            _, anzahl, texte = struct.unpack('>HHH', schrift[off:off + 6])
            for k in range(anzahl):
                p, _, _, nid, laenge, o = struct.unpack('>6H', schrift[off + 6 + 12 * k:off + 18 + 12 * k])
                if nid == 5:
                    roh = schrift[off + texte + o:off + texte + o + laenge]
                    ver = roh.decode('utf-16-be' if p in (0, 3) else 'latin-1')
    benutzt.add('de/hts/fonts/ComicNeue-Bold.ttf')
    teile.append(teil('file', None, 'Comic Neue Bold', wert(ver or '', r'([0-9]+\.[0-9]+)', 'Comic Neue'), 'Comic Neue Project Authors', spdx('OFL-1.1'),
                      hashlib.sha256(schrift).hexdigest(), hinweis='Schrift für Urkunden (in TrueType-Kurven umgerechnet)', einzeln=True, url='https://comicneue.com/'))
    logo = lies('de/hts/report/hattv-logo.png')
    benutzt.add('de/hts/report/hattv-logo.png')
    b, h = struct.unpack('>II', logo[16:24])
    teile.append(teil('file', None, 'Logo Hamburger Tisch-Tennis-Verband', f'{b}x{h}', 'Hamburger Tisch-Tennis-Verband e. V.',
                      [{'license': {'name': 'Rechte beim Verband, nicht unter der Lizenz von HTS'}}], hashlib.sha256(logo).hexdigest(), einzeln=True))
    # Java-Laufzeit
    jre = os.path.join(ordner, 'jre')
    rel = next((os.path.join(w, 'release') for w, _, d in os.walk(jre) if 'release' in d), None)
    if not rel:
        sys.exit('SBOM: jre/release fehlt')
    text = open(rel, encoding='utf-8').read()
    j = wert(text, r'^SEMANTIC_VERSION="([^"]+)"', 'Java')
    cpu = wert(text, r'^OS_ARCH="([^"]+)"', 'Java (Prozessor)')
    if art == 'macos' and cpu != fx_mac_cpu:
        sys.exit('SBOM: macOS-Prozessor passt nicht zu JavaFX')
    alle = []
    for w, _, ds in os.walk(jre):
        for d in ds:
            pfad = os.path.join(w, d)
            if os.path.isfile(pfad):
                alle.append((os.path.relpath(pfad, ordner).replace(os.sep, '/'), open(pfad, 'rb').read()))
    teile.append(teil('platform', None, 'Eclipse Temurin JRE', j, 'Eclipse Adoptium', GPL_CE, summe(alle),
                      f'pkg:generic/eclipse-temurin-jre@{j.replace("+", "%2B")}?arch={cpu}&os={art}', url='https://adoptium.net/'))
# Nichts übersehen: außer HTS selbst darf keine Klasse und keine Bibliothek ohne Eintrag bleiben
rest = [n for n in namen if n not in benutzt and not n.startswith(('de/hts/', 'META-INF/')) and n != 'module-info.class']
if rest:
    sys.exit('SBOM: ohne Eintrag in der Stückliste: ' + ', '.join(rest[:10]))

haupt = {'type': 'application', 'bom-ref': f'hts-{art}@{version}', 'name': 'HTS Live-Server' if not desktop else 'HTS – Hamburger Turniersoftware', 'version': version,
         'supplier': {'name': 'Richard Johan Frederich Michaelis'}, 'licenses': spdx('AGPL-3.0-or-later'),
         'hashes': [{'alg': 'SHA-256', 'content': datei_summe(os.path.join(ordner, jar_name))}],
         'purl': f'pkg:github/knutilon/hamburger-turniersoftware---hts@v{version}',
         'properties': [{'name': 'hts:paket', 'value': art}, {'name': 'hts:sha256', 'value': jar_name}]}
teile.sort(key=lambda c: c['bom-ref'])
bom = {'$schema': 'http://cyclonedx.org/schema/bom-1.5.schema.json', 'bomFormat': 'CycloneDX', 'specVersion': '1.5',
       'serialNumber': f'urn:uuid:{uuid.uuid4()}', 'version': 1,
       'metadata': {'timestamp': datetime.now(timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ'), 'component': haupt},
       'components': teile, 'dependencies': [{'ref': haupt['bom-ref'], 'dependsOn': [c['bom-ref'] for c in teile]}] + [{'ref': c['bom-ref']} for c in teile]}
erwartet = {'javafx-base'} if not desktop else {'javafx-base', 'javafx-graphics', 'javafx-controls', 'pdfbox', 'pdfbox-io', 'fontbox', 'commons-logging', 'jsvg',
                                               'Comic Neue Bold', 'Logo Hamburger Tisch-Tennis-Verband', 'Eclipse Temurin JRE'}
if art == 'windows':
    erwartet |= {'Microsoft Visual C++ Runtime', 'Microsoft Universal C Runtime'}
if {c['name'] for c in teile} != erwartet:
    sys.exit(f'SBOM: erwartet {erwartet}, gefunden {[c["name"] for c in teile]}')
with open(ziel, 'w', encoding='utf-8') as f:
    json.dump(bom, f, ensure_ascii=False, indent=2)
    f.write('\n')
print(f'SBOM {os.path.basename(ziel)}: {len(teile)} Komponenten')
