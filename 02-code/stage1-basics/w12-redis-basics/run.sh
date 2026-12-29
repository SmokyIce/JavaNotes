#!/usr/bin/env bash
# ============================================================
#  W12 · Redis 基础 · 一键编译 + 运行
#  用法：./run.sh                    -> 跑 RedisTypes
#        ./run.sh RedisTtl          -> 短名，按 class 位置解析（day1..day5）
#        ./run.sh day1.RedisTtl     -> 全名
#
#  依赖：lib/ 6 个 jar（用 E:\apache-maven-3.9.9 拉下来的 Jedis 5.1.0 及依赖）：
#        jedis-5.1.0 / commons-pool2-2.12.0 / json-20231013 / gson-2.10.1 /
#        slf4j-api-1.7.36 / slf4j-nop-1.7.36
#
#  需要 Redis 已启动：实验用自己起的 6380（无密码、不落盘），
#  不碰本机 6379 那个带密码的常驻实例。启动命令见 README。
#  可用 -Dredis.port=xxxx 覆盖端口（java 调用时加 JVM 参数）。
# ============================================================
set -e
cd "$(dirname "$0")"

export PATH="/c/Program Files/Java/jdk-17/bin:$PATH"

mkdir -p out
find src/main/java -name "*.java" > sources.txt

echo "[1/2] javac 编译中..."
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt

TARGET="${1:-RedisTypes}"
shift 2>/dev/null || true
case "$TARGET" in
  *.*) FULL="com.newt.java48.w12.$TARGET" ;;
  *)
    FULL=""
    for d in day1 day2 day3 day4 day5; do
      if [ -f "out/com/newt/java48/w12/$d/$TARGET.class" ]; then
        FULL="com.newt.java48.w12.$d.$TARGET"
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
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp "out;lib/*" "$FULL" "$@"
