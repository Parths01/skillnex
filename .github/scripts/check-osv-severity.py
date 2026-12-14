import re
import sys
from pathlib import Path


SUMMARY = re.compile(
    r"\((\d+)\s+Critical,\s*(\d+)\s+High,\s*\d+\s+Medium,\s*\d+\s+Low,\s*\d+\s+Unknown\)",
    re.IGNORECASE,
)


def main() -> int:
    report_path = Path(sys.argv[1])
    scanner_status = int(sys.argv[2])
    report = report_path.read_text(encoding="utf-8")

    if scanner_status not in (0, 1):
        print(f"OSV-Scanner failed with exit code {scanner_status}.", file=sys.stderr)
        return 1

    summary = SUMMARY.search(report)
    if summary is None:
        if scanner_status == 0 and re.search(r"\bno vulnerabilities\b", report, re.IGNORECASE):
            print("OSV-Scanner found no vulnerabilities.")
            return 0
        print("Could not read the OSV-Scanner severity summary; failing closed.", file=sys.stderr)
        return 1

    critical, high = map(int, summary.groups())
    if critical or high:
        print(f"OSV-Scanner found {critical} Critical and {high} High vulnerabilities.", file=sys.stderr)
        return 1

    print("OSV-Scanner found no Critical or High vulnerabilities.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
