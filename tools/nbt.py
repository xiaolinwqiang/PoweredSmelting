"""Minimal NBT reader/writer (big-endian, gzip) — enough for structure templates."""
import gzip, struct, io

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT, TAG_LONG = 0, 1, 2, 3, 4
TAG_FLOAT, TAG_DOUBLE, TAG_BYTE_ARRAY, TAG_STRING = 5, 6, 7, 8
TAG_LIST, TAG_COMPOUND, TAG_INT_ARRAY, TAG_LONG_ARRAY = 9, 10, 11, 12


class Tag:
    __slots__ = ("type", "value")

    def __init__(self, t, v):
        self.type = t
        self.value = v

    def __repr__(self):
        return f"Tag({self.type},{self.value!r})"


class ListTag:
    __slots__ = ("type", "items")

    def __init__(self, t, items):
        self.type = t
        self.items = items

    def __repr__(self):
        return f"List({self.type},{self.items!r})"


def _read_payload(buf, t):
    if t == TAG_BYTE:
        return struct.unpack(">b", buf.read(1))[0]
    if t == TAG_SHORT:
        return struct.unpack(">h", buf.read(2))[0]
    if t == TAG_INT:
        return struct.unpack(">i", buf.read(4))[0]
    if t == TAG_LONG:
        return struct.unpack(">q", buf.read(8))[0]
    if t == TAG_FLOAT:
        return struct.unpack(">f", buf.read(4))[0]
    if t == TAG_DOUBLE:
        return struct.unpack(">d", buf.read(8))[0]
    if t == TAG_BYTE_ARRAY:
        n = struct.unpack(">i", buf.read(4))[0]
        return list(buf.read(n))
    if t == TAG_STRING:
        n = struct.unpack(">H", buf.read(2))[0]
        return buf.read(n).decode("utf-8")
    if t == TAG_LIST:
        it = struct.unpack(">b", buf.read(1))[0]
        n = struct.unpack(">i", buf.read(4))[0]
        return ListTag(it, [_read_payload(buf, it) for _ in range(n)])
    if t == TAG_COMPOUND:
        out = {}
        while True:
            ct = struct.unpack(">b", buf.read(1))[0]
            if ct == TAG_END:
                return out
            nlen = struct.unpack(">H", buf.read(2))[0]
            name = buf.read(nlen).decode("utf-8")
            out[name] = Tag(ct, _read_payload(buf, ct))
    if t == TAG_INT_ARRAY:
        n = struct.unpack(">i", buf.read(4))[0]
        return [struct.unpack(">i", buf.read(4))[0] for _ in range(n)]
    if t == TAG_LONG_ARRAY:
        n = struct.unpack(">i", buf.read(4))[0]
        return [struct.unpack(">q", buf.read(8))[0] for _ in range(n)]
    raise ValueError(f"unknown tag type {t}")


def read_bytes(data):
    buf = io.BytesIO(gzip.decompress(data))
    t = struct.unpack(">b", buf.read(1))[0]
    nlen = struct.unpack(">H", buf.read(2))[0]
    name = buf.read(nlen).decode("utf-8")
    return name, Tag(t, _read_payload(buf, t))


def read_file(path):
    with open(path, "rb") as f:
        return read_bytes(f.read())


def _write_payload(buf, t, v):
    if isinstance(v, Tag):
        t, v = v.type, v.value
    if t == TAG_BYTE:
        buf.write(struct.pack(">b", v))
    elif t == TAG_SHORT:
        buf.write(struct.pack(">h", v))
    elif t == TAG_INT:
        buf.write(struct.pack(">i", v))
    elif t == TAG_LONG:
        buf.write(struct.pack(">q", v))
    elif t == TAG_FLOAT:
        buf.write(struct.pack(">f", v))
    elif t == TAG_DOUBLE:
        buf.write(struct.pack(">d", v))
    elif t == TAG_BYTE_ARRAY:
        buf.write(struct.pack(">i", len(v)))
        buf.write(bytes(v))
    elif t == TAG_STRING:
        b = v.encode("utf-8")
        buf.write(struct.pack(">H", len(b)))
        buf.write(b)
    elif t == TAG_LIST:
        buf.write(struct.pack(">b", v.type))
        buf.write(struct.pack(">i", len(v.items)))
        for it in v.items:
            _write_payload(buf, v.type, it)
    elif t == TAG_COMPOUND:
        for k, tag in v.items():
            buf.write(struct.pack(">b", tag.type))
            kb = k.encode("utf-8")
            buf.write(struct.pack(">H", len(kb)))
            buf.write(kb)
            _write_payload(buf, tag.type, tag.value)
        buf.write(b"\x00")
    elif t == TAG_INT_ARRAY:
        buf.write(struct.pack(">i", len(v)))
        for i in v:
            buf.write(struct.pack(">i", i))
    elif t == TAG_LONG_ARRAY:
        buf.write(struct.pack(">i", len(v)))
        for i in v:
            buf.write(struct.pack(">q", i))
    else:
        raise ValueError(f"unknown tag type {t}")


def write_file(path, root_tag):
    buf = io.BytesIO()
    buf.write(struct.pack(">b", root_tag.type))
    buf.write(struct.pack(">H", 0))
    _write_payload(buf, root_tag.type, root_tag.value)
    with gzip.open(path, "wb") as f:
        f.write(buf.getvalue())


# --- convenience helpers for structure templates ---

def C(d):
    """Build a compound tag from a plain dict of Tag."""
    return Tag(TAG_COMPOUND, d)


def S(v):
    return Tag(TAG_STRING, v)


def I(v):
    return Tag(TAG_INT, v)


def B(v):
    """Byte tag. Vanilla getBoolean/getByte only accept TAG_BYTE, not TAG_INT."""
    return Tag(TAG_BYTE, v)


def IA(v):
    return Tag(TAG_INT_ARRAY, v)


def L(t, items):
    return Tag(TAG_LIST, ListTag(t, items))


def get(compound, key, default=None):
    tag = compound.get(key)
    return default if tag is None else tag.value
