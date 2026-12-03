#!/bin/sh
# Opens the offline duit. companion in its own app window (Chrome or Edge), else Safari.
# Nothing is installed and nothing goes online; the page has connect-src 'none'.
PAGE="$(cd "$(dirname "$0")/../web" && pwd)/index.html"
for APP in "Google Chrome" "Microsoft Edge"; do
  if open -Ra "$APP" 2>/dev/null; then
    open -na "$APP" --args --app="file://$PAGE" --user-data-dir="$HOME/Library/Application Support/duit-companion"
    exit 0
  fi
done
open "$PAGE"
