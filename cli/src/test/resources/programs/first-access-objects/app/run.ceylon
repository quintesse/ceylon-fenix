import cache { cached }
import store { aliasStore = store }
shared void run() {
    print("start");
    print(cached.text);
    print(cached === aliasStore.read() && aliasStore.label === cached);
}
