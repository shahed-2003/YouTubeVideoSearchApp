package com.example.youtubevideosearch;

import android.net.Uri;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Utility class for building YouTube API URIs and making HTTP requests using HttpURLConnection.
 */
public class NetworkUtils {

    private static final String LOG_TAG = NetworkUtils.class.getSimpleName();

    // Base URL for YouTube Data API v3 Search endpoint
    private static final String YOUTUBE_BASE_URL = "https://www.googleapis.com/youtube/v3/search?";
    private static final String PART_PARAM = "part";
    private static final String TYPE_PARAM = "type";
    private static final String QUERY_PARAM = "q";
    private static final String MAX_RESULTS_PARAM = "maxResults";
    private static final String KEY_PARAM = "key";
    private static final String ORDER_PARAM = "order";
    private static final String PUBLISHED_AFTER_PARAM = "publishedAfter";
    private static final String VIDEO_DURATION_PARAM = "videoDuration";

    public static final String MAX_RESULTS = "20";

    public enum Status {
        SUCCESS,
        INVALID_API_KEY,
        NETWORK_ERROR,
        API_ERROR
    }

    public static class ApiResult {
        public final Status status;
        public final String jsonResponse;
        public final String errorMessage;

        public ApiResult(Status status, String jsonResponse, String errorMessage) {
            this.status = status;
            this.jsonResponse = jsonResponse;
            this.errorMessage = errorMessage;
        }
    }

    /**
     * Queries the YouTube Data API v3 and returns the raw JSON response wrapped in ApiResult.
     */
    public static ApiResult getVideoInfo(String queryString,
                                         String apiKey,
                                         String sortOrder,
                                         String publishedAfter,
                                         String videoDuration) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return new ApiResult(Status.INVALID_API_KEY, null, "Missing YouTube API key.");
        }

        HttpURLConnection urlConnection = null;
        BufferedReader reader = null;

        try {
            Uri.Builder uriBuilder = Uri.parse(YOUTUBE_BASE_URL).buildUpon()
                    .appendQueryParameter(PART_PARAM, "snippet")
                    .appendQueryParameter(TYPE_PARAM, "video")
                    .appendQueryParameter(QUERY_PARAM, queryString.trim())
                    .appendQueryParameter(MAX_RESULTS_PARAM, MAX_RESULTS)
                    .appendQueryParameter(KEY_PARAM, apiKey.trim());

            if (sortOrder != null && !sortOrder.isEmpty()) {
                uriBuilder.appendQueryParameter(ORDER_PARAM, sortOrder);
            }
            if (publishedAfter != null && !publishedAfter.isEmpty()) {
                uriBuilder.appendQueryParameter(PUBLISHED_AFTER_PARAM, publishedAfter);
            }
            if (videoDuration != null && !videoDuration.isEmpty() && !"any".equals(videoDuration)) {
                uriBuilder.appendQueryParameter(VIDEO_DURATION_PARAM, videoDuration);
            }

            Uri builtURI = uriBuilder.build();
            URL requestURL = new URL(builtURI.toString());

            urlConnection = (HttpURLConnection) requestURL.openConnection();
            urlConnection.setRequestMethod("GET");
            urlConnection.setConnectTimeout(15000);
            urlConnection.setReadTimeout(15000);
            urlConnection.connect();

            int responseCode = urlConnection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                String jsonString = readStream(urlConnection.getInputStream());
                if (jsonString == null || jsonString.isEmpty()) {
                    return new ApiResult(Status.API_ERROR, null, "Empty response from YouTube API.");
                }
                Log.d(LOG_TAG, jsonString);
                return new ApiResult(Status.SUCCESS, jsonString, null);
            } else {
                String errorBody = readStream(urlConnection.getErrorStream());
                return parseHttpError(responseCode, errorBody);
            }
        } catch (IOException e) {
            Log.e(LOG_TAG, "Network error while fetching videos", e);
            return new ApiResult(Status.NETWORK_ERROR, null, "Network error occurred.");
        } finally {
            if (urlConnection != null) {
                urlConnection.disconnect();
            }
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    Log.e(LOG_TAG, "Error closing stream", e);
                }
            }
        }
    }

    private static String readStream(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append("\n");
            }
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private static ApiResult parseHttpError(int responseCode, String errorBody) {
        String apiMessage = "Request failed (HTTP " + responseCode + ").";
        boolean isApiKeyError = false;

        if (errorBody != null && !errorBody.isEmpty()) {
            try {
                JSONObject root = new JSONObject(errorBody);
                JSONObject errorObj = root.optJSONObject("error");
                if (errorObj != null) {
                    String msg = errorObj.optString("message", "");
                    if (!msg.isEmpty()) {
                        apiMessage = msg;
                    }
                    if (msg.toLowerCase().contains("api key")) {
                        isApiKeyError = true;
                    }
                    JSONArray errors = errorObj.optJSONArray("errors");
                    if (errors != null && errors.length() > 0) {
                        String reason = errors.getJSONObject(0).optString("reason", "");
                        if ("keyInvalid".equals(reason) || "forbidden".equals(reason)) {
                            isApiKeyError = true;
                        }
                    }
                }
            } catch (JSONException ignored) {
                // Keep default HTTP message
            }
        }

        Status status = isApiKeyError ? Status.INVALID_API_KEY : Status.API_ERROR;
        return new ApiResult(status, null, apiMessage);
    }
}
