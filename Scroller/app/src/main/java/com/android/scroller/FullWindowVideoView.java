package com.android.scroller;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.AttributeSet;
import android.util.Log;
import android.widget.VideoView;

public class FullWindowVideoView extends VideoView {
    private int mVideoWidth = 0;
    private int mVideoHeight = 0;

    public FullWindowVideoView(Context context) {
        super(context);
        init();
    }

    public FullWindowVideoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FullWindowVideoView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                
                mVideoWidth = mp.getVideoWidth();
                mVideoHeight = mp.getVideoHeight();
                Log.d("FullWindowVideoView", "Video prepared: " + 
                       mVideoWidth + "x" + mVideoHeight);
                
                
                requestLayout();
            }
        });
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        
        
        if (mVideoWidth == 0 || mVideoHeight == 0) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            return;
        }
        
        float videoAspectRatio = (float) mVideoWidth / mVideoHeight;
        float screenAspectRatio = (float) width / height;

        if (videoAspectRatio > screenAspectRatio) {
            
            height = (int) (width / videoAspectRatio);
        } else {
            
            width = (int) (height * videoAspectRatio);
        }
        
        setMeasuredDimension(width, height);
    }
}