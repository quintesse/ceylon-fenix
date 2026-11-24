import ceylon.language { vm = runtime, host = system }

object token {
    shared String label = "linked";
}

shared void run() {
    assert (vm === vm, host === host);
    assert (vm.type == "jvm", vm.name == vm.type);
    assert (vm.string == "runtime [``vm.type`` / ``vm.version``]");
    assert (vm.integerSize == 64, vm.integerAddressableSize == 64);
    assert (vm.minIntegerValue == -9223372036854775808, vm.maxIntegerValue == 9223372036854775807);
    assert (vm.maxArraySize == 2147483639, vm.maxExactIntegralFloat == 9007199254740991);
    assert (vm.maxFloatValue > 1.0, vm.minFloatValue > 0.0, vm.epsilon > 0.0);
    value nanos = host.nanoseconds;
    assert (host.milliseconds > 0, host.nanoseconds - nanos >= 0);
    assert (host.timezoneOffset >= -2147483648, host.timezoneOffset <= 2147483647);
    assert (host.locale != "", host.characterEncoding != "", host.string == "system");
    assert (identityHash(token) == identityHash(token), infinity > vm.maxFloatValue);
    print(token.label);
}
