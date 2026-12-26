package com.example.youtubevideosearch;

import android.os.AsyncTask;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * AsyncTask subclass that fetches YouTube search results on a background thread
 * and updates MainActivity on the UI thread (using WeakReference to prevent memory leaks).
 */
@SuppressWarnings("deprecation")
public class FetchVideos extends AsyncTask<String, Void, NetworkUtils.ApiResult> {

    private final WeakReference<MainActivity> activityRef;
    private final String query;
    private final String apiKey;
    private final String sortOrder;
    private final String publishedAfter;
    private final String videoDuration;

    public FetchVideos(MainActivity activity,
                       String query,
                       String apiKey,
                       String sortOrder,
                       String publishedAfter,
                       String videoDuration) {
        this.activityRef = new WeakReference<>(activity);
        this.query = query;
        this.apiKey = apiKey;
        this.sortOrder = sortOrder;
        this.publishedAfter = publishedAfter;
        this.videoDuration = videoDuration;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
        MainActivity activity = activityRef.get();
        if (activity != null && !activity.isFinishing()) {
            activity.showLoading(true);
        }
    }

    @Override
    protected NetworkUtils.ApiResult doInBackground(String... strings) {
        return NetworkUtils.getVideoInfo(query, apiKey, sortOrder, publishedAfter, videoDuration);
    }

    @Override
    protected void onPostExecute(NetworkUtils.ApiResult result) {
        super.onPostExecute(result);
        MainActivity activity = activityRef.get();
        if (activity == null || activity.isFinishing()) {
            return;
        }

        activity.showLoading(false);

        if (result == null) {
            activity.showError(NetworkUtils.Status.NETWORK_ERROR,
                    activity.getString(R.string.error_network_failed));
            return;
        }

        if (result.status != NetworkUtils.Status.SUCCESS) {
            activity.showError(result.status, result.errorMessage);
            return;
        }

        try {
            List<VideoItem> videos = parseJsonResponse(result.jsonResponse);
            activity.displayResults(videos, query);
        } catch (JSONException e) {
            activity.showError(NetworkUtils.Status.API_ERROR,
                    "Failed to parse YouTube API response.");
        }
    }

    private List<VideoItem> parseJsonResponse(String jsonString) throws JSONException {
        List<VideoItem> videos = new ArrayList<>();
        JSONObject jsonObject = new JSONObject(jsonString);
        JSONArray itemsArray = jsonObject.optJSONArray("items");
        if (itemsArray == null) {
            return videos;
        }

        for (int i = 0; i < itemsArray.length(); i++) {
            JSONObject item = itemsArray.getJSONObject(i);
            JSONObject idObj = item.optJSONObject("id");
            JSONObject snippet = item.optJSONObject("snippet");
            if (snippet == null) {
                continue;
            }

            String videoId = idObj != null ? idObj.optString("videoId", "") : "";
            String title = snippet.optString("title", "Untitled Video");
            String description = snippet.optString("description", "");
            String publishTime = snippet.optString("publishedAt", "");
            String channelTitle = snippet.optString("channelTitle", "Unknown Channel");
            String thumbnailUrl = extractThumbnailUrl(snippet.optJSONObject("thumbnails"));

            videos.add(new VideoItem(
                    videoId,
                    title,
                    description,
                    publishTime,
                    channelTitle,
                    thumbnailUrl
            ));
        }
        return videos;
    }

    private String extractThumbnailUrl(JSONObject thumbnails) {
        if (thumbnails == null) {
            return "";
        }
        String[] sizes = {"high", "medium", "default"};
        for (String size : sizes) {
            JSONObject thumbObj = thumbnails.optJSONObject(size);
            if (thumbObj != null) {
                String url = thumbObj.optString("url", "");
                if (!url.isEmpty()) {
                    return url;
                }
            }
        }
        return "";
    }
}
