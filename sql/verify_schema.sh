#!/bin/bash
# 冒烟校验：sql/ 下每个 .sql 是一个独立库文件（含 CREATE DATABASE/USE）。
# 对每个文件创建临时库 verify_<文件名>，把内容中的库名整体替换为临时库后灌入，
# 检查建表告警/错误，并抽查 SHOW CREATE TABLE，最后清理临时库。
set -e

MYSQL=/opt/homebrew/opt/mysql@8.0/bin/mysql

# 尝试连接（先 -uroot -proot，再 -uroot 空密码），都失败则说明本机无可用 MySQL 实例
CONN=""
if $MYSQL -uroot -proot -e "SELECT 1" >/dev/null 2>&1; then
  CONN="-uroot -proot"
elif $MYSQL -uroot -e "SELECT 1" >/dev/null 2>&1; then
  CONN="-uroot"
else
  echo "ERROR: 本机无可用 MySQL 实例（-uroot -proot 与 -uroot 连接均失败）"
  exit 1
fi

SQL_DIR="$(cd "$(dirname "$0")" && pwd)"
for f in "$SQL_DIR"/*.sql; do
  b=$(basename "$f" .sql)
  DB="verify_${b}"
  echo "==> 校验 $b -> 临时库 $DB"
  $MYSQL $CONN -e "DROP DATABASE IF EXISTS \`${DB}\`; CREATE DATABASE \`${DB}\` DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;"
  sed -e 's/`pay_order`/`'"${DB}"'/g' -e 's/`pay_merchant`/`'"${DB}"'/g' -e 's/`pay_user`/`'"${DB}"'/g' "$f" | $MYSQL $CONN
  echo "==> SHOW WARNINGS"
  $MYSQL $CONN "$DB" -e "SHOW WARNINGS;"
  echo "==> SHOW CREATE TABLE 抽查"
  for t in $($MYSQL $CONN -N -e "SELECT table_name FROM information_schema.tables WHERE table_schema='${DB}' ORDER BY table_name;"); do
    $MYSQL $CONN "$DB" -e "SHOW CREATE TABLE \`${t}\`\G"
  done
  $MYSQL $CONN -e "DROP DATABASE IF EXISTS \`${DB}\`;"
done

echo "==> 校验通过"
