#!/bin/bash
# cols.sh "<NN Screen>" <x dp> [lines]: colour edges down column x, design (left) and the last screenshot (right), in dp
source "$(dirname "$0")/env.sh"
paste <("$B/edges" "$W/ref/$1.png" "$2" 3 0) <("$B/edges" "$W/cmp/raw.png" "$2" "$PX_PER_DP" "$STATUS_PX") | head -"${3:-40}"
