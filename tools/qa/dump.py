"""Windows x64: monitor only the QA child; keep a small dump on abnormal exit."""
import ctypes as c
import subprocess as sp
import sys
from pathlib import Path
from ctypes.wintypes import DWORD, HANDLE

kernel = c.WinDLL('kernel32', use_last_error=True)
write_dump = c.WinDLL('dbghelp', use_last_error=True).MiniDumpWriteDump
write_dump.argtypes = [HANDLE, DWORD, HANDLE, DWORD, c.c_void_p, c.c_void_p, c.c_void_p]

class Event(c.Structure):
    _fields_ = [('kind', DWORD), ('pid', DWORD), ('tid', DWORD), ('data', c.c_uint64 * 20)]

if c.sizeof(Event) != 176:
    raise RuntimeError('Requires x64 Windows Python')
import msvcrt
out = Path.cwd().parent
with (out/'debug.log').open('w', buffering=1) as log:
    child = sp.Popen(sys.argv[1:], creationflags=2)  # DEBUG_ONLY_THIS_PROCESS
    event = Event()
    initial = True
    dumped = False
    while True:
        if not kernel.WaitForDebugEvent(c.byref(event), DWORD(-1)):
            raise c.WinError(c.get_last_error())
        status = 0x10002  # DBG_CONTINUE
        code = event.data[0] & 0xffffffff
        if event.kind in (3, 6) and event.data[0]:
            kernel.CloseHandle(HANDLE(event.data[0]))
        if event.kind == 1:
            if initial and code == 0x80000003:
                initial = False
            else:
                status = 0x80010001  # let JVM handle its own exceptions
        fatal = event.kind == 1 and not event.data[19] & 0xffffffff
        if fatal or (event.kind == 5 and code and not dumped):
            try:
                print(event.kind, event.tid, hex(code), hex(event.data[2]) if fatal else 'exit', file=log)
                with (out/('exception.dmp' if fatal else 'exit.dmp')).open('wb') as f:
                    # Thread information, virtual memory boundaries and thread environment blocks.
                    dumped = write_dump(int(child._handle), child.pid, msvcrt.get_osfhandle(f.fileno()), 0x1900, None, None, None)
                    if not dumped:
                        raise c.WinError(c.get_last_error())
            except OSError as error:
                try:
                    print('Dump failed:', error, file=sys.stderr, flush=True)
                except OSError:
                    pass  # Even if both outputs fail, release the event and preserve child status.
        if not kernel.ContinueDebugEvent(event.pid, event.tid, DWORD(status)):
            raise c.WinError(c.get_last_error())
        if event.kind == 5:
            break
    kernel.ExitProcess(DWORD(child.wait()))
