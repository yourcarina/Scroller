package com.android.scroller;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.documentfile.provider.DocumentFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "douyin";
    private static final int REQUEST_DIRECTORY_PICKER = 101;
    private static final String PREFS_NAME = "VideoPathPrefs";
    private static final String KEY_VIDEO_PATH = "selected_video_path";
    private static final String KEY_DISPLAY_NAME = "selected_display_name";
    
    private RecyclerView mRecyclerView;
    private VideoAdapter mAdapter;
    private ViewPagerLayoutManager viewPagerLayoutManager;
    private int mCurrentPosition = -1;
    private List<Uri> mVideoUris = new ArrayList<>();
    private TextView mEmptyView;
    private Button mSelectPathButton;
    private TextView mProgressText;
    private int mProgressCounter = 0;
    private Handler mProgressHandler = new Handler();
    private Uri mCurrentTreeUri;
    
    
    private SeekBar mSeekBar;
    private Handler mSeekHandler = new Handler(Looper.getMainLooper());
    private Runnable mSeekRunnable;
    private boolean mIsSeeking = false;
    
    
    private TextView mTimeHintText;
    private Handler mHideTimeHintHandler = new Handler();
    private Runnable mHideTimeHintRunnable;
    
    
    private View mStateHintContainer;
    private TextView mStateHintText;
    private Handler mStateHintHandler = new Handler();
    private Runnable mHideStateHintRunnable;
    
    
    private View mVideoTitleContainer;
    private TextView mVideoTitleText;
    
    
    private boolean isRepeatAdvanceEnabled = false;
    private boolean isImmersiveMode = false;
    private View mBottomBar;
    private View mSeekBarContainer;
    
    
    private float[] playbackSpeeds = {0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f};
    private int currentSpeedIndex = 1;
    private float currentPlaybackSpeed = 1.0f;
    
    
    private ImageView mBtnToggleRepeatAdvance;
    private ImageView mBtnToggleStandardImmersive;
    private ImageView mBtnCyclePlaybackSpeed;
    
    
    public interface OnVideoLongClickListener {
        void onVideoLongClicked();
    }
    private OnVideoLongClickListener mLongClickListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        mEmptyView = findViewById(R.id.empty_view);
        mSelectPathButton = findViewById(R.id.select_path_button);
        mRecyclerView = findViewById(R.id.recycler);
        mProgressText = findViewById(R.id.progress_text);
        mSeekBar = findViewById(R.id.seek_bar);
        mTimeHintText = findViewById(R.id.time_hint_text);
        mStateHintContainer = findViewById(R.id.state_hint_container);
        mStateHintText = findViewById(R.id.state_hint_text);
        mBottomBar = findViewById(R.id.bottom);
        mSeekBarContainer = findViewById(R.id.seek_bar_container);
        
        
        mVideoTitleContainer = findViewById(R.id.video_title_container);
        mVideoTitleText = mVideoTitleContainer.findViewById(R.id.video_title_text);
        
        
        mVideoTitleContainer.setVisibility(View.GONE);
        
        
        mBtnToggleRepeatAdvance = findViewById(R.id.btn_toggle_repeat_advance);
        mBtnToggleStandardImmersive = findViewById(R.id.btn_toggle_standard_immersive);
        mBtnCyclePlaybackSpeed = findViewById(R.id.btn_cycle_playback_speed);
        
        
        mBtnToggleRepeatAdvance.setOnClickListener(v -> toggleRepeatAdvance());
        mBtnToggleStandardImmersive.setOnClickListener(v -> toggleImmersiveMode());
        mBtnCyclePlaybackSpeed.setOnClickListener(v -> cyclePlaybackSpeed());
        
        
        setupSeekBar();
        
        
        loadVideoPath();
        
        mSelectPathButton.setOnClickListener(v -> openDirectoryPicker());
        
        
        updateRepeatAdvanceButtonIcon();
        updateImmersiveModeButtonIcon();
        updatePlaybackSpeedButtonIcon();
        
        
        mLongClickListener = this::exitImmersiveMode;
    }
    
    
    private void exitImmersiveMode() {
        if (isImmersiveMode) {
            toggleImmersiveMode();
        }
    }
    
    
    private void updateRepeatAdvanceButtonIcon() {
        int resId = isRepeatAdvanceEnabled ? 
            R.drawable.btn_ic_autoslide :
            R.drawable.btn_ic_alwaysonplaying;
        mBtnToggleRepeatAdvance.setImageResource(resId);
    }
    
    
    private void updateImmersiveModeButtonIcon() {
        int resId = isImmersiveMode ? 
            R.drawable.btn_ic_fullscreen :  
            R.drawable.btn_ic_normalscreen; 
        mBtnToggleStandardImmersive.setImageResource(resId);
    }
    
    
    private void updatePlaybackSpeedButtonIcon() {
        int resId;
        float speed = playbackSpeeds[currentSpeedIndex];
        
        
        if (speed == 0.5f) {
            resId = R.drawable.btn_ic_speedmode_0_5;
        } else if (speed == 1.0f) {
            resId = R.drawable.btn_ic_speedmode_1_0;
        } else if (speed == 1.5f) {
            resId = R.drawable.btn_ic_speedmode_1_5;
        } else if (speed == 2.0f) {
            resId = R.drawable.btn_ic_speedmode_2_0;
        } else if (speed == 2.5f) {
            resId = R.drawable.btn_ic_speedmode_2_5;
        } else if (speed == 3.0f) {
            resId = R.drawable.btn_ic_speedmode_3_0;
        } else {
            resId = R.drawable.btn_ic_speedmode_1_0; 
        }
        
        mBtnCyclePlaybackSpeed.setImageResource(resId);
    }
    
    
    private void toggleRepeatAdvance() {
        isRepeatAdvanceEnabled = !isRepeatAdvanceEnabled;
        
        if (isRepeatAdvanceEnabled) {
            showStateHint("自动播放");
            setOnCompletionListenerForCurrentVideo();
            setLoopingForCurrentVideo(false);
        } else {
            showStateHint("循环播放");
            removeOnCompletionListenerForCurrentVideo();
            setLoopingForCurrentVideo(true);
        }
        
        
        updateRepeatAdvanceButtonIcon();
    }
    
    
    private void setLoopingForCurrentVideo(boolean looping) {
        if (mCurrentPosition != -1) {
            VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
                mRecyclerView.findViewHolderForAdapterPosition(mCurrentPosition);
            
            if (viewHolder != null && viewHolder.mediaPlayer != null) {
                try {
                    viewHolder.mediaPlayer.setLooping(looping);
                } catch (Exception e) {
                    Log.e(TAG, "设置循环状态失败: " + e.getMessage());
                }
            }
        }
    }
    
    
    private void setOnCompletionListenerForCurrentVideo() {
        if (mCurrentPosition != -1) {
            VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
                mRecyclerView.findViewHolderForAdapterPosition(mCurrentPosition);
            
            if (viewHolder != null && viewHolder.videoView != null) {
                viewHolder.videoView.setOnCompletionListener(mp -> {
                    if (isRepeatAdvanceEnabled) {
                        autoPlayNext();
                    }
                });
            }
        }
    }
    
    
    private void removeOnCompletionListenerForCurrentVideo() {
        if (mCurrentPosition != -1) {
            VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
                mRecyclerView.findViewHolderForAdapterPosition(mCurrentPosition);
            
            if (viewHolder != null && viewHolder.videoView != null) {
                viewHolder.videoView.setOnCompletionListener(null);
            }
        }
    }
    
    
    private void autoPlayNext() {
        if (mVideoUris.isEmpty()) {
            return;
        }
        
        int nextPosition = (mCurrentPosition + 1) % Integer.MAX_VALUE;
        mRecyclerView.smoothScrollToPosition(nextPosition);
    }
    
    
    private void toggleImmersiveMode() {
        isImmersiveMode = !isImmersiveMode;
        
        if (isImmersiveMode) {
            showStateHint("沉浸模式");
            hideSystemUI();
            mBottomBar.setVisibility(View.GONE);
            mSeekBarContainer.setVisibility(View.GONE);
            mVideoTitleContainer.setVisibility(View.GONE); 
        } else {
            showStateHint("标准模式");
            showSystemUI();
            mBottomBar.setVisibility(View.VISIBLE);
            mSeekBarContainer.setVisibility(View.VISIBLE);
            
            
            updateVideoTitle(mCurrentPosition);
        }
        
        
        updateImmersiveModeButtonIcon();
    }
    
    private void hideSystemUI() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_FULLSCREEN);
    }
    
    private void showSystemUI() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }
    
    
    private void cyclePlaybackSpeed() {
        currentSpeedIndex = (currentSpeedIndex + 1) % playbackSpeeds.length;
        currentPlaybackSpeed = playbackSpeeds[currentSpeedIndex];
        
        applyPlaybackSpeed();
        
        String speedText = String.format(Locale.getDefault(), "x%.1f", currentPlaybackSpeed);
        showStateHint(speedText);
        
        
        updatePlaybackSpeedButtonIcon();
    }
    
    private void applyPlaybackSpeed() {
        if (mCurrentPosition != -1) {
            VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
                mRecyclerView.findViewHolderForAdapterPosition(mCurrentPosition);
            
            if (viewHolder != null && viewHolder.mediaPlayer != null) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        PlaybackParams params = new PlaybackParams();
                        params.setSpeed(currentPlaybackSpeed);
                        viewHolder.mediaPlayer.setPlaybackParams(params);
                    } else {
                        Log.w(TAG, "倍速播放需要Android 6.0及以上版本");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "设置播放速度失败: " + e.getMessage());
                }
            }
        }
    }
    
    
    private void showStateHint(String text) {
        mStateHintText.setText(text);
        mStateHintContainer.setVisibility(View.VISIBLE);
        
        mStateHintHandler.removeCallbacks(mHideStateHintRunnable);
        
        mHideStateHintRunnable = () -> mStateHintContainer.setVisibility(View.GONE);
        mStateHintHandler.postDelayed(mHideStateHintRunnable, 1000);
    }
    
    private void setupSeekBar() {
        mSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mCurrentPosition != -1) {
                    VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
                    mRecyclerView.findViewHolderForAdapterPosition(mCurrentPosition);
                    
                    if (viewHolder != null && viewHolder.videoView != null) {
                        try {
                            int duration = viewHolder.videoView.getDuration();
                            int seekPosition = (int) (duration * (progress / 100f));
                            viewHolder.videoView.seekTo(seekPosition);
                            
                            updateTimeHintText(seekPosition, duration);
                            
                        } catch (Exception e) {
                            Log.e(TAG, "进度条跳转错误: " + e.getMessage());
                        }
                    }
                }
            }
            
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                mIsSeeking = true;
                mTimeHintText.setVisibility(View.VISIBLE);
                mHideTimeHintHandler.removeCallbacks(mHideTimeHintRunnable);
                
                
                if (!isImmersiveMode) {
                    mVideoTitleContainer.setVisibility(View.GONE);
                }
            }
            
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                mIsSeeking = false;
                scheduleHideTimeHint();
            }
        });
    }
    
    
    private void updateTimeHintText(int currentPosition, int totalDuration) {
        String currentTime = formatTime(currentPosition);
        String totalTime = formatTime(totalDuration);
        
        String fullText = currentTime + " / " + totalTime;
        SpannableString spannable = new SpannableString(fullText);
        int start = currentTime.length() + 1;
        int end = fullText.length();
        
        spannable.setSpan(
            new ForegroundColorSpan(Color.argb(180, 255, 255, 255)),
            start, 
            end, 
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        
        mTimeHintText.setText(spannable);
    }
    
    
    private String formatTime(int millis) {
        int seconds = millis / 1000;
        int minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }
    
    
    private void scheduleHideTimeHint() {
        mHideTimeHintHandler.removeCallbacks(mHideTimeHintRunnable);
        
        mHideTimeHintRunnable = new Runnable() {
            @Override
            public void run() {
                mTimeHintText.setVisibility(View.GONE);
                
                
                if (!isImmersiveMode) {
                    mVideoTitleContainer.setVisibility(View.VISIBLE);
                }
            }
        };
        mHideTimeHintHandler.postDelayed(mHideTimeHintRunnable, 1000);
    }
    
    private void loadVideoPath() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedUriString = prefs.getString(KEY_VIDEO_PATH, null);
        String savedDisplayName = prefs.getString(KEY_DISPLAY_NAME, null);
        
        if (savedDisplayName != null && !savedDisplayName.isEmpty()) {
            mSelectPathButton.setText("已选择: " + savedDisplayName);
        }
        
        if (savedUriString != null) {
            mCurrentTreeUri = Uri.parse(savedUriString);
            
            if (hasPersistedUriPermission(mCurrentTreeUri)) {
                scanVideosFromPath(savedUriString);
            } else {
                handlePermissionLost();
            }
        } else {
            showEmptyState("请选择视频文件夹");
        }
    }
    
    
    private boolean hasPersistedUriPermission(Uri uri) {
        if (uri == null) return false;
        
        List<UriPermission> permissions = getContentResolver().getPersistedUriPermissions();
        for (UriPermission permission : permissions) {
            if (permission.getUri().equals(uri) &&
            permission.isReadPermission()) {
                return true;
            }
        }
        return false;
    }
    
    
    private void handlePermissionLost() {
        clearSavedPath();
        showEmptyState("访问权限已丢失，请重新选择");
        mSelectPathButton.setText("选择视频文件夹");
        mVideoUris.clear();
        if (mAdapter != null) {
            mAdapter.notifyDataSetChanged();
        }
    }
    
    private void clearSavedPath() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
            .remove(KEY_VIDEO_PATH)
            .remove(KEY_DISPLAY_NAME)
            .apply();
        mCurrentTreeUri = null;
    }
    
    private void openDirectoryPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION |
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_DIRECTORY_PICKER);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_DIRECTORY_PICKER && resultCode == RESULT_OK && data != null) {
            Uri treeUri = data.getData();
        if (treeUri != null) {
            final int takeFlags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
            
            try {
                getContentResolver().takePersistableUriPermission(treeUri, takeFlags);
                mCurrentTreeUri = treeUri;
                String displayName = getLastPathSegment(treeUri);
                saveVideoPath(treeUri.toString(), displayName);
                mSelectPathButton.setText("已选择: " + displayName);
                scanVideosFromPath(treeUri.toString());
            } catch (SecurityException e) {
                Log.e(TAG, "获取持久化权限失败", e);
                showEmptyState("权限获取失败: " + e.getMessage());
            }
        }
    }
}
    
    private String getLastPathSegment(Uri uri) {
        String path = uri.getLastPathSegment();
        if (path != null && path.contains(":")) {
            return path.substring(path.lastIndexOf(":") + 1);
        }
        return "视频文件夹";
    }
    
    private void saveVideoPath(String path, String displayName) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
            .putString(KEY_VIDEO_PATH, path)
            .putString(KEY_DISPLAY_NAME, displayName)
            .apply();
    }
    
    private void scanVideosFromPath(String pathUri) {
        mVideoUris.clear();
        showLoading(true);
        mEmptyView.setVisibility(View.GONE);
        mRecyclerView.setVisibility(View.GONE);
        
        new Thread(() -> {
            Uri treeUri = Uri.parse(pathUri);
            
            if (!hasPersistedUriPermission(treeUri)) {
                runOnUiThread(() -> {
                    showLoading(false);
                    handlePermissionLost();
                });
                return;
            }
            
            try {
                DocumentFile treeDir = DocumentFile.fromTreeUri(MainActivity.this, treeUri);
                if (treeDir != null && treeDir.isDirectory()) {
                    scanDirectoryForVideos(treeDir);
                } else {
                    Log.e(TAG, "无效的目录URI: " + treeUri);
                }
            } catch (SecurityException e) {
                Log.e(TAG, "访问被拒绝: " + e.getMessage());
                runOnUiThread(() -> {
                    showLoading(false);
                    handlePermissionLost();
                });
                return;
            } catch (Exception e) {
                Log.e(TAG, "视频扫描失败", e);
                runOnUiThread(() -> {
                    showLoading(false);
                    showEmptyState("扫描失败: " + e.getMessage());
                });
                return;
            }
            
            runOnUiThread(() -> {
                showLoading(false);
                initView();
            });
        }).start();
    }
    
    private void scanDirectoryForVideos(DocumentFile directory) {
        if (directory == null) return;
        
        DocumentFile[] files = directory.listFiles();
        if (files == null) {
            Log.w(TAG, "无法列出目录内容: " + directory.getUri());
            return;
        }
        
        for (DocumentFile file : files) {
            if (file.isDirectory()) {
                scanDirectoryForVideos(file);
            } else {
                String mimeType = file.getType();
                if (mimeType != null && mimeType.startsWith("video/")) {
                    mVideoUris.add(file.getUri());
                }
            }
        }
    }
    
    private void showLoading(boolean isLoading) {
        if (isLoading) {
            mProgressText.setVisibility(View.VISIBLE);
            startProgressSimulation();
        } else {
            mProgressText.setVisibility(View.GONE);
            stopProgressSimulation();
        }
    }
    
    private void startProgressSimulation() {
        mProgressCounter = 0;
        mProgressHandler.postDelayed(mProgressRunnable, 100);
    }
    
    private void stopProgressSimulation() {
        mProgressHandler.removeCallbacks(mProgressRunnable);
    }
    
    private final Runnable mProgressRunnable = new Runnable() {
        @Override
        public void run() {
            mProgressCounter++;
            if (mProgressCounter < 100) {
                mProgressText.setText("扫描中: " + mProgressCounter + "%");
                mProgressHandler.postDelayed(this, 500);
            } else {
                mProgressText.setText("扫描中: 99%");
            }
        }
    };
    
private void showEmptyState(String message) {
    mRecyclerView.setVisibility(View.GONE);
    mEmptyView.setVisibility(View.VISIBLE);
    mEmptyView.setText(message);
    mSelectPathButton.setVisibility(View.VISIBLE);
    mVideoTitleContainer.setVisibility(View.GONE);
    
    
    mBottomBar.setVisibility(View.GONE);
    mSeekBarContainer.setVisibility(View.GONE);
}

private void initView() {
    if (mVideoUris.isEmpty()) {
        showEmptyState("未找到视频文件");
        return;
    }
    
    mRecyclerView.setVisibility(View.VISIBLE);
    mEmptyView.setVisibility(View.GONE);
    mSelectPathButton.setVisibility(View.GONE);
    
    
    if (!isImmersiveMode) {
        mBottomBar.setVisibility(View.VISIBLE);
        mSeekBarContainer.setVisibility(View.VISIBLE);
    }
    
    
    viewPagerLayoutManager = new ViewPagerLayoutManager(this, LinearLayoutManager.VERTICAL, false);
    mAdapter = new VideoAdapter(this, mVideoUris, mLongClickListener);
    mRecyclerView.setLayoutManager(viewPagerLayoutManager);
    mRecyclerView.setAdapter(mAdapter);
    initListener();
    
    
    if (!isImmersiveMode) {
        updateVideoTitle(0);
    }
}
    
    private void initListener() {
        viewPagerLayoutManager.setOnViewPagerListener(new OnViewPagerListener() {
            @Override
            public void onInitComplete() {
                if (mAdapter.getItemCount() > 0) {
                    mCurrentPosition = 0;
                    playVideo(0);
                    startSeekUpdate();
                    
                    
                    updateVideoTitle(0);
                    
                    if (isRepeatAdvanceEnabled) {
                        setOnCompletionListenerForCurrentVideo();
                        setLoopingForCurrentVideo(false);
                    }
                }
            }
            
            @Override
            public void onPageRelease(boolean isNext, int position) {
                Log.e(TAG, "释放位置:" + position + " 下一页:" + isNext);
                releaseVideo(position);
            }
            
            @Override
            public void onPageSelected(int position, boolean bottom) {
                Log.e(TAG, "选择位置:" + position + " 下一页:" + bottom);
                if (mCurrentPosition != -1 && mCurrentPosition != position) {
                    releaseVideo(mCurrentPosition);
                }
                mCurrentPosition = position;
                playVideo(position);
                startSeekUpdate();
                
                
                updateVideoTitle(position);
                
                if (isRepeatAdvanceEnabled) {
                    setOnCompletionListenerForCurrentVideo();
                    setLoopingForCurrentVideo(false);
                } else {
                    setLoopingForCurrentVideo(true);
                }
                
                applyPlaybackSpeed();
            }
        });
    }
    
    
    private void updateVideoTitle(int position) {
        if (mVideoUris.isEmpty()) {
            mVideoTitleContainer.setVisibility(View.GONE);
            return;
        }
        
        int videoIndex = position % mVideoUris.size();
        Uri videoUri = mVideoUris.get(videoIndex);
        String videoTitle = getFileNameWithoutExtension(videoUri);
        
        if (mVideoTitleText != null) {
            mVideoTitleText.setText(videoTitle);
        }
        
        
        if (!isImmersiveMode) {
            mVideoTitleContainer.setVisibility(View.VISIBLE);
        } else {
            mVideoTitleContainer.setVisibility(View.GONE);
        }
    }

    
    private String getFileNameWithoutExtension(Uri uri) {
        String displayName = getDisplayNameFromUri(uri);
        
        
        if (displayName == null || displayName.isEmpty()) {
            String path = uri.getPath();
            if (path != null) {
                int start = path.lastIndexOf('/');
                int end = path.lastIndexOf('.');
                if (start != -1 && end != -1 && end > start) {
                    return path.substring(start + 1, end);
                } else if (start != -1) {
                    return path.substring(start + 1);
                }
            }
            return "未知视频";
        }
        
        
        int dotIndex = displayName.lastIndexOf('.');
        if (dotIndex > 0) {
            return displayName.substring(0, dotIndex);
        }
        return displayName;
    }
    
    
    private String getDisplayNameFromUri(Uri uri) {
        try {
            DocumentFile documentFile = DocumentFile.fromSingleUri(this, uri);
            if (documentFile != null && documentFile.exists()) {
                return documentFile.getName();
            }
        } catch (Exception e) {
            Log.e(TAG, "获取文件名失败: " + e.getMessage());
        }
        return null;
    }
    
   
    private void startSeekUpdate() {
        stopSeekUpdate();
        
        mSeekRunnable = new Runnable() {
            @Override
            public void run() {
                if (mCurrentPosition != -1 && !mIsSeeking) {
                    VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
                        mRecyclerView.findViewHolderForAdapterPosition(mCurrentPosition);
                    
                    if (viewHolder != null && viewHolder.videoView != null) {
                        try {
                            int currentPosition = viewHolder.videoView.getCurrentPosition();
                            int duration = viewHolder.videoView.getDuration();
                            
                            if (duration > 0) {
                                int progress = (int) ((currentPosition * 100f) / duration);
                                mSeekBar.setProgress(progress);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "更新进度条错误: " + e.getMessage());
                        }
                    }
                }
                mSeekHandler.postDelayed(this, 500);
            }
        };
        mSeekHandler.post(mSeekRunnable);
    }
    
    
    private void stopSeekUpdate() {
        if (mSeekRunnable != null) {
            mSeekHandler.removeCallbacks(mSeekRunnable);
        }
    }
    
    class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {
        private final Context mContext;
        private final List<Uri> mVideoUris;
        private final OnVideoLongClickListener mLongClickListener; 
        
        public VideoAdapter(Context context, List<Uri> videoUris, OnVideoLongClickListener longClickListener) {
            this.mContext = context;
            this.mVideoUris = videoUris;
            this.mLongClickListener = longClickListener; 
        }
        
        @Override
        public VideoViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_view_pager, parent, false);
            return new VideoViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(VideoViewHolder holder, int position) {
            int videoIndex = position % mVideoUris.size();
            Uri videoUri = mVideoUris.get(videoIndex);
            
            try {
                holder.videoView.setVideoURI(videoUri);
            } catch (SecurityException e) {
                Log.e(TAG, "无法访问视频: " + e.getMessage());
                holder.playButton.setVisibility(View.VISIBLE);
                holder.playButton.setAlpha(0.7f);
                return;
            }
            
            holder.videoView.setOnPreparedListener(mp -> {
                holder.mediaPlayer = mp;
                
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        PlaybackParams params = new PlaybackParams();
                        params.setSpeed(currentPlaybackSpeed);
                        mp.setPlaybackParams(params);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "设置播放速度失败: " + e.getMessage());
                }
                
                mp.setLooping(!isRepeatAdvanceEnabled);
                
                if (position == mCurrentPosition) {
                    mp.start();
                    holder.playButton.animate().alpha(0f).start();
                }
            });
            
            holder.videoView.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "视频播放错误: " + what + ", extra: " + extra);
                holder.playButton.setVisibility(View.VISIBLE);
                holder.playButton.setAlpha(0.7f);
                return true;
            });
            
            holder.rootView.setOnClickListener(v -> {
                try {
                    if (holder.videoView.isPlaying()) {
                        holder.videoView.pause();
                        holder.playButton.animate().alpha(0.7f).start();
                    } else {
                        holder.videoView.start();
                        holder.playButton.animate().alpha(0f).start();
                    }
                } catch (SecurityException e) {
                    Log.e(TAG, "视频访问错误: " + e.getMessage());
                    holder.playButton.animate().alpha(0.7f).start();
                }
            });
            
            
            holder.rootView.setOnLongClickListener(v -> {
                if (mLongClickListener != null) {
                    mLongClickListener.onVideoLongClicked();
                    return true; 
                }
                return false;
            });
        }
        
        @Override
        public int getItemCount() {
            return mVideoUris.isEmpty() ? 0 : Integer.MAX_VALUE;
        }
        
        public class VideoViewHolder extends RecyclerView.ViewHolder {
            VideoView videoView;
            ImageView playButton;
            RelativeLayout rootView;
            MediaPlayer mediaPlayer;
            
            public VideoViewHolder(View itemView) {
                super(itemView);
                videoView = itemView.findViewById(R.id.video_view);
                playButton = itemView.findViewById(R.id.img_play);
                rootView = itemView.findViewById(R.id.root_view);
                
                videoView.setClickable(false);
                videoView.setFocusable(false);
            }
        }
    }
    
    private void releaseVideo(int position) {
        if (position < 0) return;
        
        VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
            mRecyclerView.findViewHolderForAdapterPosition(position);
        if (viewHolder != null) {
            VideoView videoView = viewHolder.videoView;
            ImageView playButton = viewHolder.playButton;
            
            try {
                if (videoView.isPlaying()) {
                    videoView.pause();
                }
                videoView.seekTo(0);
                playButton.animate().alpha(0.7f).start();
                
                viewHolder.mediaPlayer = null;
            } catch (Exception e) {
                Log.e(TAG, "释放视频错误: " + e.getMessage());
            }
        }
    }
    
    private void playVideo(int position) {
        if (position < 0) return;
        
        mHideTimeHintHandler.removeCallbacks(mHideTimeHintRunnable);
        mTimeHintText.setVisibility(View.GONE);
        
        VideoAdapter.VideoViewHolder viewHolder = (VideoAdapter.VideoViewHolder)
            mRecyclerView.findViewHolderForAdapterPosition(position);
        if (viewHolder != null) {
            VideoView videoView = viewHolder.videoView;
            ImageView playButton = viewHolder.playButton;
            
            try {
                if (isRepeatAdvanceEnabled) {
                    videoView.setOnCompletionListener(mp -> {
                        if (isRepeatAdvanceEnabled) {
                            autoPlayNext();
                        }
                    });
                } else {
                    videoView.setOnCompletionListener(null);
                }
                
                if (videoView.canPause()) {
                    videoView.start();
                    playButton.animate().alpha(0f).start();
                } else {
                    videoView.start();
                }
                
                applyPlaybackSpeed();
                startSeekUpdate();
            } catch (SecurityException e) {
                Log.e(TAG, "播放视频权限错误: " + e.getMessage());
                playButton.setVisibility(View.VISIBLE);
                playButton.setAlpha(0.7f);
            } catch (Exception e) {
                Log.e(TAG, "播放视频错误: " + e.getMessage());
            }
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        stopSeekUpdate();
        if (mCurrentPosition != -1) {
            releaseVideo(mCurrentPosition);
        }
        
        mHideTimeHintHandler.removeCallbacks(mHideTimeHintRunnable);
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        
        if (mCurrentTreeUri != null && !hasPersistedUriPermission(mCurrentTreeUri)) {
            handlePermissionLost();
        }
        
        if (mCurrentPosition != -1) {
            
            updateVideoTitle(mCurrentPosition);
            playVideo(mCurrentPosition);
            startSeekUpdate();
            
            if (isRepeatAdvanceEnabled) {
                setOnCompletionListenerForCurrentVideo();
                setLoopingForCurrentVideo(false);
            } else {
                setLoopingForCurrentVideo(true);
            }
        }
        
        if (isImmersiveMode) {
            hideSystemUI();
        } else {
            
            updateVideoTitle(mCurrentPosition);
        }
        
        
        updateRepeatAdvanceButtonIcon();
        updateImmersiveModeButtonIcon();
        updatePlaybackSpeedButtonIcon();
    }
    
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && isImmersiveMode) {
            hideSystemUI();
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopProgressSimulation();
        stopSeekUpdate();
        mProgressHandler.removeCallbacksAndMessages(null);
        mSeekHandler.removeCallbacksAndMessages(null);
        mHideTimeHintHandler.removeCallbacksAndMessages(null);
        mStateHintHandler.removeCallbacksAndMessages(null);
    }
}