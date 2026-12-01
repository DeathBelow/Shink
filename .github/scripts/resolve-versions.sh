#!/usr/bin/env bash
# Fills in any "auto" versions in gradle.properties with the newest matching release
# from the NeoForge maven, and prints what was chosen.
set -euo pipefail

props=gradle.properties
get() { grep -E "^$1=" "$props" | cut -d= -f2-; }
set_prop() { sed -i "s|^$1=.*|$1=$2|" "$props"; }

repo=https://maven.neoforged.net/releases
prefix=$(get minecraft_prefix)

if [ "$(get neo_version)" = "auto" ]; then
  v=$(curl -fsSL "$repo/net/neoforged/neoforge/maven-metadata.xml" \
      | grep -oE "<version>${prefix//./\\.}\.[^<]+</version>" \
      | sed -E 's|</?version>||g' | sort -V | tail -1)
  [ -n "$v" ] || { echo "No NeoForge version found for Minecraft $prefix" >&2; exit 1; }
  set_prop neo_version "$v"
fi

if [ "$(get moddevgradle_version)" = "auto" ]; then
  v=$(curl -fsSL "$repo/net/neoforged/moddev/net.neoforged.moddev.gradle.plugin/maven-metadata.xml" \
      | grep -oE "<version>[0-9.]+</version>" \
      | sed -E 's|</?version>||g' | sort -V | tail -1)
  [ -n "$v" ] || { echo "No ModDevGradle version found" >&2; exit 1; }
  set_prop moddevgradle_version "$v"
fi

echo "Minecraft:     $prefix"
echo "NeoForge:      $(get neo_version)"
echo "ModDevGradle:  $(get moddevgradle_version)"
