#!/usr/bin/env python3
"""Modpack-Pakete des Ports bauen (Teil 23).

    python3 tools/make_pack.py [--no-build] [--version 2026.12.05]

Baut das Pack (CI=true ./gradlew pack) und schreibt nach build/modpack/:
  HeroMC-<v>-server.zip      Server: mods/, NeoForge-Installer, start-Skripte für die Installation, LIESMICH.txt
  HeroMC-<v>-prism.zip       Instanz für Prism Launcher / MultiMC (Hinzufügen → Importieren)
  HeroMC-<v>-curseforge.zip  Profil für die CurseForge-App (Erstellen → Importieren)
  HeroMC-<v>.mrpack          Modrinth-Format (Modrinth App, Prism, ATLauncher); Sodium nur auf dem Client

Inhalt aller Pakete: die Pack-Mods (build/pack/mods, mit TerraBlender), JEI und die Leistungs-Mods
(C2ME, Lithium, ScalableLux); die Client-Pakete zusätzlich build/pack/client-mods (Sodium).
Die Jars enthalten Original-Assets des Hexxit-Packs: nur für den eigenen Gebrauch, nicht veröffentlichen.
"""
import argparse
import datetime
import json
import os
import re
import subprocess
import sys
import urllib.request
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import extra_mods  # noqa: E402
from make_zip import jei_jar  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'build' / 'modpack'
NAME = 'HeroMC'
NOTE = ('Die Jars enthalten Texturen, Sounds und Vorlagen des originalen Hexxit-Packs (1.5.2). '
        'Nur für den eigenen Gebrauch; eine Veröffentlichung braucht die Zustimmung der jeweiligen Autoren.')


def prop(key):
    return re.search(rf'^{key}=(\S+)', (ROOT / 'gradle.properties').read_text(), re.M).group(1)


MC = prop('minecraft_version')
NEO = prop('neo_version')
INSTALLER_URL = (f'https://maven.neoforged.net/releases/net/neoforged/neoforge/{NEO}/'
                 f'neoforge-{NEO}-installer.jar')

SERVER_README = f"""HeroMC – Hexxit 1.0.11 für Minecraft {MC} (NeoForge {NEO}), Server

1. Java 25 installieren.
2. Server installieren (lädt Minecraft und NeoForge, einmalig, braucht Internet):
     Linux/macOS:  ./install.sh        Windows: install.bat
3. eula.txt lesen und eula=true eintragen (beim ersten Start legt der Server die Datei an).
4. Starten:  ./run.sh  bzw.  run.bat  (Speicher in user_jvm_args.txt, z. B. -Xmx6G)

Welttyp: ohne Eintrag „Hexxit Integrated“ (26.3-Welt mit Hexxit-Inhalten).
Für die originale 1.5.2-Welt vor dem ersten Start in server.properties:  level-type=hexxit\\:legacy
Pack-Einstellungen stehen nach dem ersten Start unter config/ (z. B. worldgen152-startup.toml).

{NOTE}
"""

CLIENT_README = f"""HeroMC – Hexxit 1.0.11 für Minecraft {MC} (NeoForge {NEO})

Prism Launcher / MultiMC:  Instanz hinzufügen → Importieren → HeroMC-*-prism.zip
CurseForge-App:            Erstellen (Create Custom Profile) → Importieren → HeroMC-*-curseforge.zip
Modrinth App / ATLauncher:  HeroMC-*.mrpack importieren
Von Hand:                   NeoForge {NEO} installieren und den Ordner mods/ aus einem der Pakete übernehmen.

Java 25, mindestens 6 GB Speicher für das Spiel empfohlen.
Neue Welt: „Hexxit Integrated“ ist der Standard; die originale 1.5.2-Welt heißt „Hexxit Legacy (1.5.2)“.

{NOTE}
"""


def download_installer():
    target = ROOT / '.cache' / 'neoforge' / f'neoforge-{NEO}-installer.jar'
    if not target.exists():
        target.parent.mkdir(parents=True, exist_ok=True)
        req = urllib.request.Request(INSTALLER_URL, headers={'User-Agent': 'heromc-pack'})
        with urllib.request.urlopen(req, timeout=180) as r:
            target.write_bytes(r.read())
    return target


def put(z, name, data, executable=False):
    info = zipfile.ZipInfo(name, date_time=(2026, 1, 1, 0, 0, 0))
    info.compress_type = zipfile.ZIP_DEFLATED
    info.external_attr = (0o755 if executable else 0o644) << 16
    z.writestr(info, data)


def put_jars(z, prefix, jars):
    for jar in jars:
        put(z, f'{prefix}{jar.name}', jar.read_bytes())


def server_zip(path, mods, installer):
    with zipfile.ZipFile(path, 'w') as z:
        put_jars(z, 'mods/', mods)
        put(z, installer.name, installer.read_bytes())
        put(z, 'install.sh', f'#!/bin/sh\ncd "$(dirname "$0")"\njava -jar {installer.name} --install-server\n', True)
        put(z, 'install.bat', f'@echo off\r\ncd /d "%~dp0"\r\njava -jar {installer.name} --install-server\r\n')
        put(z, 'user_jvm_args.txt', '# Speicher für den Server\n-Xmx6G\n')
        put(z, 'LIESMICH.txt', SERVER_README)


def prism_zip(path, mods, version):
    pack = {'formatVersion': 1, 'components': [
        {'uid': 'net.minecraft', 'version': MC, 'important': True},
        {'uid': 'net.neoforged', 'version': NEO},
    ]}
    cfg = (f'InstanceType=OneSix\nname={NAME} {version}\niconKey=default\n'
           'OverrideMemory=true\nMinMemAlloc=2048\nMaxMemAlloc=6144\n')
    with zipfile.ZipFile(path, 'w') as z:
        put(z, 'instance.cfg', cfg)
        put(z, 'mmc-pack.json', json.dumps(pack, indent=2))
        put_jars(z, '.minecraft/mods/', mods)
        put(z, '.minecraft/LIESMICH.txt', CLIENT_README)


def curseforge_zip(path, mods, version):
    manifest = {
        'minecraft': {'version': MC, 'modLoaders': [{'id': f'neoforge-{NEO}', 'primary': True}],
                      'recommendedRam': 6144},
        'manifestType': 'minecraftModpack', 'manifestVersion': 1,
        'name': NAME, 'version': version, 'author': 'HeroMC', 'files': [], 'overrides': 'overrides',
    }
    with zipfile.ZipFile(path, 'w') as z:
        put(z, 'manifest.json', json.dumps(manifest, indent=2))
        put(z, 'modlist.html', '<ul>\n' + ''.join(f'<li>{j.name}</li>\n' for j in mods) + '</ul>\n')
        put_jars(z, 'overrides/mods/', mods)
        put(z, 'overrides/LIESMICH.txt', CLIENT_README)


def mrpack(path, common, client_only, version):
    index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': version, 'name': NAME,
             'summary': 'Hexxit 1.0.11 für Minecraft ' + MC, 'files': [],
             'dependencies': {'minecraft': MC, 'neoforge': NEO}}
    with zipfile.ZipFile(path, 'w') as z:
        put(z, 'modrinth.index.json', json.dumps(index, indent=2))
        put_jars(z, 'overrides/mods/', common)
        put_jars(z, 'client-overrides/mods/', client_only)
        put(z, 'client-overrides/LIESMICH.txt', CLIENT_README)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--no-build', action='store_true')
    ap.add_argument('--version', default=datetime.date.today().strftime('%Y.%m.%d'))
    args = ap.parse_args()
    if not args.no_build:
        subprocess.run(['./gradlew', 'pack', '-q'], cwd=ROOT, check=True, env={**os.environ, 'CI': 'true'})
    common = sorted((ROOT / 'build' / 'pack' / 'mods').glob('*.jar'))
    common += [jei_jar()] + extra_mods.download(extra_mods.PERF_MODS)
    client_only = sorted((ROOT / 'build' / 'pack' / 'client-mods').glob('*.jar'))
    installer = download_installer()

    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob(f'{NAME}-*'):
        old.unlink()
    v = args.version
    server_zip(OUT / f'{NAME}-{v}-server.zip', common, installer)
    prism_zip(OUT / f'{NAME}-{v}-prism.zip', common + client_only, v)
    curseforge_zip(OUT / f'{NAME}-{v}-curseforge.zip', common + client_only, v)
    mrpack(OUT / f'{NAME}-{v}.mrpack', common, client_only, v)
    (OUT / 'LIESMICH.txt').write_text(CLIENT_README)
    for f in sorted(OUT.iterdir()):
        print(f'{f.relative_to(ROOT)}  {f.stat().st_size / 1e6:.1f} MB')
    print(f'{len(common)} Mods für Client und Server, {len(client_only)} nur Client')


if __name__ == '__main__':
    main()
