#!/usr/bin/env bash
# Checks that every azan, dua and recitation address in Catalog.kt still answers, and that each azan and dua still
# has the checksum that was verified. Run it when something stops playing, or before a release.
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CATALOG="$ROOT/app/src/main/java/com/azantime/tv/audio/Catalog.kt"
TMP="$(mktemp -d)"; trap 'rm -r "$TMP"' EXIT
bad=0
# Recordings: an id line, then the address, then the checksum.
while read -r id url sum; do
  if curl -fsSL -m 120 --retry 2 -o "$TMP/f" "$url" && [ "$(shasum -a 256 "$TMP/f" | cut -d' ' -f1)" = "$sum" ]; then echo "ok       $id"
  else echo "CHANGED  $id  $url"; bad=1; fi
done < <(awk -F'"' '/^ +"[a-z_0-9]+", "/{id=$2} /^ +"https:/{url=$2} /^ +"[0-9a-f]{64}"/{print id, url, $2}' "$CATALOG")
# Recitations are streamed, so only that the address serves audio and can start partway through.
MP3_QURAN="$(awk -F'"' '/const val MP3_QURAN/{print $2}' "$CATALOG")"
while read -r id path; do
  url="${path/\$MP3_QURAN/$MP3_QURAN}"
  code="$(curl -s -m 30 -r 4000000-4000999 -o /dev/null -w '%{http_code}' "$url")"
  if [ "$code" = 206 ]; then echo "ok       recitation $id"; else echo "FAILED   recitation $id ($code)  $url"; bad=1; fi
done < <(awk -F'"' '/Reciter\("/{print $2, $(NF-1)}' "$CATALOG")
exit $bad
