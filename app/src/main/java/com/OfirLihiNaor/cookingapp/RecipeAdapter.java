package com.OfirLihiNaor.cookingapp;

import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;

import java.util.List;
import java.util.HashSet;
import java.util.Set;

public class RecipeAdapter extends RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder> {

    private List<Recipe> recipeList;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
    // Cache of recipeIds the current user has favorited
    private final Set<String> favoriteIds = new HashSet<>();

    public RecipeAdapter(List<Recipe> recipeList) {
        this.recipeList = recipeList;
        loadFavoriteIds();
    }

    private void loadFavoriteIds() {
        if (currentUser == null) return;
        db.collection("users").document(currentUser.getUid())
                .collection("favorites")
                .get()
                .addOnSuccessListener(snapshot -> {
                    favoriteIds.clear();
                    snapshot.getDocuments().forEach(d -> favoriteIds.add(d.getId()));
                    notifyDataSetChanged();
                });
    }

    @NonNull
    @Override
    public RecipeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.recipe_list_item, parent, false);
        return new RecipeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecipeViewHolder holder, int position) {
        Recipe recipe = recipeList.get(position);
        holder.recipeName.setText(recipe.getName());
        holder.preparationTime.setText(recipe.getPreparationTime() + " min");

        String difficulty = recipe.getDifficulty();
        if (difficulty != null) {
            switch (difficulty) {
                case "Easy":
                    holder.difficulty.setText("קל");
                    break;
                case "Medium":
                    holder.difficulty.setText("בינוני");
                    break;
                case "Hard":
                    holder.difficulty.setText("קשה");
                    break;
                default:
                    holder.difficulty.setText(difficulty);
                    break;
            }
        }

        if (recipe.getImageUrl() != null && !recipe.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(recipe.getImageUrl())
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(holder.recipeImage);
        } else {
            holder.recipeImage.setImageResource(R.drawable.ic_launcher_background);
        }

        String recipeId = getRecipeId(recipe);
        boolean isFav = recipeId != null && favoriteIds.contains(recipeId);
        recipe.setFavorited(isFav);

        if (isFav) {
            holder.favoriteButton.setImageResource(R.drawable.ic_favorite_filled);
        } else {
            holder.favoriteButton.setImageResource(R.drawable.ic_favorite_border);
        }

        holder.favoriteButton.setOnClickListener(v -> {
            if (currentUser == null) {
                android.widget.Toast.makeText(v.getContext(), "Please login to use favorites", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            String id = getRecipeId(recipe);
            if (id == null || id.isEmpty()) {
                android.util.Log.e("RecipeAdapter", "Missing recipe id - cannot favorite");
                return;
            }

            boolean newFavoriteStatus = !favoriteIds.contains(id);

            // Optimistic UI
            if (newFavoriteStatus) {
                favoriteIds.add(id);
                recipe.setFavorited(true);
                holder.favoriteButton.setImageResource(R.drawable.ic_favorite_filled);

                // Save a copy of the recipe in user's favorites
                db.collection("users").document(currentUser.getUid())
                        .collection("favorites").document(id)
                        .set(recipe)
                        .addOnFailureListener(e -> {
                            // rollback
                            favoriteIds.remove(id);
                            recipe.setFavorited(false);
                            notifyItemChanged(position);
                        });
            } else {
                favoriteIds.remove(id);
                recipe.setFavorited(false);
                holder.favoriteButton.setImageResource(R.drawable.ic_favorite_border);

                db.collection("users").document(currentUser.getUid())
                        .collection("favorites").document(id)
                        .delete()
                        .addOnFailureListener(e -> {
                            // rollback
                            favoriteIds.add(id);
                            recipe.setFavorited(true);
                            notifyItemChanged(position);
                        });
            }
        });


        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), RecipeDetailActivity.class);
            intent.putExtra(RecipeDetailActivity.EXTRA_RECIPE, new Gson().toJson(recipe));
            v.getContext().startActivity(intent);
        });
    }


    private String getRecipeId(Recipe recipe) {
        // Your code currently has both id and documentId; normalize here.
        if (recipe.getId() != null && !recipe.getId().isEmpty()) return recipe.getId();
        if (recipe.getDocumentId() != null && !recipe.getDocumentId().isEmpty()) return recipe.getDocumentId();
        return null;
    }



    @Override
    public int getItemCount() {
        return recipeList.size();
    }

    static class RecipeViewHolder extends RecyclerView.ViewHolder {
        ImageView recipeImage;
        TextView recipeName;
        TextView preparationTime;
        TextView difficulty;
        ImageButton favoriteButton;

        public RecipeViewHolder(@NonNull View itemView) {
            super(itemView);
            recipeImage = itemView.findViewById(R.id.recipe_image);
            recipeName = itemView.findViewById(R.id.recipe_name);
            preparationTime = itemView.findViewById(R.id.preparation_time);
            difficulty = itemView.findViewById(R.id.difficulty);
            favoriteButton = itemView.findViewById(R.id.favorite_button); // וזה גם
        }
    }
}
