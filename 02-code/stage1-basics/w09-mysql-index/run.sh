#!/usr/bin/env bash
# ============================================================
#  W09 · MySQL 索引 · 一键编译 + 运行
#  用法：./run.sh                 -> 跑 IndexCost
#        ./run.sh IndexFail       -> 短名，按 class 位置解析（day1..day5）
#        ./run.sh day1.LeftPrefix -> 全名
#
#  依赖：lib/ 只有 1 个 jar —— h2-2.2.224
#    本机装了 MySQL 8.0（3306 在听），但 root 密码未知，连不上；
#    所以本周先在 H2 上把「逻辑读次数」这一层跑通，
#    结论一律标「H2 上实测」，MySQL 版脚本另存 mysql-verify.sql。
# ============================================================
set -e
cd "$(dirname "$0")"

export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"

mkdir -p out
find src/main/java -name "*.java" > sources.txt

echo "[1/2] javac 编译中..."
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt

TARGET="${1:-IndexCost}"
shift 2>/dev/null || true
case "$TARGET" in
  *.*) FULL="com.newt.java48.w09.$TARGET" ;;
  *)
    FULL=""
    for d in day1 day2 day3 day4 day5; do
      if [ -f "out/com/newt/java48/w09/$d/$TARGET.class" ]; then
        FULL="com.newt.java48.w09.$d.$TARGET"
        break
      fi
    done
    if [ -z "$FULL" ]; then
      echo "找不到 $TARGET（day1..day5 都没有这个 class）" >&2
      exit 1
    fi
    ;;
esac

echo "[2/2] java $FULL $*"
java -Dfile.encoding=UTF-8 -cp "out;lib/*" "$FULL" "$@"
