package com.OfirLihiNaor.cookingapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MyRecipesFragment extends Fragment {

    private RecyclerView recyclerView;
    private RecipeAdapter recipeAdapter;
    private List<Recipe> myRecipes;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private ProgressBar progressBar;
    private TextView emptyText;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_recipes, container, false);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        recyclerView = view.findViewById(R.id.recycler_view_my_recipes);
        progressBar = view.findViewById(R.id.progress_bar_my_recipes);
        emptyText = view.findViewById(R.id.empty_text_my_recipes);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        myRecipes = new ArrayList<>();
        recipeAdapter = new RecipeAdapter(myRecipes);
        recyclerView.setAdapter(recipeAdapter);

        loadMyRecipes();

        return view;
    }

    private void loadMyRecipes() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("recipes")
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        myRecipes.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Recipe recipe = document.toObject(Recipe.class);
                            recipe.setId(document.getId());
                            recipe.setDocumentId(document.getId());
                            myRecipes.add(recipe);
                        }
                        recipeAdapter.notifyDataSetChanged();
                        
                        if (myRecipes.isEmpty()) {
                            emptyText.setVisibility(View.VISIBLE);
                        } else {
                            emptyText.setVisibility(View.GONE);
                        }
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadMyRecipes();
    }
}
