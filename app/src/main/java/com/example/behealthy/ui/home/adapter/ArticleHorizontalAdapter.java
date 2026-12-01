package com.example.behealthy.ui.home.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.behealthy.R;
import com.example.behealthy.data.model.Article;

/**
 * Adapter untuk menampilkan daftar artikel kesehatan secara horizontal di HomeFragment
 * Menggunakan layout item_artikel_horizontal.xml
 */
public class ArticleHorizontalAdapter extends ListAdapter<Article, ArticleHorizontalAdapter.ViewHolder> {
    public ArticleHorizontalAdapter(@NonNull DiffCallback diffCallback) {
        super(diffCallback);
    }

    public static class DiffCallback extends DiffUtil.ItemCallback<Article> {

        @Override
        public boolean areItemsTheSame(@NonNull Article oldItem, @NonNull Article newItem) {
            // Use URL as unique identifier (or title if no URL)
            return oldItem.getUrl() == newItem.getUrl() || 
                   (oldItem.getUrl() != null && oldItem.getUrl().equals(newItem.getUrl()));
        }

        @Override
        public boolean areContentsTheSame(@NonNull Article oldItem, @NonNull Article newItem) {
            // Contents same if title and source match
            return oldItem.getTitle() == newItem.getTitle() && 
                   oldItem.getSourceName() == newItem.getSourceName();
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_artikel_horizontal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Article article = getItem(position);

        // Judul artikel
        holder.tvTitle.setText(article.getTitle() != null ? article.getTitle() : "Judul tidak tersedia");

        // Sumber berita
        String source = article.getSourceName() != null ? article.getSourceName() : "Sumber tidak diketahui";
        holder.tvSource.setText(source);

        // Gambar artikel (menggunakan Glide)
        String imageUrl = article.getUrlToImage();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .centerCrop()
                    .placeholder(R.drawable.ic_article)          // gambar placeholder
                    .error(R.drawable.ic_article)                // gambar error
                    .into(holder.ivImage);
        } else {
            holder.ivImage.setImageResource(R.drawable.ic_article);
        }

        // Optional: klik item untuk membuka detail artikel (bisa ditambahkan nanti)
        holder.itemView.setOnClickListener(v -> {
            // Contoh: buka link artikel di browser
            // Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(article.getUrl()));
            // holder.itemView.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return super.getItemCount();
    }

    /**
     * ViewHolder untuk setiap item artikel horizontal
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvTitle;
        TextView tvSource;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.iv_image);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvSource = itemView.findViewById(R.id.tv_source);
        }
    }
}