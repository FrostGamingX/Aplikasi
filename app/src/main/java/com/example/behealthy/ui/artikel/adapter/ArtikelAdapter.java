package com.example.behealthy.ui.artikel.adapter;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.behealthy.R;
import com.example.behealthy.data.model.Article;

import java.util.ArrayList;
import java.util.List;

public class ArtikelAdapter extends RecyclerView.Adapter<ArtikelAdapter.ViewHolder> {

    private List<Article> articles = new ArrayList<>();
    private OnArticleClickListener clickListener;
    
    public interface OnArticleClickListener {
        void onArticleClick(Article article);
    }
    
    public void setOnArticleClickListener(OnArticleClickListener listener) {
        this.clickListener = listener;
    }

    public void setArticles(List<Article> articles) {
        this.articles = articles != null ? articles : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_artikel, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Article article = articles.get(position);
        holder.tvJudul.setText(article.getTitle());
        holder.tvSumber.setText(article.getSourceName());

        if (article.getUrlToImage() != null && !article.getUrlToImage().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(article.getUrlToImage())
                    .centerCrop()
                    .placeholder(R.drawable.ic_article)
                    .error(R.drawable.ic_article)
                    .fallback(R.drawable.ic_article)
                    .into(holder.ivGambar);
        } else {
            // Set placeholder image if URL is empty
            holder.ivGambar.setImageResource(R.drawable.ic_article);
        }

        // Set click listener to open article URL in browser
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (clickListener != null) {
                    clickListener.onArticleClick(article);
                } else {
                    // Default behavior: open URL in browser
                    String url = article.getUrl();
                    if (url != null && !url.isEmpty()) {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        v.getContext().startActivity(intent);
                    }
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return articles.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivGambar;
        TextView tvJudul, tvSumber;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivGambar = itemView.findViewById(R.id.iv_gambar);
            tvJudul = itemView.findViewById(R.id.tv_judul);
            tvSumber = itemView.findViewById(R.id.tv_sumber);
        }
    }
}
