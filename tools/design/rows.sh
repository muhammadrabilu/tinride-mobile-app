#!/bin/bash
# rows.sh "<NN Screen>" <y dp> [lines]: colour edges along row y, design (left) and the last screenshot (right), in dp
source "$(dirname "$0")/env.sh"
paste <("$B/hedges" "$W/ref/$1.png" "$2" 3 0) <("$B/hedges" "$W/cmp/raw.png" "$2" "$PX_PER_DP" "$STATUS_PX") | head -"${3:-40}"
