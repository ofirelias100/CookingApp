package com.OfirLihiNaor.cookingapp;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar; // ייבוא חדש
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class FavoritesFragment extends Fragment {

    private RecyclerView recyclerView;
    private RecipeAdapter recipeAdapter;
    private List<Recipe> favoriteRecipes;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private SwipeRefreshLayout swipeRefreshLayout;
    private TextView emptyFavoritesText;
    private ProgressBar progressBar; // משתנה חדש לסמל הטעינה המרכזי

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_favorites, container, false);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        // קישור כל הרכיבים מה-XML
        recyclerView = view.findViewById(R.id.recycler_view_favorites);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout);
        emptyFavoritesText = view.findViewById(R.id.empty_favorites_text);
        progressBar = view.findViewById(R.id.progress_bar_favorites); // קישור סמל הטעינה

        // הגדרת RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        favoriteRecipes = new ArrayList<>();
        recipeAdapter = new RecipeAdapter(favoriteRecipes);
        recyclerView.setAdapter(recipeAdapter);


        // מה קורה כשמושכים לרענון
        swipeRefreshLayout.setOnRefreshListener(() -> {

            loadFavoriteRecipes(false);
        });

        return view;
    }

    private void loadFavoriteRecipes(boolean showCentralSpinner) {
        if (currentUser == null) {
            Log.w("FavoritesFragment", "User is not logged in");
            checkIfEmpty();
            return;
        }

        // הצג את סמל הטעינה המתאים
        if (showCentralSpinner) {
            progressBar.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE); // הסתר את הרשימה בזמן טעינה ראשונית
        } else {
            // הפעל את אנימציית המשיכה העליונה
            swipeRefreshLayout.setRefreshing(true);
        }

        // Favorites are per-user and stored under: users/{uid}/favorites
        db.collection("users").document(currentUser.getUid())
                .collection("favorites")
                .get()
                .addOnCompleteListener(task -> {
                    // הסתר את כל סמלי הטעינה
                    progressBar.setVisibility(View.GONE);
                    swipeRefreshLayout.setRefreshing(false);

                    if (task.isSuccessful()) {
                        favoriteRecipes.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Recipe recipe = document.toObject(Recipe.class);
                            // Normalize id so it works everywhere (detail screen, adapter, etc.)
                            recipe.setId(document.getId());
                            recipe.setDocumentId(document.getId());
                            recipe.setFavorited(true);
                            favoriteRecipes.add(recipe);
                        }
                        recipeAdapter.notifyDataSetChanged();
                    } else {
                        Log.e("FavoritesFragment", "Error loading favorite recipes", task.getException());
                    }
                    // בדוק אם הרשימה ריקה והצג את המצב הנכון
                    checkIfEmpty();
                });
    }

    private void checkIfEmpty() {
        if (favoriteRecipes.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyFavoritesText.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyFavoritesText.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // בטעינה ראשונית (כשחוזרים למסך), הצג את האנימציה המרכזית
        loadFavoriteRecipes(true);
    }
}
