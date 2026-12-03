#!/bin/sh
set -eu

if [ "$#" -ne 1 ]; then
  echo "usage: scan-lite.sh <path>" >&2
  exit 2
fi

target="$1"
if [ -z "$target" ] || [ ! -e "$target" ]; then
  echo "error: target path does not exist: $target" >&2
  exit 2
fi

found=0

scan_one_file() {
  file="$1"
  awk -v file="$file" '
    /^[[:space:]]*import[[:space:]]+(static[[:space:]]+)?javax\.(persistence|servlet|validation|annotation|transaction\.[A-Za-z]|inject|ws\.rs|mail|jms|xml\.bind|websocket)/ {
      printf "%s:%d: SK036-R01 Replace migratable javax.* import with jakarta.*\n", file, FNR
      hits++
    }
    /^[[:space:]]*import[[:space:]]+(static[[:space:]]+)?javax\.(crypto|sql|naming|net|security\.auth|xml\.crypto|management|imageio|swing|tools|transaction\.xa)/ {
      printf "%s:%d: SK036-R06 JDK javax.* import must NOT be migrated to jakarta.*\n", file, FNR
      hits++
    }
    /(WebSecurityConfigurerAdapter|EnableGlobalMethodSecurity|antMatchers|mvcMatchers|regexMatchers|authorizeRequests)/ {
      if ($0 !~ /^[[:space:]]*(\/\/|\*|\/\*)/) {
        printf "%s:%d: SK036-R02 Replace legacy Spring Security 5 API with SecurityFilterChain / requestMatchers\n", file, FNR
        hits++
      }
    }
    END {
      if (hits > 0) {
        exit 1
      }
    }
  ' "$file" || found=1
}

if [ -f "$target" ]; then
  scan_one_file "$target"
else
  for f in $(find "$target" -type f \( -name "*.java" -o -name "*.kt" \) | sort); do
    scan_one_file "$f"
  done
fi

if [ "$found" -ne 0 ]; then
  exit 1
fi
exit 0
