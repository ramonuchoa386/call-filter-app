#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(git rev-parse --show-toplevel)"
chmod +x "${REPO_ROOT}/.githooks/pre-push" "${REPO_ROOT}/.githooks/install.sh"
git config core.hooksPath .githooks

echo "Git hooks configurados para usar .githooks/ (core.hooksPath=.githooks)."
