#!/usr/bin/env bash
# Upload one jar to the CurseForge project, tagged with the given Minecraft versions, Fabric and both environments.
# DRY_RUN=1 only prints the metadata (still needs the token to resolve version ids).
# Usage: CURSEFORGE_TOKEN=... CURSEFORGE_PROJECT_ID=... curseforge-upload.sh <jar> <display name> <changelog file> <mc versions, comma separated>
set -euo pipefail
jar=$1 name=$2 changelog=$3 want=$4
api=https://minecraft.curseforge.com/api
auth=(-H "X-Api-Token: $CURSEFORGE_TOKEN")

types=$(curl -fsS "${auth[@]}" "$api/game/version-types" \
  | jq '[.[] | select(.slug | test("^minecraft-[0-9]|^modloader$|^environment$")) | .id]')
ids=$(curl -fsS "${auth[@]}" "$api/game/versions" \
  | jq --argjson types "$types" --arg want "$want,Fabric,Client,Server" '
      ($want | split(",")) as $w
      | [.[] | select((.gameVersionTypeID as $t | $types | index($t)) and (.name as $n | $w | index($n)))]
      | if length == ($w | length) then map(.id) else error("CurseForge knows only \(map(.name)) of \($w)") end')

metadata=$(jq -n --arg name "$name" --rawfile changelog "$changelog" --argjson ids "$ids" \
  '{displayName: $name, changelog: $changelog, changelogType: "markdown", gameVersions: $ids, releaseType: "release"}')
echo "$metadata"
[ "${DRY_RUN:-}" = 1 ] && exit 0

curl -fsS "${auth[@]}" --form-string "metadata=$metadata" -F "file=@$jar" "$api/projects/$CURSEFORGE_PROJECT_ID/upload-file"
echo
