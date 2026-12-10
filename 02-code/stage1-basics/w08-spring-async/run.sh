#!/usr/bin/env bash
# ============================================================
#  W08 · Spring 异步 · 一键编译 + 运行
#  用法：./run.sh                     -> 跑 AsyncShapes
#        ./run.sh DefaultExecutor     -> 短名，按 class 位置解析（day1..day5）
#        ./run.sh day1.AsyncShapes    -> 全名
#
#  依赖：lib/ 里 12 个 jar：
#    Spring 5.3.39 八个（core/beans/context/expression/aop/jcl + tx + jdbc）
#    + javax.annotation-api（JDK 11+ 没有 javax.annotation）
#    + aspectjweaver-1.9.7（切点解析）
#    + h2-2.2.224（Day 2 起用）
#    + spring-web-5.3.39（Day 3 起用，RequestContextHolder 在它里面）
# ============================================================
set -e
cd "$(dirname "$0")"

export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"

mkdir -p out
find src/main/java -name "*.java" > sources.txt

echo "[1/2] javac 编译中（lib/* 已上 classpath）..."
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt

TARGET="${1:-AsyncShapes}"
shift 2>/dev/null || true
case "$TARGET" in
  *.*) FULL="com.newt.java48.w08.$TARGET" ;;
  *)
    # 短名：按 class 文件实际存在的位置解析，免得每加一个 dayN 就改一次脚本
    FULL=""
    for d in day1 day2 day3 day4 day5; do
      if [ -f "out/com/newt/java48/w08/$d/$TARGET.class" ]; then
        FULL="com.newt.java48.w08.$d.$TARGET"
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
