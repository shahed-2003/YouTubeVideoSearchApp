package com.example.youtubevideosearch;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends AppCompatActivity {

    // YouTube Data API v3 Key provided for Assignment 2
    private static final String YOUTUBE_API_KEY = "AIzaSyAEk7F_bbhTFUWxwJXDn5fzxviwCJYk7EY";

    private EditText etSearchQuery;
    private Button btnSearch;
    private Spinner spSortOrder;
    private Spinner spUploadDate;
    private Spinner spDuration;
    private RecyclerView recyclerViewVideos;
    private ProgressBar progressBar;
    private LinearLayout layoutStatus;
    private TextView tvStatusMessage;
    private Button btnRetry;

    private VideoAdapter videoAdapter;
    private FetchVideos currentTask;
    private boolean spinnersInitialized = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupRecyclerView();
        setupSpinners();
        setupSearchListeners();
    }

    private void initViews() {
        etSearchQuery = findViewById(R.id.etSearchQuery);
        btnSearch = findViewById(R.id.btnSearch);
        spSortOrder = findViewById(R.id.spSortOrder);
        spUploadDate = findViewById(R.id.spUploadDate);
        spDuration = findViewById(R.id.spDuration);
        recyclerViewVideos = findViewById(R.id.recyclerViewVideos);
        progressBar = findViewById(R.id.progressBar);
        layoutStatus = findViewById(R.id.layoutStatus);
        tvStatusMessage = findViewById(R.id.tvStatusMessage);
        btnRetry = findViewById(R.id.btnRetry);
    }

    private void setupRecyclerView() {
        recyclerViewVideos.setLayoutManager(new LinearLayoutManager(this));
        videoAdapter = new VideoAdapter(video -> {
            if (video.getVideoId() != null && !video.getVideoId().isEmpty()) {
                Intent intent = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/watch?v=" + video.getVideoId())
                );
                startActivity(intent);
            }
        });
        recyclerViewVideos.setAdapter(videoAdapter);
    }

    private void setupSpinners() {
        ArrayAdapter<CharSequence> sortAdapter = ArrayAdapter.createFromResource(
                this, R.array.sort_options, android.R.layout.simple_spinner_item);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSortOrder.setAdapter(sortAdapter);

        ArrayAdapter<CharSequence> dateAdapter = ArrayAdapter.createFromResource(
                this, R.array.date_filter_options, android.R.layout.simple_spinner_item);
        dateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spUploadDate.setAdapter(dateAdapter);

        ArrayAdapter<CharSequence> durationAdapter = ArrayAdapter.createFromResource(
                this, R.array.duration_filter_options, android.R.layout.simple_spinner_item);
        durationAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDuration.setAdapter(durationAdapter);

        AdapterView.OnItemSelectedListener filterChangeListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!spinnersInitialized) {
                    return;
                }
                if (!etSearchQuery.getText().toString().trim().isEmpty()) {
                    performSearch();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spSortOrder.setOnItemSelectedListener(filterChangeListener);
        spUploadDate.setOnItemSelectedListener(filterChangeListener);
        spDuration.setOnItemSelectedListener(filterChangeListener);

        spSortOrder.post(() -> spinnersInitialized = true);
    }

    private void setupSearchListeners() {
        btnSearch.setOnClickListener(v -> performSearch());
        btnRetry.setOnClickListener(v -> performSearch());

        etSearchQuery.setOnEditorActionListener((v, actionId, event) -> {
            boolean isSearchAction = actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE;
            boolean isEnterKey = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;

            if (isSearchAction || isEnterKey) {
                performSearch();
                return true;
            }
            return false;
        });
    }

    @SuppressWarnings("deprecation")
    private void performSearch() {
        String query = etSearchQuery.getText().toString().trim();

        // 1. Validate empty input
        if (query.isEmpty()) {
            etSearchQuery.setError(getString(R.string.error_empty_query));
            etSearchQuery.requestFocus();
            Toast.makeText(this, R.string.error_empty_query, Toast.LENGTH_SHORT).show();
            return;
        }

        etSearchQuery.setError(null);
        hideKeyboard();

        // 2. Check internet connectivity before launching AsyncTask
        if (!isNetworkAvailable()) {
            showStatus(getString(R.string.error_no_internet), true);
            return;
        }

        // Cancel any previous in-flight search task
        if (currentTask != null) {
            currentTask.cancel(true);
        }

        // 3. Execute AsyncTask off the main thread
        currentTask = new FetchVideos(
                this,
                query,
                YOUTUBE_API_KEY,
                getSelectedSortOrder(),
                getSelectedPublishedAfterIso(),
                getSelectedDuration()
        );
        currentTask.execute(query);
    }

    public void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            recyclerViewVideos.setVisibility(View.GONE);
            layoutStatus.setVisibility(View.GONE);
            btnSearch.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnSearch.setEnabled(true);
        }
    }

    public void displayResults(List<VideoItem> videos, String query) {
        if (videos == null || videos.isEmpty()) {
            videoAdapter.clearVideos();
            showStatus(getString(R.string.error_no_results, query), false);
        } else {
            layoutStatus.setVisibility(View.GONE);
            recyclerViewVideos.setVisibility(View.VISIBLE);
            videoAdapter.setVideos(videos);
            recyclerViewVideos.scrollToPosition(0);
        }
    }

    public void showError(NetworkUtils.Status status, String message) {
        videoAdapter.clearVideos();
        if (status == NetworkUtils.Status.INVALID_API_KEY) {
            showStatus(getString(R.string.error_invalid_api_key), false);
        } else if (status == NetworkUtils.Status.NETWORK_ERROR) {
            showStatus(getString(R.string.error_network_failed), true);
        } else {
            showStatus(message, true);
        }
    }

    private void showStatus(String message, boolean showRetryButton) {
        recyclerViewVideos.setVisibility(View.GONE);
        layoutStatus.setVisibility(View.VISIBLE);
        tvStatusMessage.setText(message);
        btnRetry.setVisibility(showRetryButton ? View.VISIBLE : View.GONE);
    }

    private String getSelectedSortOrder() {
        switch (spSortOrder.getSelectedItemPosition()) {
            case 1:
                return "date";
            case 2:
                return "viewCount";
            case 3:
                return "rating";
            default:
                return "relevance";
        }
    }

    private String getSelectedPublishedAfterIso() {
        int pos = spUploadDate.getSelectedItemPosition();
        if (pos == 0) {
            return "";
        }
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        switch (pos) {
            case 1:
                calendar.add(Calendar.DAY_OF_YEAR, -1);
                break;
            case 2:
                calendar.add(Calendar.DAY_OF_YEAR, -7);
                break;
            case 3:
                calendar.add(Calendar.DAY_OF_YEAR, -30);
                break;
            case 4:
                calendar.add(Calendar.YEAR, -1);
                break;
            default:
                return "";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(calendar.getTime());
    }

    private String getSelectedDuration() {
        switch (spDuration.getSelectedItemPosition()) {
            case 1:
                return "short";
            case 2:
                return "medium";
            case 3:
                return "long";
            default:
                return "any";
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return capabilities != null && (
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        );
    }

    private void hideKeyboard() {
        View view = getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), InputMethodManager.HIDE_NOT_ALWAYS);
            }
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (currentTask != null) {
            currentTask.cancel(true);
        }
    }
}
