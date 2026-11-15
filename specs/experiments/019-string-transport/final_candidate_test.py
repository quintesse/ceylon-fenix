"""Disposable inventory regression checks; no compiler/build invocation."""
import subprocess
import tempfile
import unittest
from pathlib import Path
from final_candidate import input_snapshot, staged_snapshot, verify_snapshot


class FreezeTest(unittest.TestCase):
    def test_complete_inventories(self):
        with tempfile.TemporaryDirectory() as scratch:
            root=Path(scratch)
            subprocess.run(['git','init','--quiet',str(root)],check=True)
            subprocess.run(['git','-C',str(root),'config','core.quotePath','true'],check=True)
            (root/'.gitignore').write_text('cli/build/\n')
            source=root/'Control.java';source.write_text('class Control {}')
            jars=root/'cli/build/parser/lib';jars.mkdir(parents=True)
            jar=jars/'control.jar';jar.write_bytes(b'control')
            inputs=input_snapshot(root);staged=staged_snapshot(root)
            verify_snapshot(inputs,input_snapshot(root),'unchanged inputs')
            verify_snapshot(staged,staged_snapshot(root),'unchanged JARs')
            added=root/'Added.java';added.write_text('class Added {}')
            with self.assertRaisesRegex(AssertionError,r"added=\['Added.java'\]"):
                verify_snapshot(inputs,input_snapshot(root),'inputs')
            added.unlink()
            added=jars/'added.jar';added.write_bytes(b'added')
            with self.assertRaisesRegex(AssertionError,r'added=.*added.jar'):
                verify_snapshot(staged,staged_snapshot(root),'JARs')
            added.unlink()
            source.unlink()
            with self.assertRaisesRegex(AssertionError,r"removed=\['Control.java'\]"):
                verify_snapshot(inputs,input_snapshot(root),'inputs')
            source.write_text('class Control { int modified; }')
            with self.assertRaisesRegex(AssertionError,r"modified=\['Control.java'\]"):
                verify_snapshot(inputs,input_snapshot(root),'inputs')
            jar.unlink()
            with self.assertRaisesRegex(AssertionError,r'removed=.*control.jar'):
                verify_snapshot(staged,staged_snapshot(root),'JARs')
            jar.write_bytes(b'modified')
            with self.assertRaisesRegex(AssertionError,r'modified=.*control.jar'):
                verify_snapshot(staged,staged_snapshot(root),'JARs')

    def test_literal_git_paths(self):
        with tempfile.TemporaryDirectory() as scratch:
            root=Path(scratch)
            subprocess.run(['git','init','--quiet',str(root)],check=True)
            subprocess.run(['git','-C',str(root),'config','core.quotePath','true'],check=True)
            (root/'Control.java').write_text('class Control {}')
            before=input_snapshot(root)
            source=root/'Café.java';source.write_text('class Cafe {}')
            with self.assertRaises(AssertionError) as added:
                verify_snapshot(before,input_snapshot(root),'inputs')
            self.assertEqual(str(added.exception),"inputs: added=['Café.java'], removed=[], modified=[]")
            subprocess.run(['git','-C',str(root),'add','--',source.name],check=True)
            before=input_snapshot(root)
            self.assertIn(source.name,before)
            source.write_text('class Cafe { int modified; }')
            with self.assertRaises(AssertionError) as modified:
                verify_snapshot(before,input_snapshot(root),'inputs')
            self.assertEqual(str(modified.exception),"inputs: added=[], removed=[], modified=['Café.java']")


if __name__=='__main__':unittest.main()
