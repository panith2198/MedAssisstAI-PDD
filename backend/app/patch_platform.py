import platform
import collections
import sys

# Monkeypatch platform.uname() and platform.machine() to bypass Windows WMI query hang issues
if not hasattr(platform, '_wmi_patched'):
    try:
        # Reconfigure console streams to UTF-8 to prevent UnicodeEncodeError on Windows terminals
        if hasattr(sys.stdout, 'reconfigure'):
            sys.stdout.reconfigure(encoding='utf-8')
        if hasattr(sys.stderr, 'reconfigure'):
            sys.stderr.reconfigure(encoding='utf-8')
            
        UnameResult = collections.namedtuple('uname_result', ['system', 'node', 'release', 'version', 'machine', 'processor'])
        platform.uname = lambda: UnameResult(
            system='Windows',
            node='localhost',
            release='10',
            version='10.0.19045',
            machine='AMD64',
            processor='Intel64 Family 6 Model 158 Stepping 10, GenuineIntel'
        )
        platform.machine = lambda: 'AMD64'
        platform._wmi_patched = True
    except Exception:
        pass
