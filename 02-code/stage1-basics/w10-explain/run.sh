#!/usr/bin/env bash
# ============================================================
#  W10 · EXPLAIN · 一键编译 + 运行
#  用法：./run.sh                    -> 跑 ExplainCases
#        ./run.sh ExplainCases       -> 短名，按 class 位置解析（day1..day5）
#        ./run.sh day1.ExplainCases  -> 全名
#
#  依赖：lib/ 只有 1 个 jar —— h2-2.2.224（从 w09 拷）
#    本机 MySQL 8.0 装了但 root 密码未知（1045），
#    本周先在 H2 上把「EXPLAIN 各列对号」跑通，
#    MySQL 栏一律 [待验]，等账号到位再对。
# ============================================================
set -e
cd "$(dirname "$0")"

export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"

mkdir -p out
find src/main/java -name "*.java" > sources.txt

echo "[1/2] javac 编译中..."
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt

TARGET="${1:-ExplainCases}"
shift 2>/dev/null || true
case "$TARGET" in
  *.*) FULL="com.newt.java48.w10.$TARGET" ;;
  *)
    FULL=""
    for d in day1 day2 day3 day4 day5; do
      if [ -f "out/com/newt/java48/w10/$d/$TARGET.class" ]; then
        FULL="com.newt.java48.w10.$d.$TARGET"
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
