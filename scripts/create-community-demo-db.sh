#!/usr/bin/env bash
# The shared OpenGauss server hosts a dedicated community demo database.
set -euo pipefail
export TEST_DB_NAME=jiaxian_community_demo
exec "$(dirname "$0")/create-test-db.sh"
