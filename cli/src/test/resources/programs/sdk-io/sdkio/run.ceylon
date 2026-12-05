import ceylon.io { byteConsumerToStringConsumer, stringToByteProducer }
import ceylon.buffer { ByteBuffer }
import ceylon.buffer.charset { utf8 }

shared void run() {
    value buffer = ByteBuffer.ofSize(64);
    value produce = stringToByteProducer(utf8, "IO λ 🙂");
    produce(buffer);
    buffer.flip();
    variable String received = "";
    void accept(String text) { received += text; }
    value consume = byteConsumerToStringConsumer(utf8, accept);
    consume(buffer);
    assert (received == "IO λ 🙂", !buffer.hasAvailable);
    print("io: " + received);
}
