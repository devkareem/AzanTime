#!/usr/bin/env python3
"""Builds app/src/main/assets/cities.tsv from GeoNames (https://www.geonames.org, CC BY 4.0),
with Arabic names from Wikidata (CC0), matched by GeoNames ID.

Usage: python3 -I tools/make_cities.py <cities15000.txt> <admin1CodesASCII.txt>
"""
import json
import os
import re
import sys
import time
import urllib.parse
import urllib.request
from zoneinfo import ZoneInfo

ARAB = set('AE BH DZ EG IQ JO KW LB LY MA MR OM PS QA SA SD SY TN YE SO DJ KM'.split())
MUSLIM = set('TR PK ID MY BD IR AF AZ UZ KZ TM KG TJ BN MV SN ML NE GM GN SL TD NG AL XK BA'.split())
DISTRICTS = {'PPLX', 'PPLH', 'PPLQ', 'PPLW'}

# Names that matter most here, whatever the sources say.
NAMES = {
    ('Wesley Chapel', 'US'): 'ويزلي تشابل',
    ('Tampa', 'US'): 'تامبا',
    ('Mecca', 'SA'): 'مكة المكرمة',
    ('Medina', 'SA'): 'المدينة المنورة',
}
ARABIC = re.compile('^[ء-ْ٠-٩ڤپچگ 0-9-]+$')


def wanted(country, region, population):
    if country == 'US':
        return population >= (30_000 if region == 'FL' else 150_000)
    return population >= (60_000 if country in ARAB else 300_000 if country in MUSLIM else 500_000)


def arabic_names(ids):
    names = {}
    for i in range(0, len(ids), 250):
        values = ' '.join(f'"{x}"' for x in ids[i:i + 250])
        query = ('SELECT ?id ?name WHERE { VALUES ?id { %s } ?city wdt:P1566 ?id; rdfs:label ?name. '
                 'FILTER(LANG(?name) = "ar") }' % values)
        body = urllib.parse.urlencode({'query': query, 'format': 'json'}).encode()
        request = urllib.request.Request(
            'https://query.wikidata.org/sparql', body, {'User-Agent': 'city-list-builder/1.0'})
        with urllib.request.urlopen(request, timeout=90) as response:
            found = json.load(response)['results']['bindings']
        for row in found:
            # Drops what sets an article apart from others, such as "(Florida)" or ", Florida".
            name = re.split('[(،,]', row['name']['value'])[0].strip()
            if ARABIC.match(name):
                names.setdefault(row['id']['value'], name)
        time.sleep(2)
    return names


def main(cities_file, regions_file):
    with open(regions_file, encoding='utf-8') as file:
        regions = {line.split('\t')[0]: line.split('\t')[1] for line in file}
    rows = []
    with open(cities_file, encoding='utf-8') as file:
        for line in file:
            f = line.rstrip('\n').split('\t')
            name, lat, lon, kind, country, admin, population, zone = (
                f[1], f[4], f[5], f[7], f[8], f[10], int(f[14]), f[17])
            if kind in DISTRICTS or not wanted(country, admin, population):
                continue
            ZoneInfo(zone)  # fails here rather than on the TV
            region = regions.get(f'{country}.{admin}', '') if country in ('US', 'CA') else ''
            rows.append((f[0], name, region, country, f'{float(lat):.4f}', f'{float(lon):.4f}', zone))

    arabic = arabic_names([r[0] for r in rows])
    rows = [(NAMES.get((r[1], r[3])) or arabic.get(r[0], ''),) + r[1:] for r in rows]
    rows.sort(key=lambda r: (r[3], r[2], r[1]))

    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    out = os.path.join(root, 'app/src/main/assets/cities.tsv')
    with open(out, 'w', encoding='utf-8') as file:
        file.write('# City data from GeoNames (geonames.org), CC BY 4.0, and Wikidata, CC0. '
                   'Made by tools/make_cities.py.\n')
        file.writelines('\t'.join(r) + '\n' for r in rows)
    missing = sum(1 for r in rows if not r[0])
    print(f'{len(rows)} cities, {missing} without an Arabic name, {os.path.getsize(out) // 1024} KB')


main(*sys.argv[1:3])
