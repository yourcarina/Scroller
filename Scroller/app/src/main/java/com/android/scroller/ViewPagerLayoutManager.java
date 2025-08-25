package com.android.scroller;

import android.content.Context;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

public class ViewPagerLayoutManager extends LinearLayoutManager implements RecyclerView.OnChildAttachStateChangeListener {
    private PagerSnapHelper pagerSnapHelper;
    private OnViewPagerListener viewPagerListener;
    private int verticalDrift;

    public ViewPagerLayoutManager(Context context) {
        super(context);
        init();
    }

    public ViewPagerLayoutManager(Context context, int orientation, boolean reverseLayout) {
        super(context, orientation, reverseLayout);
        init();
    }

    private void init() {
        pagerSnapHelper = new PagerSnapHelper();
    }

    @Override
    public void onAttachedToWindow(RecyclerView view) {
        super.onAttachedToWindow(view);
        view.addOnChildAttachStateChangeListener(this);
        pagerSnapHelper.attachToRecyclerView(view);
    }

    @Override
    public void onChildViewAttachedToWindow(@NonNull View view) {
        if (getPosition(view) == 0 && viewPagerListener != null) {
            viewPagerListener.onPageSelected(0, false);
        }
    }

    @Override
    public void onChildViewDetachedFromWindow(@NonNull View view) {
        if (viewPagerListener != null) {
            viewPagerListener.onPageRelease(verticalDrift > 0, getPosition(view));
        }
    }

    @Override
    public void onScrollStateChanged(int state) {
        super.onScrollStateChanged(state);
        if (state == RecyclerView.SCROLL_STATE_IDLE) {
            View snapView = pagerSnapHelper.findSnapView(this);
            if (snapView != null) {
                int position = getPosition(snapView);
                if (viewPagerListener != null) {
                    viewPagerListener.onPageSelected(position, position == getItemCount() - 1);
                }
            }
        }
    }

    @Override
    public int scrollVerticallyBy(int dy, RecyclerView.Recycler recycler, RecyclerView.State state) {
        verticalDrift = dy;
        return super.scrollVerticallyBy(dy, recycler, state);
    }

    public void setOnViewPagerListener(OnViewPagerListener listener) {
        this.viewPagerListener = listener;
    }
}