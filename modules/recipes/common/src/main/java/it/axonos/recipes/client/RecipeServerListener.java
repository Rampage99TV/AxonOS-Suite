package it.axonos.recipes.client;

 
public interface RecipeServerListener {

     
    void onRecipeJson(String recipeId, String json, String error);

     
    void onServerSync(boolean success, String message);
}
