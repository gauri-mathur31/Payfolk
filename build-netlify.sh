#!/bin/sh
set -eu

REPO_SLUG=""
SOURCE_URL="${REPOSITORY_URL:-}"

if [ -z "$SOURCE_URL" ] && command -v git >/dev/null 2>&1; then
  SOURCE_URL="$(git config --get remote.origin.url || true)"
fi

if [ -n "$SOURCE_URL" ]; then
  CLEAN_URL="$(printf '%s' "$SOURCE_URL" | sed -e 's/\.git$//' -e 's|^git@github\.com:|https://github.com/|')"
  case "$CLEAN_URL" in
    *github.com/*/*)
      REPO_SLUG="$(printf '%s' "$CLEAN_URL" | sed -n 's|.*github\.com/\([^/]*/[^/]*\).*|\1|p')"
      ;;
  esac
fi

if [ -n "$REPO_SLUG" ]; then
  echo "Detected GitHub repository: $REPO_SLUG"
  sed "s|__GITHUB_REPO__|$REPO_SLUG|g" netlify-site/index.html > netlify-site/index.html.tmp
  mv netlify-site/index.html.tmp netlify-site/index.html

  APK_URL="https://github.com/$REPO_SLUG/releases/latest/download/MyTeam.apk"
  echo "Checking for latest APK at $APK_URL ..."
  if curl -fsSL -L --max-time 60 -o netlify-site/MyTeam.apk "$APK_URL"; then
    echo "Bundled MyTeam.apk directly into Netlify publish folder."
  else
    rm -f netlify-site/MyTeam.apk
    echo "Release APK not ready yet; Netlify download page will link to GitHub Releases."
  fi
else
  echo "No GitHub REPOSITORY_URL detected; keeping dynamic setup fallback."
fi
