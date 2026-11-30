package kr.travel.hitokoto;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/**
 * Horizontal one-finger swipe: left = next, right = previous. Touches that start inside
 * the excluded view (the writing pad) are left alone so drawing is never interrupted.
 */
public final class SwipeLayout extends FrameLayout {
    private Runnable onNext,onPrev;
    private View exclude;
    private float downX,downY;
    private boolean tracking,swiping;
    private final int slop,distance;
    private final int[] where=new int[2];

    public SwipeLayout(Context context){
        super(context);
        slop=ViewConfiguration.get(context).getScaledTouchSlop();
        distance=Math.round(60*context.getResources().getDisplayMetrics().density);
    }

    public void set(Runnable next,Runnable prev,View exclude){onNext=next;onPrev=prev;this.exclude=exclude;}

    private boolean insideExcluded(MotionEvent e){
        if(exclude==null)return false;
        exclude.getLocationOnScreen(where);
        float x=e.getRawX(),y=e.getRawY();
        return x>=where[0]&&x<=where[0]+exclude.getWidth()&&y>=where[1]&&y<=where[1]+exclude.getHeight();
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();swiping=false;tracking=!insideExcluded(e);return false;
            case MotionEvent.ACTION_MOVE:
                if(!tracking)return false;
                if(swiping)return true;
                float dx=e.getX()-downX,dy=e.getY()-downY;
                if(Math.abs(dx)>slop*2&&Math.abs(dx)>Math.abs(dy)*1.5f){swiping=true;return true;}
                return false;
            default:return false;
        }
    }

    /**
     * Reached when the touch started on a non-clickable area (no child took it, so onInterceptTouchEvent is
     * never asked about the move) or after a child's touch was intercepted. Judge the swipe from the whole gesture.
     */
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();return true;
            case MotionEvent.ACTION_UP:{
                float dx=e.getX()-downX,dy=e.getY()-downY;
                boolean was=swiping;swiping=false;
                if((was||tracking)&&Math.abs(dx)>distance&&Math.abs(dx)>Math.abs(dy)*1.5f){
                    final Runnable go=dx<0?onNext:onPrev;
                    if(go!=null)post(go);
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:swiping=false;return true;
            default:return true;
        }
    }
}
