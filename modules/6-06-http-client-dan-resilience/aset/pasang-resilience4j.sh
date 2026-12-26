#!/bin/sh
# Menambah dependency circuit breaker ke pom.xml di folder ini.
# Versinya tidak dikelola parent Spring Boot, jadi ditulis di sini.
V=2.4.0
grep -q 'resilience4j-circuitbreaker' pom.xml && { echo "sudah terpasang"; exit 0; }
awk -v v="$V" '
  /<dependencies>/ && !done {
    print
    print "\t\t<dependency>"
    print "\t\t\t<groupId>io.github.resilience4j</groupId>"
    print "\t\t\t<artifactId>resilience4j-circuitbreaker</artifactId>"
    print "\t\t\t<version>" v "</version>"
    print "\t\t</dependency>"
    done = 1
    next
  }
  { print }
' pom.xml > pom.xml.new && mv pom.xml.new pom.xml && echo "resilience4j-circuitbreaker $V ditambahkan"
