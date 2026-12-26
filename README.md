# YouTube Video Search App

An Android application built in Java for **Mobile App Development 2 — Assignment 2**. The app searches YouTube videos using the YouTube Data API v3, fetches results asynchronously with `HttpURLConnection`, and displays them in a `RecyclerView` with thumbnail loading via **Glide**.

## Features

- **Search Input**: Search bar (`EditText`) with both a **Search** button and keyboard Enter/Search action support.
- **YouTube Data API v3 Integration**: Queries `https://www.googleapis.com/youtube/v3/search` using `NetworkUtils` (`Uri.Builder` + `HttpURLConnection`) inside `FetchVideos` (`AsyncTask`) off the main thread.
- **RecyclerView Results**: Each item card displays:
  - Video Title
  - Channel Title
  - Publish Date
  - Video Description
  - Video Thumbnail (loaded & cached via Glide)
  - Clicking a video opens it in the YouTube app or browser.
- **Loading Feedback**: Displays a `ProgressBar` while fetching results and hides it once data loads or an error occurs.
- **Error Handling**:
  - Empty query validation
  - Offline / network failure detection with a Retry button
  - No results found state
  - Invalid or missing API key detection
- **Sorting & Filtering (Bonus)**:
  - Sort by **Relevance**, **Upload Date**, **View Count**, or **Rating**
  - Filter by **Upload Date** (Any Time, Last 24 Hours, Last 7 Days, Last 30 Days, Last Year)
  - Filter by **Video Duration** (Any, Short < 4 min, Medium 4–20 min, Long > 20 min)

## Project Structure

- `MainActivity.java` — Handles UI, search input, filter spinners, loading state, and error states.
- `FetchVideos.java` — `AsyncTask` subclass that executes the network request off the main thread, parses JSON (`JSONObject` / `JSONArray`), and updates the UI via `WeakReference`.
- `NetworkUtils.java` — Builds the YouTube API URI with `Uri.Builder` and performs `HttpURLConnection` GET requests.
- `VideoAdapter.java` — `RecyclerView.Adapter` binding video items and loading thumbnails with Glide.
- `VideoItem.java` — Data model class representing a YouTube video result.

## Setup Instructions

1. Clone this repository:
   ```bash
   git clone <your-repo-url>
   ```
2. Open the project in **Android Studio**.
3. Let Gradle sync the dependencies (AndroidX, Material, RecyclerView, CardView, Glide).
4. (Optional) Update `YOUTUBE_API_KEY` in `app/src/main/java/com/example/youtubevideosearch/MainActivity.java` if you want to use your own YouTube Data API v3 key.
5. Run the app on an Android emulator or physical device (Android 7.0 / API 24 or higher) with an active internet connection.
