import ceylon.buffer { ByteBuffer }
import ceylon.buffer.charset { utf8 }

shared void run() {
    value text = "Ceylon λ 🙂";
    value bytes = utf8.encode(text);
    assert (utf8.decode(bytes) == text);
    value buffer = ByteBuffer.ofSize(4);
    buffer.put(65.byte);
    buffer.put(66.byte);
    buffer.flip();
    assert (buffer.get() == 65.byte, buffer.get() == 66.byte,
            !buffer.hasAvailable);
    print("buffer: " + utf8.decode(bytes));
}
