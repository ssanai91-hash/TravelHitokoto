package kr.travel.hitokoto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import java.util.List;
import java.util.Locale;

/**
 * A word written mora by mora with its pitch drawn above: a dot high or low over each mora, joined by a
 * line. Without pitch data it draws the word only.
 */
public final class PitchView extends View {
    private static final int INK=Color.rgb(30,43,35),LINE=Color.rgb(29,85,69);
    private final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG),stroke=new Paint(Paint.ANTI_ALIAS_FLAG),dot=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<String> morae;
    private final String marks;
    private final float density;
    private float[] widths;

    public PitchView(Context context,String kana,String marks,float sizeSp){
        super(context);
        density=context.getResources().getDisplayMetrics().density;
        this.morae=Vocab.morae(kana);
        this.marks=marks!=null&&marks.length()==morae.size()?marks:null;
        text.setTextSize(sizeSp*context.getResources().getDisplayMetrics().scaledDensity);text.setColor(INK);text.setTextAlign(Paint.Align.CENTER);
        text.setTextLocale(Locale.JAPAN);text.setFakeBoldText(true);
        stroke.setStyle(Paint.Style.STROKE);stroke.setStrokeWidth(2.5f*density);stroke.setColor(LINE);stroke.setStrokeJoin(Paint.Join.ROUND);stroke.setStrokeCap(Paint.Cap.ROUND);
        dot.setColor(LINE);
        widths=new float[morae.size()];
        for(int i=0;i<widths.length;i++)widths[i]=text.measureText(morae.get(i))+4*density;
        setContentDescription(kana);
    }
    public boolean hasPitch(){return marks!=null;}

    private float band(){return marks==null?0:text.getTextSize()*0.75f;}
    @Override protected void onMeasure(int w,int h){
        float total=0;for(float x:widths)total+=x;
        Paint.FontMetrics fm=text.getFontMetrics();
        int height=(int)Math.ceil(band()+(fm.descent-fm.ascent)+6*density);
        setMeasuredDimension(resolveSize((int)Math.ceil(total),w),resolveSize(height,h));
    }
    @Override protected void onDraw(Canvas canvas){
        float total=0;for(float x:widths)total+=x;
        float x=(getWidth()-total)/2,band=band();
        Paint.FontMetrics fm=text.getFontMetrics();
        float baseline=band+6*density-fm.ascent;
        float high=band*0.2f,low=band*0.8f,r=3.5f*density;
        Path path=new Path();
        float[] cx=new float[widths.length];
        for(int i=0;i<widths.length;i++){
            cx[i]=x+widths[i]/2;
            canvas.drawText(morae.get(i),cx[i],baseline,text);
            x+=widths[i];
        }
        if(marks==null)return;
        for(int i=0;i<cx.length;i++){
            float y=marks.charAt(i)=='H'?high:low;
            if(i==0)path.moveTo(cx[i],y);else path.lineTo(cx[i],y);
        }
        canvas.drawPath(path,stroke);
        for(int i=0;i<cx.length;i++)canvas.drawCircle(cx[i],marks.charAt(i)=='H'?high:low,r,dot);
    }
}
