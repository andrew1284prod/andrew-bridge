#!/usr/bin/env python3
"""Minimal xdg-desktop-portal ScreenCast client via libdbus (ctypes, no deps).
Prints JSON: {"ok":true,"node_id": N} on success. Keeps session alive until killed.
"""
import ctypes, ctypes.util, os, sys, json, time, subprocess, re

lib = ctypes.CDLL(ctypes.util.find_library('dbus-1'))

DBusConnection = ctypes.c_void_p
DBusMessage = ctypes.c_void_p
DBusBusType = ctypes.c_int
DBUS_BUS_SESSION = 0
DBUS_TYPE_STRING = ord('s')
DBUS_TYPE_UINT32 = ord('u')
DBUS_TYPE_VARIANT = ord('v')
DBUS_TYPE_DICT_ENTRY = ord('e')
DBUS_TYPE_ARRAY = ord('a')
DBUS_TYPE_OBJECT_PATH = ord('o')
DBUS_TYPE_BOOLEAN = ord('b')

class DBusError(ctypes.Structure):
    _fields_ = [('name', ctypes.c_char_p), ('message', ctypes.c_char_p),
                ('dummy1', ctypes.c_uint), ('dummy2', ctypes.c_uint), ('dummy3', ctypes.c_uint),
                ('dummy4', ctypes.c_uint), ('dummy5', ctypes.c_uint), ('padding', ctypes.c_void_p)]

lib.dbus_error_init.argtypes = [ctypes.POINTER(DBusError)]
lib.dbus_error_free.argtypes = [ctypes.POINTER(DBusError)]
lib.dbus_bus_get.argtypes = [DBusBusType, ctypes.POINTER(DBusError)]
lib.dbus_bus_get.restype = DBusConnection
lib.dbus_bus_get_unique_name.argtypes = [DBusConnection]
lib.dbus_bus_get_unique_name.restype = ctypes.c_char_p
lib.dbus_connection_flush.argtypes = [DBusConnection]
lib.dbus_connection_read_write.argtypes = [DBusConnection, ctypes.c_int]
lib.dbus_connection_read_write.restype = ctypes.c_bool
lib.dbus_connection_pop_message.argtypes = [DBusConnection]
lib.dbus_connection_pop_message.restype = DBusMessage
lib.dbus_message_unref.argtypes = [DBusMessage]
lib.dbus_message_is_signal.argtypes = [DBusMessage, ctypes.c_char_p, ctypes.c_char_p]
lib.dbus_message_is_signal.restype = ctypes.c_bool
lib.dbus_message_get_path.argtypes = [DBusMessage]
lib.dbus_message_get_path.restype = ctypes.c_char_p

class DBusMessageIter(ctypes.Structure):
    _fields_ = [('dummy1', ctypes.c_void_p), ('dummy2', ctypes.c_void_p),
                ('dummy3', ctypes.c_uint32), ('dummy4', ctypes.c_int),
                ('dummy5', ctypes.c_int), ('dummy6', ctypes.c_int),
                ('dummy7', ctypes.c_int), ('dummy8', ctypes.c_int),
                ('dummy9', ctypes.c_int), ('dummy10', ctypes.c_int),
                ('dummy11', ctypes.c_int), ('pad1', ctypes.c_int),
                ('pad2', ctypes.c_void_p), ('pad3', ctypes.c_void_p)]

lib.dbus_message_iter_init.argtypes = [DBusMessage, ctypes.POINTER(DBusMessageIter)]
lib.dbus_message_iter_init.restype = ctypes.c_bool
lib.dbus_message_iter_get_arg_type.argtypes = [ctypes.POINTER(DBusMessageIter)]
lib.dbus_message_iter_get_arg_type.restype = ctypes.c_int
lib.dbus_message_iter_get_basic.argtypes = [ctypes.POINTER(DBusMessageIter), ctypes.c_void_p]
lib.dbus_message_iter_recurse.argtypes = [ctypes.POINTER(DBusMessageIter), ctypes.POINTER(DBusMessageIter)]
lib.dbus_message_iter_next.argtypes = [ctypes.POINTER(DBusMessageIter)]
lib.dbus_message_iter_next.restype = ctypes.c_bool
lib.dbus_message_new_method_call.argtypes = [ctypes.c_char_p, ctypes.c_char_p, ctypes.c_char_p, ctypes.c_char_p]
lib.dbus_message_new_method_call.restype = DBusMessage
lib.dbus_message_iter_init_append.argtypes = [DBusMessage, ctypes.POINTER(DBusMessageIter)]
lib.dbus_message_iter_open_container.argtypes = [ctypes.POINTER(DBusMessageIter), ctypes.c_int, ctypes.c_char_p, ctypes.POINTER(DBusMessageIter)]
lib.dbus_message_iter_open_container.restype = ctypes.c_bool
lib.dbus_message_iter_close_container.argtypes = [ctypes.POINTER(DBusMessageIter), ctypes.POINTER(DBusMessageIter)]
lib.dbus_message_iter_close_container.restype = ctypes.c_bool
lib.dbus_message_iter_append_basic.argtypes = [ctypes.POINTER(DBusMessageIter), ctypes.c_int, ctypes.c_void_p]
lib.dbus_message_iter_append_basic.restype = ctypes.c_bool
lib.dbus_connection_send_with_reply_and_block.argtypes = [DBusConnection, DBusMessage, ctypes.c_int, ctypes.POINTER(DBusError)]
lib.dbus_connection_send_with_reply_and_block.restype = DBusMessage
lib.dbus_bus_add_match.argtypes = [DBusConnection, ctypes.c_char_p, ctypes.POINTER(DBusError)]

def err():
    e = DBusError(); lib.dbus_error_init(ctypes.byref(e)); return e

def check_err(e, where):
    if e.name:
        msg = (e.message or b'').decode('utf-8', errors='replace')
        name = e.name.decode('utf-8', errors='replace')
        lib.dbus_error_free(ctypes.byref(e))
        raise RuntimeError(f'{where}: {name}: {msg}')

def append_basic(it, typ, value):
    if typ in (DBUS_TYPE_STRING, DBUS_TYPE_OBJECT_PATH):
        b = value.encode('utf-8'); p = ctypes.c_char_p(b)
        if not lib.dbus_message_iter_append_basic(ctypes.byref(it), typ, ctypes.byref(p)): raise RuntimeError('append basic str failed')
    elif typ == DBUS_TYPE_UINT32:
        v = ctypes.c_uint32(int(value))
        if not lib.dbus_message_iter_append_basic(ctypes.byref(it), typ, ctypes.byref(v)): raise RuntimeError('append basic u32 failed')
    elif typ == DBUS_TYPE_BOOLEAN:
        v = ctypes.c_uint32(1 if value else 0)
        if not lib.dbus_message_iter_append_basic(ctypes.byref(it), typ, ctypes.byref(v)): raise RuntimeError('append basic bool failed')
    else:
        raise RuntimeError(f'unsupported type {typ}')

def append_dict_entry_sv(parent, key, typ, value):
    entry = DBusMessageIter()
    if not lib.dbus_message_iter_open_container(ctypes.byref(parent), DBUS_TYPE_DICT_ENTRY, None, ctypes.byref(entry)): raise RuntimeError('open dict entry')
    append_basic(entry, DBUS_TYPE_STRING, key)
    var = DBusMessageIter()
    sig = {DBUS_TYPE_STRING:b's', DBUS_TYPE_UINT32:b'u', DBUS_TYPE_BOOLEAN:b'b'}[typ]
    if not lib.dbus_message_iter_open_container(ctypes.byref(entry), DBUS_TYPE_VARIANT, sig, ctypes.byref(var)): raise RuntimeError('open variant')
    append_basic(var, typ, value)
    lib.dbus_message_iter_close_container(ctypes.byref(entry), ctypes.byref(var))
    lib.dbus_message_iter_close_container(ctypes.byref(parent), ctypes.byref(entry))

def parse_variant(it):
    t = lib.dbus_message_iter_get_arg_type(ctypes.byref(it))
    DBUS_TYPE_INT32 = ord('i')
    DBUS_TYPE_STRUCT = ord('r')
    if t == DBUS_TYPE_UINT32:
        v = ctypes.c_uint32(); lib.dbus_message_iter_get_basic(ctypes.byref(it), ctypes.byref(v)); return v.value
    if t == DBUS_TYPE_INT32:
        v = ctypes.c_int32(); lib.dbus_message_iter_get_basic(ctypes.byref(it), ctypes.byref(v)); return v.value
    if t in (DBUS_TYPE_STRING, DBUS_TYPE_OBJECT_PATH):
        v = ctypes.c_char_p(); lib.dbus_message_iter_get_basic(ctypes.byref(it), ctypes.byref(v)); return (v.value or b'').decode()
    if t == DBUS_TYPE_BOOLEAN:
        v = ctypes.c_uint32(); lib.dbus_message_iter_get_basic(ctypes.byref(it), ctypes.byref(v)); return bool(v.value)
    DBUS_TYPE_INT32 = ord('i')
    DBUS_TYPE_STRUCT = ord('r')
    if t == DBUS_TYPE_STRUCT:
        st = DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(it), ctypes.byref(st))
        items=[]
        while True:
            stt = lib.dbus_message_iter_get_arg_type(ctypes.byref(st))
            if stt == 0: break
            items.append(parse_variant(st))
            lib.dbus_message_iter_next(ctypes.byref(st))
        return items
    if t == DBUS_TYPE_ARRAY:
        arr = DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(it), ctypes.byref(arr))
        items=[]
        while True:
            at = lib.dbus_message_iter_get_arg_type(ctypes.byref(arr))
            if at == 0: break
            if at == DBUS_TYPE_DICT_ENTRY:
                ent = DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(arr), ctypes.byref(ent))
                d={}
                while True:
                    et = lib.dbus_message_iter_get_arg_type(ctypes.byref(ent))
                    if et == 0: break
                    if et == DBUS_TYPE_STRING:
                        kp = ctypes.c_char_p(); lib.dbus_message_iter_get_basic(ctypes.byref(ent), ctypes.byref(kp)); k=(kp.value or b'').decode()
                        lib.dbus_message_iter_next(ctypes.byref(ent))
                        if lib.dbus_message_iter_get_arg_type(ctypes.byref(ent)) == DBUS_TYPE_VARIANT:
                            vit = DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(ent), ctypes.byref(vit)); d[k]=parse_variant(vit)
                    lib.dbus_message_iter_next(ctypes.byref(ent))
                items.append(d)
            elif at == DBUS_TYPE_UINT32:
                v=ctypes.c_uint32(); lib.dbus_message_iter_get_basic(ctypes.byref(arr), ctypes.byref(v)); items.append(v.value)
            elif at == DBUS_TYPE_INT32:
                v=ctypes.c_int32(); lib.dbus_message_iter_get_basic(ctypes.byref(arr), ctypes.byref(v)); items.append(v.value)
            elif at == DBUS_TYPE_STRUCT:
                items.append(parse_variant(arr)) # parse_variant will recurse struct
            elif at == DBUS_TYPE_VARIANT:
                vit=DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(arr), ctypes.byref(vit)); items.append(parse_variant(vit))
            else:
                pass
            lib.dbus_message_iter_next(ctypes.byref(arr))
        return items
    return None

def parse_response(msg):
    it = DBusMessageIter()
    if not lib.dbus_message_iter_init(msg, ctypes.byref(it)): return None
    if lib.dbus_message_iter_get_arg_type(ctypes.byref(it)) != DBUS_TYPE_UINT32: return None
    resp = ctypes.c_uint32(); lib.dbus_message_iter_get_basic(ctypes.byref(it), ctypes.byref(resp))
    results={}
    lib.dbus_message_iter_next(ctypes.byref(it))
    if lib.dbus_message_iter_get_arg_type(ctypes.byref(it)) == DBUS_TYPE_ARRAY:
        arr = DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(it), ctypes.byref(arr))
        while lib.dbus_message_iter_get_arg_type(ctypes.byref(arr)) == DBUS_TYPE_DICT_ENTRY:
            ent = DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(arr), ctypes.byref(ent))
            if lib.dbus_message_iter_get_arg_type(ctypes.byref(ent)) == DBUS_TYPE_STRING:
                keyp = ctypes.c_char_p(); lib.dbus_message_iter_get_basic(ctypes.byref(ent), ctypes.byref(keyp)); key=(keyp.value or b'').decode()
                lib.dbus_message_iter_next(ctypes.byref(ent))
                if lib.dbus_message_iter_get_arg_type(ctypes.byref(ent)) == DBUS_TYPE_VARIANT:
                    var = DBusMessageIter(); lib.dbus_message_iter_recurse(ctypes.byref(ent), ctypes.byref(var)); results[key]=parse_variant(var)
            lib.dbus_message_iter_next(ctypes.byref(arr))
    return {'response': resp.value, 'results': results}

def wait_response(conn, request_path, timeout_ms=30000):
    deadline = time.time() + timeout_ms/1000
    # drain queued messages first
    while True:
        msg = lib.dbus_connection_pop_message(conn)
        if not msg: break
        try:
            if lib.dbus_message_is_signal(msg, b'org.freedesktop.portal.Request', b'Response'):
                path = lib.dbus_message_get_path(msg)
                if path:
                    p = path.decode()
                    if p == request_path or request_path.rsplit('/',1)[-1] in p:
                        return parse_response(msg)
                else:
                    return parse_response(msg)
        finally:
            lib.dbus_message_unref(msg)
    while time.time() < deadline:
        lib.dbus_connection_read_write(conn, 200)
        while True:
            msg = lib.dbus_connection_pop_message(conn)
            if not msg: break
            try:
                if lib.dbus_message_is_signal(msg, b'org.freedesktop.portal.Request', b'Response'):
                    path = lib.dbus_message_get_path(msg)
                    if path:
                        p = path.decode()
                        if p == request_path or request_path.rsplit('/',1)[-1] in p:
                            return parse_response(msg)
                    else:
                        return parse_response(msg)
            finally:
                lib.dbus_message_unref(msg)
    raise RuntimeError(f'timeout waiting for response on {request_path}')

def call(conn, path, iface, method, build_fn):
    msg = lib.dbus_message_new_method_call(b'org.freedesktop.portal.Desktop', path.encode(), iface.encode(), method.encode())
    if not msg: raise RuntimeError('new_method_call failed')
    it = DBusMessageIter(); lib.dbus_message_iter_init_append(msg, ctypes.byref(it)); build_fn(it)
    e = err(); reply = lib.dbus_connection_send_with_reply_and_block(conn, msg, 30000, ctypes.byref(e)); lib.dbus_message_unref(msg); check_err(e, method)
    rit = DBusMessageIter(); lib.dbus_message_iter_init(reply, ctypes.byref(rit)); req_path=None
    if lib.dbus_message_iter_get_arg_type(ctypes.byref(rit)) == DBUS_TYPE_OBJECT_PATH:
        p=ctypes.c_char_p(); lib.dbus_message_iter_get_basic(ctypes.byref(rit), ctypes.byref(p)); req_path=(p.value or b'').decode()
    lib.dbus_message_unref(reply); return req_path

def add_match(conn, rule):
    e=err(); lib.dbus_bus_add_match(conn, rule.encode(), ctypes.byref(e)); check_err(e,'add_match')

def wait_response_mon(mon_proc, req_path, timeout_sec=30):
    deadline = time.time() + timeout_sec
    block = ""
    while time.time() < deadline:
        line = mon_proc.stdout.readline() if mon_proc.stdout else ""
        if not line:
            if mon_proc.poll() is not None: break
            time.sleep(0.05); continue
        block += line
        # match response for this request path
        if "member=Response" in block and (req_path in block or req_path.rsplit("/",1)[-1] in block):
            # parse response code
            m = re.search(r"member=Response.*?uint32 (\d+)", block, re.S)
            code = int(m.group(1)) if m else -1
            # collect result block until next signal or timeout-ish
            # give it a moment for rest of payload
            time.sleep(0.1)
            # read any remaining buffered lines
            # (non-blocking not trivial; just return what we have)
            return {"response": code, "raw": block}
        if len(block) > 30000:
            block = block[-10000:]
    return None

def main():
    e = err(); conn = lib.dbus_bus_get(DBUS_BUS_SESSION, ctypes.byref(e)); check_err(e, 'bus_get')
    name = lib.dbus_bus_get_unique_name(conn).decode().lstrip(':').replace('.', '_')
    add_match(conn, "type='signal',interface='org.freedesktop.portal.Request',member='Response'")
    mon = subprocess.Popen(
        ['dbus-monitor', "--session", "type='signal',interface='org.freedesktop.portal.Request',member='Response'"],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True
    )
    token = f'ab{int(time.time()*1000)%1000000}'; session_token = f's{int(time.time()*1000)%1000000}'
    session_handle = f'/org/freedesktop/portal/desktop/session/{name}/{session_token}'

    def b_create(it):
        opts = DBusMessageIter(); lib.dbus_message_iter_open_container(ctypes.byref(it), DBUS_TYPE_ARRAY, b'{sv}', ctypes.byref(opts))
        append_dict_entry_sv(opts, 'handle_token', DBUS_TYPE_STRING, token)
        append_dict_entry_sv(opts, 'session_handle_token', DBUS_TYPE_STRING, session_token)
        lib.dbus_message_iter_close_container(ctypes.byref(it), ctypes.byref(opts))
    req = call(conn, '/org/freedesktop/portal/desktop', 'org.freedesktop.portal.ScreenCast', 'CreateSession', b_create)
    resp = wait_response_mon(mon, req, timeout_sec=15)
    if not resp or resp.get('response') != 0: print(json.dumps({'error':'CreateSession failed','resp':resp})); sys.exit(1)

    def b_select(it):
        append_basic(it, DBUS_TYPE_OBJECT_PATH, session_handle)
        opts = DBusMessageIter(); lib.dbus_message_iter_open_container(ctypes.byref(it), DBUS_TYPE_ARRAY, b'{sv}', ctypes.byref(opts))
        append_dict_entry_sv(opts, 'handle_token', DBUS_TYPE_STRING, token+'2')
        append_dict_entry_sv(opts, 'types', DBUS_TYPE_UINT32, 1)
        append_dict_entry_sv(opts, 'cursor_mode', DBUS_TYPE_UINT32, 2)
        append_dict_entry_sv(opts, 'persist_mode', DBUS_TYPE_UINT32, 2)
        lib.dbus_message_iter_close_container(ctypes.byref(it), ctypes.byref(opts))
    req = call(conn, '/org/freedesktop/portal/desktop', 'org.freedesktop.portal.ScreenCast', 'SelectSources', b_select)
    resp = wait_response_mon(mon, req, timeout_sec=15)
    if not resp or resp.get('response') != 0: print(json.dumps({'error':'SelectSources failed','resp':resp})); sys.exit(1)

    # Start (may show portal dialog)
    def b_start(it):
        append_basic(it, DBUS_TYPE_OBJECT_PATH, session_handle)
        append_basic(it, DBUS_TYPE_STRING, '')
        opts = DBusMessageIter(); lib.dbus_message_iter_open_container(ctypes.byref(it), DBUS_TYPE_ARRAY, b'{sv}', ctypes.byref(opts))
        append_dict_entry_sv(opts, 'handle_token', DBUS_TYPE_STRING, token+'3')
        lib.dbus_message_iter_close_container(ctypes.byref(it), ctypes.byref(opts))
    req = call(conn, '/org/freedesktop/portal/desktop', 'org.freedesktop.portal.ScreenCast', 'Start', b_start)
    node_id = None
    deadline = time.time() + 90
    block = ""
    while time.time() < deadline:
        line = mon.stdout.readline() if mon.stdout else ""
        if not line:
            if mon.poll() is not None: break
            time.sleep(0.05); continue
        block += line
        if "streams" in block and "member=Response" in block:
            m = re.search(r"string \"streams\".*?uint32 (\d+)", block, re.S)
            if m:
                node_id = int(m.group(1))
                break
        if len(block) > 20000:
            block = block[-5000:]
    try: mon.terminate()
    except Exception: pass
    if node_id is None:
        print(json.dumps({'error':'no node_id from portal (cancelled?)','debug_tail':block[-500:]})); sys.exit(1)

    print(json.dumps({'ok': True, 'node_id': int(node_id), 'session_handle': session_handle}))
    sys.stdout.flush()
    while True:
        lib.dbus_connection_read_write(conn, 1000)
        while True:
            msg = lib.dbus_connection_pop_message(conn)
            if not msg: break
            lib.dbus_message_unref(msg)

if __name__ == '__main__':
    main()
