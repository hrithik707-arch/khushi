#!/usr/bin/env bash
# Khushi v2.9.2. Pehle se bane android folder par chalao (Git Bash): ./apply.sh
set -e
[ -d android ] || { echo "android folder nahi mila. Pehle ./setup.sh chalao."; exit 1; }
sed -e '/^npm install/d' -e '/^\[ -d android \]/d' -e '/npx cap open android/d' setup.sh > .apply_tmp.sh
bash .apply_tmp.sh
rm -f .apply_tmp.sh
