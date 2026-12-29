package it.axonos.items.client;


public interface ItemsClientListener {

    void onItemsChanged();

    void onItemsMessage(String message);

    void focus(String item);
}
