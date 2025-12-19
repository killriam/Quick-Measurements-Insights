#!/usr/bin/env sh
# -----------------------------------------------------------------------------
# Gradle start up script for UN*X
# This is a small, robust wrapper that resolves symlinks and handles spaces
# in the path to the wrapper JAR (important for directories like "humidity check").
# -----------------------------------------------------------------------------

# Name of the program
PROGNAME=$(basename "$0")

# Resolve links - $0 may be a symlink
this="$0"
while [ -h "$this" ]; do
  ls=$(ls -ld "$this")
  link=$(expr "$ls" : '.*-> \(.*\)$')
  if expr "$link" : '/.*' >/dev/null; then
    this="$link"
  else
    this=$(dirname "$this")/"$link"
  fi
done

# Get the directory where the script resides
PRGDIR=$(dirname "$this")

# Launch Gradle wrapper JAR. Use exec so the JVM process replaces the shell script.
exec java ${JAVA_OPTS} -jar "$PRGDIR/gradle/wrapper/gradle-wrapper.jar" "$@"
