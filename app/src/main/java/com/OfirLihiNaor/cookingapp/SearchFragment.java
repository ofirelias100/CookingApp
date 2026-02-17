package com.OfirLihiNaor.cookingapp;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SearchFragment extends Fragment {

    private RecyclerView recyclerView;
    private RecipeAdapter recipeAdapter;
    private List<Recipe> allRecipes;
    private List<Recipe> filteredRecipeList;
    private FirebaseFirestore db;
    private EditText searchBar;
    private ProgressBar progressBar;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_search, container, false);

        db = FirebaseFirestore.getInstance();
        recyclerView = view.findViewById(R.id.recycler_view);
        searchBar = view.findViewById(R.id.search_bar);
        progressBar = view.findViewById(R.id.progress_bar);

        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        allRecipes = new ArrayList<>();
        filteredRecipeList = new ArrayList<>();
        recipeAdapter = new RecipeAdapter(filteredRecipeList);
        recyclerView.setAdapter(recipeAdapter);

        loadRecipes();

        searchBar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filterRecipes(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        return view;
    }

    private void loadRecipes() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("recipes").get().addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                allRecipes.clear();
                for (QueryDocumentSnapshot document : task.getResult()) {
                    Recipe recipe = document.toObject(Recipe.class);
                    recipe.setId(document.getId());
                    allRecipes.add(recipe);
                }
                updateRecipeList(allRecipes);
            }
        });
    }

    private void filterRecipes(String query) {
        String trimmedQuery = query.trim().toLowerCase(Locale.getDefault());

        if (trimmedQuery.isEmpty()) {
            updateRecipeList(allRecipes);
            return;
        }

        ArrayList<Recipe> tempList = new ArrayList<>();
        for (Recipe recipe : allRecipes) {
            if (matchesQuery(recipe, trimmedQuery)) {
                tempList.add(recipe);
            }
        }

        updateRecipeList(tempList);
    }

    private boolean matchesQuery(Recipe recipe, String query) {
        // Search in name
        if (recipe.getName() != null && recipe.getName().toLowerCase(Locale.getDefault()).contains(query)) {
            return true;
        }

        // Search in ingredients
        if (recipe.getIngredients() != null) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.getName() != null && ingredient.getName().toLowerCase(Locale.getDefault()).contains(query)) {
                    return true;
                }
            }
        }

        // Search in other text fields (case-insensitive)
        if (recipe.getCategory() != null && recipe.getCategory().toLowerCase(Locale.getDefault()).contains(query)) {
            return true;
        }
        if (recipe.getType() != null && recipe.getType().toLowerCase(Locale.getDefault()).contains(query)) {
            return true;
        }
        if (recipe.getCookingTools() != null && recipe.getCookingTools().toLowerCase(Locale.getDefault()).contains(query)) {
            return true;
        }

        // Search in difficulty (both English and Hebrew)
        if (recipe.getDifficulty() != null) {
            String difficulty = recipe.getDifficulty().toLowerCase(Locale.getDefault());
            if (difficulty.contains(query)) {
                return true;
            }
            if ((query.equals("קל") && difficulty.equals("easy")) ||
                (query.equals("בינוני") && difficulty.equals("medium")) ||
                (query.equals("קשה") && difficulty.equals("hard"))) {
                return true;
            }
        }

        // Search by preparation time
        if (query.matches("\\d+")) {
            try {
                int time = Integer.parseInt(query);
                if (recipe.getPreparationTime() <= time) {
                    return true;
                }
            } catch (NumberFormatException e) {
                // Ignore
            }
        }

        return false;
    }

    private void updateRecipeList(List<Recipe> recipes) {
        filteredRecipeList.clear();
        filteredRecipeList.addAll(recipes);
        recipeAdapter.notifyDataSetChanged();
    }
}
