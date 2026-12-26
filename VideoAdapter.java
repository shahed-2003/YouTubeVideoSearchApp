package com.example.youtubevideosearch;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.text.HtmlCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * RecyclerView Adapter that binds YouTube VideoItem objects to item_video.xml.
 */
public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    public interface OnVideoClickListener {
        void onVideoClick(VideoItem video);
    }

    private final List<VideoItem> videoList = new ArrayList<>();
    private final OnVideoClickListener clickListener;

    public VideoAdapter(OnVideoClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void setVideos(List<VideoItem> videos) {
        videoList.clear();
        if (videos != null) {
            videoList.addAll(videos);
        }
        notifyDataSetChanged();
    }

    public void clearVideos() {
        videoList.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_video, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        VideoItem item = videoList.get(position);
        Context context = holder.itemView.getContext();

        // Decode HTML entities (e.g. &amp;, &#39;) returned by YouTube API
        holder.tvVideoTitle.setText(decodeHtml(item.getTitle()));
        holder.tvChannelTitle.setText(decodeHtml(item.getChannelTitle()));
        holder.tvPublishTime.setText(formatPublishTime(item.getPublishTime()));

        String desc = item.getDescription();
        if (desc == null || desc.trim().isEmpty()) {
            holder.tvVideoDescription.setText("No description available.");
        } else {
            holder.tvVideoDescription.setText(decodeHtml(desc));
        }

        // Load and cache thumbnail image with Glide
        Glide.with(context)
                .load(item.getThumbnailUrl())
                .placeholder(android.R.color.darker_gray)
                .error(android.R.drawable.ic_menu_report_image)
                .centerCrop()
                .into(holder.ivThumbnail);

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onVideoClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return videoList.size();
    }

    private static String decodeHtml(String text) {
        if (text == null) {
            return "";
        }
        return HtmlCompat.fromHtml(text, HtmlCompat.FROM_HTML_MODE_LEGACY).toString();
    }

    private static String formatPublishTime(String isoTime) {
        if (isoTime == null || isoTime.isEmpty()) {
            return "";
        }
        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        inputFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
        try {
            Date date = inputFormat.parse(isoTime);
            if (date != null) {
                return outputFormat.format(date);
            }
        } catch (ParseException ignored) {
            // Fall back to raw date prefix if format differs
        }
        return isoTime.length() >= 10 ? isoTime.substring(0, 10) : isoTime;
    }

    static class VideoViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivThumbnail;
        final TextView tvVideoTitle;
        final TextView tvChannelTitle;
        final TextView tvPublishTime;
        final TextView tvVideoDescription;

        VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
            tvVideoTitle = itemView.findViewById(R.id.tvVideoTitle);
            tvChannelTitle = itemView.findViewById(R.id.tvChannelTitle);
            tvPublishTime = itemView.findViewById(R.id.tvPublishTime);
            tvVideoDescription = itemView.findViewById(R.id.tvVideoDescription);
        }
    }
}
