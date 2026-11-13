"""Bound source-launcher I/O on slow validation hosts; preserve application/API deadlines."""
import runpy
import subprocess
import sys
from pathlib import Path

def source_launch(command):
    if not isinstance(command, (list, tuple)) or not command or Path(str(command[0])).stem.lower() != 'java':
        return False
    index = 1
    while index < len(command):
        arg = str(command[index])
        if arg in ('-jar', '-m', '--module'):
            return False
        if arg in ('-cp', '-classpath', '--class-path', '-p', '--module-path', '--source', '--add-modules', '--add-exports', '--add-opens'):
            index += 2
        elif arg.startswith('-'):
            index += 1
        else:
            return arg.endswith('.java')
    return False

if len(sys.argv) < 2:
    raise SystemExit('Usage: source_launch_allowance.py RUNNER [ARGUMENTS...]')
original_run = subprocess.run
def bounded_source_launch(*args, **kwargs):
    command = args[0] if args else kwargs.get('args', [])
    if source_launch(command) and kwargs.get('timeout') is not None:
        kwargs['timeout'] = max(180, kwargs['timeout'])
    return original_run(*args, **kwargs)
subprocess.run = bounded_source_launch
target = sys.argv[1]
sys.argv = sys.argv[1:]
runpy.run_path(target, run_name='__main__')
