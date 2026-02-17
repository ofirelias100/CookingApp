package com.OfirLihiNaor.cookingapp;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AddRecipeFragment extends Fragment {

    private ImageView recipeImage;
    private EditText recipeName, recipeDescription, preparationTime, calories, preparationInstructions, cookingTools;
    private LinearLayout ingredientsContainer;
    private Button addIngredientButton, saveRecipeButton;
    private RadioGroup difficultyGroup, typeGroup;
    private Spinner categorySpinner;
    private ProgressBar progressBar;

    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private FirebaseUser currentUser;
    private Uri imageUri;

    private final ActivityResultLauncher<String[]> mGetContent = registerForActivityResult(new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    imageUri = uri;
                    recipeImage.setImageURI(uri);
                }
            });

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_recipe, container, false);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        // (View bindings as before)
        recipeImage = view.findViewById(R.id.recipe_image);
        recipeName = view.findViewById(R.id.recipe_name);
        recipeDescription = view.findViewById(R.id.recipe_description);
        ingredientsContainer = view.findViewById(R.id.ingredients_container);
        addIngredientButton = view.findViewById(R.id.add_ingredient_button);
        preparationTime = view.findViewById(R.id.preparation_time);
        difficultyGroup = view.findViewById(R.id.difficulty_group);
        typeGroup = view.findViewById(R.id.type_group);
        categorySpinner = view.findViewById(R.id.category_spinner);
        calories = view.findViewById(R.id.calories);
        preparationInstructions = view.findViewById(R.id.preparation_instructions);
        cookingTools = view.findViewById(R.id.cooking_tools);
        saveRecipeButton = view.findViewById(R.id.save_recipe_button);
        progressBar = view.findViewById(R.id.progress_bar);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getContext(),
                R.array.recipe_categories, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(adapter);

        recipeImage.setOnClickListener(v -> mGetContent.launch(new String[]{"image/*"}));
        addIngredientButton.setOnClickListener(v -> addIngredientView());
        saveRecipeButton.setOnClickListener(v -> saveRecipe());

        return view;
    }

    private void addIngredientView() {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View ingredientView = inflater.inflate(R.layout.ingredient_item, ingredientsContainer, false);
        ImageButton deleteButton = ingredientView.findViewById(R.id.delete_ingredient_button);
        deleteButton.setOnClickListener(v -> ingredientsContainer.removeView(ingredientView));
        ingredientsContainer.addView(ingredientView);
    }

    private void saveRecipe() {
        String name = recipeName.getText().toString().trim();
        if (name.isEmpty()) {
            recipeName.setError("Recipe name is required");
            return;
        }

        if (currentUser == null) {
            Toast.makeText(getContext(), "You must be logged in to save a recipe", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        saveRecipeButton.setEnabled(false);

        if (imageUri != null) {
            uploadImageAndSaveRecipe(imageUri);
        } else {
            saveRecipeData(null); // Save without an image
        }
    }

    private void uploadImageAndSaveRecipe(Uri uri) {
        StorageReference storageRef = storage.getReference().child("recipe_images/" + UUID.randomUUID().toString());

        storageRef.putFile(uri)
            .addOnSuccessListener(taskSnapshot -> {
                taskSnapshot.getStorage().getDownloadUrl().addOnSuccessListener(downloadUri -> {
                    saveRecipeData(downloadUri.toString());
                }).addOnFailureListener(e -> {
                    stopLoading();
                    Toast.makeText(getContext(), "Failed to get image URL: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            })
            .addOnFailureListener(e -> {
                stopLoading();
                Toast.makeText(getContext(), "Failed to upload image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }

    private void stopLoading() {
        progressBar.setVisibility(View.GONE);
        saveRecipeButton.setEnabled(true);
    }

    private void saveRecipeData(String imageUrl) {
        DocumentReference recipeRef = db.collection("recipes").document();
        String recipeId = recipeRef.getId();

        Recipe recipe = new Recipe();
        recipe.setId(recipeId);
        recipe.setDocumentId(recipeId);
        recipe.setUserId(currentUser.getUid());
        recipe.setName(recipeName.getText().toString().trim());
        recipe.setDescription(recipeDescription.getText().toString().trim());
        recipe.setPreparationTime(parseSafeInt(preparationTime.getText().toString()));
        recipe.setCalories(parseSafeInt(calories.getText().toString()));
        recipe.setPreparationInstructions(preparationInstructions.getText().toString().trim());
        recipe.setCookingTools(cookingTools.getText().toString().trim());

        if (difficultyGroup.getCheckedRadioButtonId() != -1) {
            RadioButton rb = getView().findViewById(difficultyGroup.getCheckedRadioButtonId());
            if (rb != null) recipe.setDifficulty(rb.getText().toString());
        }

        if (typeGroup.getCheckedRadioButtonId() != -1) {
            RadioButton rb = getView().findViewById(typeGroup.getCheckedRadioButtonId());
            if (rb != null) recipe.setType(rb.getText().toString());
        }

        if (categorySpinner.getSelectedItem() != null) {
            recipe.setCategory(categorySpinner.getSelectedItem().toString());
        }

        List<Ingredient> ingredients = new ArrayList<>();
        for (int i = 0; i < ingredientsContainer.getChildCount(); i++) {
            View v = ingredientsContainer.getChildAt(i);
            EditText ingName = v.findViewById(R.id.ingredient_name);
            EditText ingQty = v.findViewById(R.id.ingredient_quantity);
            if (ingName != null && ingQty != null) {
                String n = ingName.getText().toString().trim();
                String q = ingQty.getText().toString().trim();
                if (!n.isEmpty()) {
                    ingredients.add(new Ingredient(n, q));
                }
            }
        }
        recipe.setIngredients(ingredients);
        recipe.setImageUrl(imageUrl); // This is now a URL or null

        recipeRef.set(recipe)
                .addOnSuccessListener(ref -> {
                    stopLoading();
                    Toast.makeText(getContext(), "Recipe saved successfully!", Toast.LENGTH_LONG).show();
                    clearForm();
                })
                .addOnFailureListener(e -> {
                    stopLoading();
                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private int parseSafeInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void clearForm() {
        recipeName.setText("");
        recipeDescription.setText("");
        preparationTime.setText("");
        calories.setText("");
        preparationInstructions.setText("");
        cookingTools.setText("");
        recipeImage.setImageResource(android.R.drawable.ic_menu_camera);
        imageUri = null;
        ingredientsContainer.removeAllViews();
        difficultyGroup.clearCheck();
        typeGroup.clearCheck();
        categorySpinner.setSelection(0);
    }
}
