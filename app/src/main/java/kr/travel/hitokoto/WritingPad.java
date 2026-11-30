package kr.travel.hitokoto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Finger-drawing square for kana writing practice. Optional faint guide glyph behind the
 * strokes, and an answer glyph overlaid on top to compare. No grading: the learner judges.
 */
public final class WritingPad extends View {
    private static final int PAPER=Color.WHITE,GRID=Color.rgb(222,222,205),BORDER=Color.rgb(213,213,197),INK=Color.rgb(30,43,35),
        GUIDE=Color.argb(64,29,85,69),ANSWER=Color.argb(130,205,70,45);

    private final List<Path> strokes=new ArrayList<>();
    private final Paint paper=new Paint(Paint.ANTI_ALIAS_FLAG),border=new Paint(Paint.ANTI_ALIAS_FLAG),grid=new Paint(Paint.ANTI_ALIAS_FLAG),
        pen=new Paint(Paint.ANTI_ALIAS_FLAG),glyphPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private Path current;
    private float lastX,lastY,radius;
    private String glyph="";
    private boolean showGuide,showAnswer;

    public WritingPad(Context context){
        super(context);
        float density=context.getResources().getDisplayMetrics().density;
        radius=20*density;
        paper.setColor(PAPER);
        border.setStyle(Paint.Style.STROKE);border.setStrokeWidth(density);border.setColor(BORDER);
        grid.setStyle(Paint.Style.STROKE);grid.setStrokeWidth(density);grid.setColor(GRID);grid.setPathEffect(new DashPathEffect(new float[]{8*density,8*density},0));
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeWidth(10*density);pen.setColor(INK);
        glyphPaint.setTextAlign(Paint.Align.CENTER);glyphPaint.setTextLocale(Locale.JAPAN);glyphPaint.setFakeBoldText(false);
    }

    public void setGlyph(String glyph){this.glyph=glyph==null?"":glyph;strokes.clear();current=null;showAnswer=false;invalidate();}
    public void setShowGuide(boolean on){showGuide=on;invalidate();}
    public void setShowAnswer(boolean on){showAnswer=on;invalidate();}
    public void undo(){if(current==null&&!strokes.isEmpty()){strokes.remove(strokes.size()-1);invalidate();}}
    public void clear(){strokes.clear();current=null;invalidate();}
    public boolean isEmpty(){return strokes.isEmpty();}

    @Override protected void onDraw(Canvas canvas){
        float w=getWidth(),h=getHeight();
        box.set(1,1,w-1,h-1);
        canvas.drawRoundRect(box,radius,radius,paper);
        canvas.save();canvas.clipRect(box);
        canvas.drawLine(w/2,0,w/2,h,grid);canvas.drawLine(0,h/2,w,h/2,grid);
        if(!glyph.isEmpty()){
            glyphPaint.setTextSize(Math.min(w,h)*0.78f);
            Paint.FontMetrics fm=glyphPaint.getFontMetrics();
            float baseline=h/2-(fm.ascent+fm.descent)/2;
            if(showGuide){glyphPaint.setColor(GUIDE);canvas.drawText(glyph,w/2,baseline,glyphPaint);}
            for(Path p:strokes)canvas.drawPath(p,pen);
            if(showAnswer){glyphPaint.setColor(ANSWER);canvas.drawText(glyph,w/2,baseline,glyphPaint);}
        }else for(Path p:strokes)canvas.drawPath(p,pen);
        canvas.restore();
        canvas.drawRoundRect(box,radius,radius,border);
    }

    /** Two-finger horizontal swipe on the pad: dir +1 = next (swipe left), -1 = previous (swipe right). */
    public interface Swipe{void onSwipe(int dir);}
    private Swipe swipe;
    private boolean twoFingers,suppress;
    private float twoStartX;
    public void setSwipe(Swipe swipe){this.swipe=swipe;}
    private float twoCenterX(MotionEvent e){return (e.getX(0)+e.getX(1))/2;}

    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX(),y=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                suppress=false;twoFingers=false;
                if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
                current=new Path();current.moveTo(x,y);lastX=x;lastY=y;strokes.add(current);invalidate();return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if(swipe!=null&&e.getPointerCount()==2){
                    if(current!=null){strokes.remove(current);current=null;invalidate();}
                    twoFingers=true;suppress=true;twoStartX=twoCenterX(e);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if(suppress)return true;
                if(current!=null){
                    for(int i=0;i<e.getHistorySize();i++){float hx=e.getHistoricalX(i),hy=e.getHistoricalY(i);current.quadTo(lastX,lastY,(hx+lastX)/2,(hy+lastY)/2);lastX=hx;lastY=hy;}
                    current.quadTo(lastX,lastY,(x+lastX)/2,(y+lastY)/2);lastX=x;lastY=y;invalidate();
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if(twoFingers&&e.getPointerCount()==2){
                    twoFingers=false;
                    float dx=twoCenterX(e)-twoStartX;
                    if(swipe!=null&&Math.abs(dx)>70*getResources().getDisplayMetrics().density)swipe.onSwipe(dx<0?1:-1);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if(current!=null&&!suppress){current.lineTo(x,y);current.rLineTo(0.01f,0);current=null;invalidate();performClick();}
                current=null;suppress=false;twoFingers=false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                if(current!=null){strokes.remove(current);current=null;invalidate();}
                suppress=false;twoFingers=false;
                return true;
            default:return super.onTouchEvent(e);
        }
    }
    @Override public boolean performClick(){return super.performClick();}
}
