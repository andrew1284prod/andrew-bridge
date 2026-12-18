#!/bin/sh
exec python3 "$(dirname "$0")/server/pc_server.py" "$@"
