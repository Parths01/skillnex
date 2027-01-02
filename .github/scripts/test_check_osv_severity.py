import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).with_name("check-osv-severity.py")


class CheckOsvSeverityTests(unittest.TestCase):
    def run_check(self, report: str, scanner_status: int = 1) -> subprocess.CompletedProcess[str]:
        with tempfile.TemporaryDirectory() as temp_dir:
            report_path = Path(temp_dir) / "osv-scan.txt"
            report_path.write_text(report, encoding="utf-8")
            return subprocess.run(
                [sys.executable, str(SCRIPT), str(report_path), str(scanner_status)],
                check=False,
                capture_output=True,
                text=True,
            )

    def test_ignores_only_approved_spring_critical_findings(self) -> None:
        report = """Total 2 packages affected by 3 known vulnerabilities (2 Critical, 0 High, 1 Medium, 0 Low, 0 Unknown) from 1 ecosystem.
| https://osv.dev/GHSA-j9f9-w8pj-32f8 | 9.8 | Maven | org.springframework:spring-webmvc | 6.2.19 | 7.0.9 | backend/pom.xml |
| https://osv.dev/GHSA-pc63-qcmh-9cmg | 9.8 | Maven | org.springframework:spring-webmvc | 6.2.19 | 7.0.9 | backend/pom.xml |
| https://osv.dev/GHSA-549f-4rpc-3rw9 | 6.1 | Maven | org.springframework:spring-web | 6.2.19 | 7.0.9 | backend/pom.xml |
"""
        result = self.run_check(report)

        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("Ignored approved Spring advisories: 2 Critical, 0 High.", result.stdout)

    def test_unapproved_critical_finding_still_fails(self) -> None:
        report = """Total 3 packages affected by 4 known vulnerabilities (3 Critical, 0 High, 1 Medium, 0 Low, 0 Unknown) from 1 ecosystem.
| https://osv.dev/GHSA-j9f9-w8pj-32f8 | 9.8 | Maven | org.springframework:spring-webmvc | 6.2.19 | 7.0.9 | backend/pom.xml |
| https://osv.dev/GHSA-pc63-qcmh-9cmg | 9.8 | Maven | org.springframework:spring-webmvc | 6.2.19 | 7.0.9 | backend/pom.xml |
| https://osv.dev/GHSA-unapproved-example | 9.8 | Maven | example:dependency | 1.0.0 | 2.0.0 | pom.xml |
| https://osv.dev/GHSA-549f-4rpc-3rw9 | 6.1 | Maven | org.springframework:spring-web | 6.2.19 | 7.0.9 | backend/pom.xml |
"""
        result = self.run_check(report)

        self.assertEqual(result.returncode, 1)
        self.assertIn("1 unapproved Critical", result.stderr)

    def test_fails_closed_when_approved_rows_do_not_match_summary(self) -> None:
        report = """Total 1 package affected by 2 known vulnerabilities (2 Critical, 0 High, 0 Medium, 0 Low, 0 Unknown) from 1 ecosystem.
| https://osv.dev/GHSA-j9f9-w8pj-32f8 | 9.8 | Maven | org.springframework:spring-webmvc | 6.2.19 | 7.0.9 | backend/pom.xml |
"""
        result = self.run_check(report)

        self.assertEqual(result.returncode, 1)
        self.assertIn("1 unapproved Critical", result.stderr)

    def test_clean_scanner_output_passes(self) -> None:
        result = self.run_check("Scanning dir .\n\nNo issues found\n", scanner_status=0)
        self.assertEqual(result.returncode, 0, result.stderr)

    def test_clean_message_with_failure_status_fails_closed(self) -> None:
        result = self.run_check("No issues found\n", scanner_status=1)
        self.assertEqual(result.returncode, 1)

    def test_scanner_errors_still_fail(self) -> None:
        result = self.run_check("scanner failed", scanner_status=2)

        self.assertEqual(result.returncode, 1)
        self.assertIn("failed with exit code 2", result.stderr)


if __name__ == "__main__":
    unittest.main()
