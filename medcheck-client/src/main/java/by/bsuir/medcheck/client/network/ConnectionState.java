package by.bsuir.medcheck.client.network;

public enum ConnectionState {
    CONNECTED("Подключено"),
    RECONNECTING("Переподключение..."),
    DISCONNECTED("Нет соединения");

    private final String title;

    ConnectionState(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}