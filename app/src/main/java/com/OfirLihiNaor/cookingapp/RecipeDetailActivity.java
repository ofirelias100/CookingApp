package com.OfirLihiNaor.cookingapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;

import java.io.File;

public class RecipeDetailActivity extends AppCompatActivity {

    public static final String EXTRA_RECIPE = "recipe";

    private ImageView recipeImage;
    private TextView recipeName, recipeDescription, preparationInstructions, preparationTime, difficulty, recipeType, recipeCategory, calories, cookingTools;
    private LinearLayout ingredientsContainer;
    private FloatingActionButton favoriteFab;
    private ImageButton deleteButton;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private Recipe recipe;
    private boolean isFavorite = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_detail);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        recipeImage = findViewById(R.id.recipe_image);
        recipeName = findViewById(R.id.recipe_name);
        recipeDescription = findViewById(R.id.recipe_description);
        ingredientsContainer = findViewById(R.id.ingredients_container);
        preparationInstructions = findViewById(R.id.preparation_instructions);
        favoriteFab = findViewById(R.id.favorite_fab);
        deleteButton = findViewById(R.id.delete_button);

        preparationTime = findViewById(R.id.preparation_time);
        difficulty = findViewById(R.id.difficulty);
        recipeType = findViewById(R.id.recipe_type);
        recipeCategory = findViewById(R.id.recipe_category);
        calories = findViewById(R.id.calories);
        cookingTools = findViewById(R.id.cooking_tools);


        String recipeJson = getIntent().getStringExtra(EXTRA_RECIPE);
        if (recipeJson != null) {
            recipe = new Gson().fromJson(recipeJson, Recipe.class);
            displayRecipe(recipe);
            checkIfFavorite();

            if (currentUser != null && recipe.getUserId() != null && recipe.getUserId().equals(currentUser.getUid())) {
                deleteButton.setVisibility(View.VISIBLE);
            }
        }

        favoriteFab.setOnClickListener(v -> {
            if (currentUser != null) {
                if (isFavorite) {
                    removeFromFavorites();
                } else {
                    addToFavorites();
                }
            } else {
                Toast.makeText(this, "Please login to add favorites", Toast.LENGTH_SHORT).show();
            }
        });

        deleteButton.setOnClickListener(v -> showDeleteConfirmation());
    }

    private void displayRecipe(Recipe recipe) {
        recipeName.setText(recipe.getName());
        recipeDescription.setText(recipe.getDescription());
        preparationInstructions.setText(recipe.getPreparationInstructions());

        preparationTime.setText("Preparation Time: " + recipe.getPreparationTime() + " minutes");
        difficulty.setText("Difficulty: " + recipe.getDifficulty());
        recipeType.setText("Type: " + recipe.getType());
        recipeCategory.setText("Category: " + recipe.getCategory());
        calories.setText("Calories: " + recipe.getCalories());
        cookingTools.setText("Cooking Tools: " + recipe.getCookingTools());

        if (recipe.getImageUrl() != null && !recipe.getImageUrl().isEmpty()) {
            Glide.with(this)
                    .load(new File(recipe.getImageUrl()))
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(recipeImage);
        }

        ingredientsContainer.removeAllViews();
        if (recipe.getIngredients() != null) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                TextView ingredientView = new TextView(this);
                ingredientView.setText(String.format("• %s: %s", ingredient.getName(), ingredient.getQuantity()));
                ingredientView.setPadding(0, 8, 0, 8);
                ingredientsContainer.addView(ingredientView);
            }
        }
    }

    private void checkIfFavorite() {
        if (currentUser != null && recipe != null && recipe.getId() != null) {
            db.collection("users").document(currentUser.getUid())
                    .collection("favorites").document(recipe.getId())
                    .get().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                    isFavorite = true;
                    favoriteFab.setImageResource(R.drawable.ic_favorite);
                } else {
                    isFavorite = false;
                    favoriteFab.setImageResource(R.drawable.ic_favorite_border);
                }
            });
        }
    }

    private void addToFavorites() {
        if (currentUser != null && recipe != null && recipe.getId() != null) {
            db.collection("users").document(currentUser.getUid())
                    .collection("favorites").document(recipe.getId()).set(recipe)
                    .addOnSuccessListener(aVoid -> {
                        isFavorite = true;
                        favoriteFab.setImageResource(R.drawable.ic_favorite);
                        Snackbar.make(favoriteFab, "Added to favorites", Snackbar.LENGTH_SHORT).show();
                    });
        }
    }

    private void removeFromFavorites() {
        if (currentUser != null && recipe != null && recipe.getId() != null) {
            db.collection("users").document(currentUser.getUid())
                    .collection("favorites").document(recipe.getId()).delete()
                    .addOnSuccessListener(aVoid -> {
                        isFavorite = false;
                        favoriteFab.setImageResource(R.drawable.ic_favorite_border);
                        Snackbar.make(favoriteFab, "Removed from favorites", Snackbar.LENGTH_SHORT).show();
                    });
        }
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Recipe")
                .setMessage("Are you sure?")
                .setPositiveButton("Delete", (dialog, which) -> deleteRecipe())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteRecipe() {
        if (recipe.getId() != null) {
            db.collection("recipes").document(recipe.getId())
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    });
        }
    }
}
