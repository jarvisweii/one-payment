#!/usr/bin/env bash
set -e

# 切到 backend/ 目录，保证从任意工作目录执行（如 bash backend/scripts/build-all.sh）均可
cd "$(dirname "$0")/.."

MVN=~/tools/apache-maven-3.10/libexec/bin/mvn
if [ ! -x "$MVN" ]; then
  echo "错误：未找到 Maven：$MVN" >&2
  exit 1
fi

echo "==== [1/5] pay-parent (install -N) ===="
cd pay-parent && "$MVN" -q install -N

echo "==== [2/5] pay-common (install) ===="
cd ../pay-common && "$MVN" -q install

echo "==== [3/5] pay-order-service (package) ===="
cd ../pay-order/pay-order-service && "$MVN" -q package

echo "==== [4/5] pay-merchant-service (package) ===="
cd ../pay-merchant/pay-merchant-service && "$MVN" -q package

echo "==== [5/5] pay-user-service (package) ===="
cd ../pay-user/pay-user-service && "$MVN" -q package

echo "==== 构建成功 ===="
