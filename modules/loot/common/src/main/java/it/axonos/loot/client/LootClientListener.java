package it.axonos.loot.client;

 
public interface LootClientListener {

     
    default void onCatalog() {
    }

     
    default void onTableDetail(String tableId) {
    }

     
    default void onResult(String tableId, boolean success, String message) {
    }
}
