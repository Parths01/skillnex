import re
import sys
from pathlib import Path


SUMMARY = re.compile(
    r"\((\d+)\s+Critical,\s*(\d+)\s+High,\s*\d+\s+Medium,\s*\d+\s+Low,\s*\d+\s+Unknown\)",
    re.IGNORECASE,
)
FINDING = re.compile(
    r"^\|\s*https://osv\.dev/(GHSA-[A-Za-z0-9-]+)\s*\|\s*([0-9]+(?:\.[0-9]+)?)\s*\|",
    re.MULTILINE,
)
APPROVED_ADVISORIES = {
    "GHSA-549f-4rpc-3rw9",
    "GHSA-j9f9-w8pj-32f8",
    "GHSA-pc63-qcmh-9cmg",
}


def severity_for_cvss(score: float) -> str | None:
    if score >= 9:
        return "critical"
    if score >= 7:
        return "high"
    return None


def main() -> int:
    report_path = Path(sys.argv[1])
    scanner_status = int(sys.argv[2])
    report = report_path.read_text(encoding="utf-8")

    if scanner_status not in (0, 1):
        print(f"OSV-Scanner failed with exit code {scanner_status}.", file=sys.stderr)
        return 1

    summary = SUMMARY.search(report)
    if summary is None:
        if scanner_status == 0 and re.search(
            r"^\s*(?:no vulnerabilities(?: found)?|no issues found)\.?\s*$",
            report, re.IGNORECASE | re.MULTILINE,
        ):
            print("OSV-Scanner found no vulnerabilities.")
            return 0
        print("Could not read the OSV-Scanner severity summary; failing closed.", file=sys.stderr)
        return 1

    critical, high = map(int, summary.groups())
    approved = {"critical": 0, "high": 0}
    for advisory_id, cvss in FINDING.findall(report):
        if advisory_id in APPROVED_ADVISORIES:
            severity = severity_for_cvss(float(cvss))
            if severity:
                approved[severity] += 1

    if approved["critical"] > critical or approved["high"] > high:
        print("Approved advisory counts do not match the OSV severity summary; failing closed.", file=sys.stderr)
        return 1

    remaining_critical = critical - approved["critical"]
    remaining_high = high - approved["high"]
    if remaining_critical or remaining_high:
        print(
            f"OSV-Scanner found {remaining_critical} unapproved Critical and "
            f"{remaining_high} unapproved High vulnerabilities.",
            file=sys.stderr,
        )
        return 1

    if any(approved.values()):
        print(
            f"Ignored approved Spring advisories: {approved['critical']} Critical, "
            f"{approved['high']} High."
        )
    print("OSV-Scanner found no unapproved Critical or High vulnerabilities.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
