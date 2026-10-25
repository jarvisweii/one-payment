#!/usr/bin/env bash
set -e

MVN=~/tools/apache-maven-3.10/libexec/bin/mvn
if [ ! -x "$MVN" ]; then
  echo "错误：未找到 Maven：$MVN" >&2
  exit 1
fi

echo "==== [1/3] pay-parent (install -N) ===="
cd pay-parent && "$MVN" -q install -N

echo "==== [2/3] pay-common (install) ===="
cd ../pay-common && "$MVN" -q install

echo "==== [3/3] pay-order-service (package) ===="
cd ../pay-order-service && "$MVN" -q package

echo "==== 构建成功 ===="
