#!/usr/bin/env bash
# What is new in the launchers this one comes from, since the versions in docs/upstream-reviewed.txt.
# Prints Markdown, or nothing when there is no news. .github/workflows/upstream.yml runs it every week.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

while read -r repo reviewed _; do
  dir="$tmp/${repo#*/}"
  git clone --quiet --bare --filter=blob:none "https://github.com/$repo" "$dir"
  # The newest version, or the newest commit where versions are not tagged
  newest=$(git -C "$dir" for-each-ref --sort=-creatordate --count=1 --format='%(refname:short)' 'refs/tags/v*')
  [ -n "$newest" ] || newest=$(git -C "$dir" rev-parse HEAD)
  # The launcher's code and the lists for this stick. In a code block, so that names and numbers in other
  # people's commits neither notify anyone nor link back to their issues.
  changes=$(git -C "$dir" log --no-merges --format='%as  %s' "$reviewed..$newest" -- \
    launcher/app/src/main/java launcher/app/src/main/AndroidManifest.xml 'examples/amazon-fire-tv-stick-4k*' | tr -d '`')
  [ -n "$changes" ] || continue
  printf '## %s: %s (last looked at: %s)\n\n' "$repo" "${newest:0:12}" "${reviewed:0:12}"
  printf '[All the changes](https://github.com/%s/compare/%s...%s). In the launcher and in the lists for this stick (%s commits):\n\n' \
    "$repo" "$reviewed" "$newest" "$(wc -l <<<"$changes")"
  # shellcheck disable=SC2016
  printf '```\n%s\n```\n\n' "$(head -200 <<<"$changes")"
done < <(grep -vE '^\s*(#|$)' docs/upstream-reviewed.txt) > "$tmp/news.md"

[ -s "$tmp/news.md" ] || exit 0
cat "$tmp/news.md"
echo 'What to do with it: "A new version of the original launchers" in docs/updating.md.'
