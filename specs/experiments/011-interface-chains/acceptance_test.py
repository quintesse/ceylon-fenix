"""Coordinator guards; no Gradle or compiler subprocesses are launched."""
import importlib.util
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import xml.etree.ElementTree as ET

spec = importlib.util.spec_from_file_location('m11_acceptance', Path(__file__).with_name('acceptance.py'))
acceptance = importlib.util.module_from_spec(spec)
spec.loader.exec_module(acceptance)

class AcceptanceGuards(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.ids = acceptance.expected_case_ids()

    def xml(self, name, ids, marker=None):
        root = ET.Element('testsuite')
        for case in ids:
            child = ET.SubElement(root, 'testcase', name=case)
            if marker: ET.SubElement(child, marker)
        path = self.root / name
        ET.ElementTree(root).write(path)
        return path

    def test_exact_disjoint_partition_and_union(self):
        paths = [self.xml(str(i)+'.xml', self.ids[i::2]) for i in range(2)]
        self.assertEqual(280, len(acceptance.require_complete_matrix(paths)))
        for i, path in enumerate(paths): acceptance.require_complete_matrix(path, self.ids[i::2])
        with self.assertRaises(SystemExit): acceptance.require_complete_matrix(paths[0], self.ids[1::2])

    def test_focused_java_selection_is_known_subset_with_correct_assignment(self):
        paths = [self.xml(str(i)+'.xml', self.ids[i:i+2:2]) for i in range(2)]
        self.assertEqual(2, len(acceptance.require_assigned_matrix(paths, 2, focused=True)))
        with self.assertRaises(SystemExit): acceptance.require_assigned_matrix(paths, 2)
        with self.assertRaises(SystemExit): acceptance.require_assigned_matrix(list(reversed(paths)), 2, focused=True)
        with self.assertRaises(SystemExit): acceptance.require_assigned_matrix([self.xml('unknown.xml', ['unknown'])], 1, focused=True)

    def test_partial_duplicate_wrong_id_and_zero_selection_reject(self):
        for ids in (self.ids[:-1], self.ids[:-1]+[self.ids[0]], self.ids[:-1]+['unknown/v0/order0'], []):
            with self.assertRaises(SystemExit): acceptance.require_complete_matrix(self.xml('invalid.xml', ids))
        with self.assertRaises(SystemExit): acceptance.require_complete_matrix(self.xml('empty.xml', []), [])

    def test_failed_errored_and_skipped_cases_reject(self):
        for marker in ('failure', 'error', 'skipped'):
            with self.assertRaises(SystemExit): acceptance.require_complete_matrix(self.xml(marker+'.xml', self.ids, marker))

    def test_shards_require_distinct_worker_processes(self):
        paths = [self.xml(str(i)+'.xml', self.ids[i::2]) for i in range(2)]
        def output(path, pid, shard):
            tree = ET.parse(path)
            old = tree.getroot().find('system-out')
            if old is not None: tree.getroot().remove(old)
            ET.SubElement(tree.getroot(), 'system-out').text = f'M11 worker pid={pid} shard={shard} cpu_ms=1 peak_heap_pool_bytes=2'
            tree.write(path)
        output(paths[0], 100, 0); output(paths[1], 200, 1)
        self.assertEqual(2, len(acceptance.require_isolated_workers(paths, 2)))
        output(paths[1], 100, 1)
        with self.assertRaises(SystemExit): acceptance.require_isolated_workers(paths, 2)
        output(paths[1], 200, 0)
        with self.assertRaises(SystemExit): acceptance.require_isolated_workers(paths, 2)

    def test_child_failure_stops_before_reports_or_external_phase(self):
        with patch.object(sys, 'argv', ['acceptance.py', '--jdk', str(self.root)]), patch.object(acceptance.Path, 'cwd', return_value=self.root), patch.object(acceptance.subprocess, 'run') as child:
            child.return_value.returncode = 17
            with self.assertRaisesRegex(SystemExit, 'Failed junit'): acceptance.main()
            self.assertEqual(1, child.call_count)

    def test_partial_run_cannot_claim_acceptance(self):
        with patch.object(sys, 'argv', ['acceptance.py', '--jdk', str(self.root), '--case', 'anything']):
            with self.assertRaises(SystemExit): acceptance.main()

    def test_regex_metacharacters_are_file_contents_not_batch_arguments(self):
        selection = '^(block-getter|semantic-wrong-type)/[01]$&<literal>'
        with patch.object(sys, 'argv', ['acceptance.py', '--jdk', str(self.root), '--matrix-only', '--case', selection]), patch.object(acceptance.Path, 'cwd', return_value=self.root), patch.object(acceptance.subprocess, 'run') as child:
            child.return_value.returncode = 17
            with self.assertRaisesRegex(SystemExit, 'Failed junit'): acceptance.main()
            command = child.call_args.args[0]
            self.assertFalse(any(selection in arg for arg in command))
            argument = next(arg for arg in command if arg.startswith('-PfenixM11CaseFile='))
            self.assertEqual(selection, Path(argument.split('=', 1)[1]).read_text())

if __name__ == '__main__': unittest.main()
