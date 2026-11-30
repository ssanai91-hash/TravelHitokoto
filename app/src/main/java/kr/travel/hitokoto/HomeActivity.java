package kr.travel.hitokoto;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Japanese study home: Today / Learn / More. Lv 0 (kana) is playable in this version;
 * the travel phrasebook stays reachable from More as the original MainActivity.
 */
public final class HomeActivity extends Activity {
    private static final int BG=Color.rgb(246,243,236),GREEN=Color.rgb(29,85,69),INK=Color.rgb(30,43,35),MUTED=Color.rgb(105,108,97),LINE=Color.rgb(213,213,197),SAGE=Color.rgb(229,234,216),RIGHT=Color.rgb(213,224,192),WRONG=Color.rgb(240,214,205);
    private static final int REVIEW_ROUND=12,LESSON_QUESTIONS=8,CHECK_QUESTIONS=20,PASS_LESSON=80,PASS_CHECK=90;
    private static final String GATE="gate0";

    private SharedPreferences prefs;
    private Progress progress;
    private Speech speech;
    private final Random random=new Random();
    private LinearLayout content,bar;
    private int tab;
    private Runnable backAction,quizNext;
    private LinearLayout quizPanel,quizFooter;
    private interface Flag{void set(boolean on);}
    /** 0 = right, 1 = unsure (counts as missed), 2 = write it again (no record). */
    private interface Rate{void done(int result);}

    // Current quiz run.
    private List<Quiz.Question> questions;
    private int position,correct,quizBase;
    private boolean answered;
    private String quizTitle;
    private QuizDone onDone;
    private interface QuizDone{void finish(int correct,int total);}
    private static int percent(int correct,int total){return total==0?0:Math.round(100f*correct/total);}

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        prefs=getSharedPreferences("learn",MODE_PRIVATE);progress=Progress.parse(prefs.getString("progress",""));slowMode=prefs.getBoolean("slow",false);
        speech=new Speech(this,()->{});
        FrameLayout shell=new FrameLayout(this);shell.setBackgroundColor(BG);
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(16),dp(8),dp(16),dp(4));
        content=column();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        bar=row();bar.setPadding(dp(3),dp(3),dp(3),dp(3));bar.setBackground(shape(BG,25,LINE));
        root.addView(bar,new LinearLayout.LayoutParams(-1,dp(48)));
        shell.addView(root,new FrameLayout.LayoutParams(-1,-1));
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        shell.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);}
            else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(shell);
        showTab(0);
        if(!prefs.getBoolean("guideSeen",false))showGuide(0);
    }
    @Override protected void onDestroy(){if(speech!=null)speech.destroy();super.onDestroy();}
    @Override protected void onPause(){if(speech!=null)speech.stop();super.onPause();}
    @Override public void onBackPressed(){
        if(backAction!=null){Runnable r=backAction;backAction=null;r.run();return;}
        if(questions!=null||bar.getVisibility()==View.GONE){questions=null;showTab(tab);}else super.onBackPressed();
    }

    // ---- small view helpers ----
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,float size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private GradientDrawable shape(int color,float radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private void click(View v,int color,float radius,int border,Runnable action){v.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(35,29,85,69)),shape(color,radius,border),null));v.setClickable(true);v.setOnClickListener(x->action.run());}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void gap(LinearLayout to,int h){to.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
    private TextView button(String label,boolean primary,Runnable action){
        TextView b=text(label,17,primary?Color.WHITE:GREEN,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(52));b.setPadding(dp(16),dp(10),dp(16),dp(10));
        click(b,primary?GREEN:BG,26,primary?0:LINE,action);return b;
    }
    private LinearLayout card(String title,String sub){
        LinearLayout c=column();c.setPadding(dp(18),dp(16),dp(18),dp(16));c.setBackground(shape(SAGE,18,0));
        c.addView(text(title,19,INK,true));if(sub!=null){gap(c,4);c.addView(text(sub,14,MUTED,false));}return c;
    }
    private void put(LinearLayout to,View v,int topGap){to.addView(v,new LinearLayout.LayoutParams(-1,-2));LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams();lp.topMargin=dp(topGap);}

    // ---- tabs ----
    private void showTab(int which){
        tab=which;questions=null;backAction=null;if(speech!=null)speech.stop();
        bar.setVisibility(View.VISIBLE);bar.removeAllViews();
        String[] labels={"오늘","배우기","더보기"};
        for(int i=0;i<3;i++){
            final int target=i;TextView b=text(labels[i],16,tab==i?Color.WHITE:MUTED,true);b.setGravity(Gravity.CENTER);
            click(b,tab==i?GREEN:BG,23,0,()->showTab(target));bar.addView(b,new LinearLayout.LayoutParams(0,-1,1));
        }
        content.removeAllViews();
        View body=tab==0?todayView():tab==1?learnView():moreView();
        show(body,()->{if(tab<2)showTab(tab+1);},()->{if(tab>0)showTab(tab-1);},null);
    }
    /** Put a screen into content with swipe: left = next, right = previous (touches inside exclude are ignored). */
    private void show(View body,Runnable next,Runnable prev,View exclude){
        if(speech!=null)speech.stop();
        SwipeLayout s=new SwipeLayout(this);s.set(next,prev,exclude);
        s.addView(body,new FrameLayout.LayoutParams(-1,-1));content.addView(s,new LinearLayout.LayoutParams(-1,-1));
    }
    private View scroll(LinearLayout inner){ScrollView s=new ScrollView(this);s.setFillViewport(true);s.setVerticalScrollBarEnabled(false);s.addView(inner);return s;}
    private LinearLayout page(String title){
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        TextView t=text(title,26,INK,true);t.setPadding(0,0,0,dp(8));c.addView(t);return c;
    }

    // ---- lessons: Curriculum steps (kana lessons and reading rules) ----
    private static int lessonTotal(){return Curriculum.size();}
    private static String lessonKey(int index){return Curriculum.get(index).key();}
    private static String lessonName(int index){return Curriculum.get(index).title();}
    /** After a finished step: the next unfinished one, or back to the Learn tab. */
    private void continueAfter(){int next=nextLesson();if(next>=0)startLesson(next);else showTab(1);}
    private int nextLesson(){for(int i=0;i<lessonTotal();i++)if(!progress.isDone(lessonKey(i)))return i;return -1;}
    private boolean allLessonsDone(){return nextLesson()<0;}
    private void save(){prefs.edit().putString("progress",progress.serialize()).apply();}

    private View todayView(){
        LinearLayout c=page("오늘의 학습");
        int due=progress.due(Progress.today(),REVIEW_ROUND).size();
        LinearLayout review=card("복습",due>0?due+"개 글자가 기다려요":"오늘 복습할 글자가 없어요");
        if(due>0){put(review,button("복습 시작",true,this::startReview),12);}
        put(c,review,0);
        int next=nextLesson();
        LinearLayout lesson;
        if(next>=0&&progress.isDone(GATE)){lesson=card("보충 학습","새로 추가된 내용: "+lessonName(next));put(lesson,button("시작",due==0,()->startLesson(next)),12);}
        else if(next>=0){lesson=card("이어서 배우기",lessonName(next));put(lesson,button("레슨 시작",due==0,()->startLesson(next)),12);}
        else if(!progress.isDone(GATE)){lesson=card("Lv 0 점검","글자 20문제와 읽기 규칙 4문제예요. 90% 이상 맞히면 통과예요.");put(lesson,button("점검 시작",true,this::startCheck),12);}
        else lesson=card("Lv 0 완료","다음 단계(Lv 1 첫 단어와 인사)는 곧 열려요.");
        put(c,lesson,12);
        int total=Kana.all(Kana.HIRAGANA).size()+Kana.all(Kana.KATAKANA).size();
        TextView stat=text("배운 글자 "+progress.learned()+" · 기억 확인 "+progress.confirmed()+" / "+total,14,MUTED,false);stat.setPadding(dp(4),0,0,0);put(c,stat,16);
        return scroll(c);
    }

    private View learnView(){
        LinearLayout c=page("배우기");
        TextView again=text("처음 안내 다시 보기",14,GREEN,true);again.setPadding(dp(4),0,0,dp(10));again.setOnClickListener(v->showGuide(0));c.addView(again);
        LinearLayout write=card("글자 쓰기 연습","배운 글자를 손가락으로 쓰고 지워 봐요");
        LinearLayout writeRow=row();spread(writeRow,button("히라가나",false,()->startWriting(Kana.HIRAGANA)),button("가타카나",false,()->startWriting(Kana.KATAKANA)));
        LinearLayout.LayoutParams wlp=new LinearLayout.LayoutParams(-1,dp(52));wlp.topMargin=dp(12);write.addView(writeRow,wlp);
        put(c,write,0);
        LinearLayout lv0=column();lv0.setPadding(dp(16),dp(14),dp(16),dp(8));lv0.setBackground(shape(SAGE,18,0));
        lv0.addView(text("Lv 0  문자와 소리",19,INK,true));gap(lv0,2);lv0.addView(text("히라가나·가타카나, 탁음·요음, 읽기 규칙",13,MUTED,false));gap(lv0,8);
        int next=nextLesson();
        for(int i=0;i<lessonTotal();i++){
            final int index=i;boolean done=progress.isDone(lessonKey(i)),open=true;
            LinearLayout r=row();r.setPadding(dp(4),0,dp(4),0);
            r.addView(text(lessonName(i),16,INK,i==next),new LinearLayout.LayoutParams(0,-2,1));
            r.addView(text(done?"완료":i==next?"다음":"",14,GREEN,true));
            if(open)click(r,SAGE,10,0,()->startLesson(index));
            lv0.addView(r,new LinearLayout.LayoutParams(-1,dp(44)));
        }
        if(allLessonsDone()&&!progress.isDone(GATE))put(lv0,button("Lv 0 점검",true,this::startCheck),8);
        put(c,lv0,12);
        String[][] later={{"Lv 1  첫 단어와 인사","4주"},{"Lv 2  기본 문장","8주"},{"Lv 3  일상 회화","4개월"},{"Lv 4  자연스러운 말투","4개월"},{"Lv 5  폭넓은 대화","6개월"},{"Lv 6  현지인 수준","상시"}};
        for(String[] level:later){
            LinearLayout r=row();r.setPadding(dp(16),0,dp(16),0);r.setBackground(shape(BG,14,LINE));
            r.addView(text(level[0],16,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));r.addView(text("준비 중 · "+level[1],13,MUTED,false));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(8);c.addView(r,lp);
        }
        return scroll(c);
    }

    private View moreView(){
        LinearLayout c=page("더보기");
        put(c,moreRow("여행 문장","주문·질문 문장을 골라 바로 말하기",()->startActivity(new Intent(this,MainActivity.class))),0);
        put(c,moreRow("학습 안내","히라가나·가타카나와 배우는 방법",()->showGuide(0)),10);
        put(c,moreRow("내 기록","익힌 글자와 약한 글자 보기, 복사하기",this::showRecord),10);
        put(c,moreRow("앱 정보","버전과 음성 크레딧",this::showInfo),10);
        return scroll(c);
    }
    private View moreRow(String title,String sub,Runnable action){LinearLayout c=card(title,sub);click(c,SAGE,18,0,action);return c;}

    private void showGuide(int page){
        bar.setVisibility(View.GONE);content.removeAllViews();
        String[] g=Intros.GUIDE[page];boolean last=page==Intros.GUIDE.length-1;
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        c.addView(header("학습 안내  "+(page+1)+" / "+Intros.GUIDE.length),new LinearLayout.LayoutParams(-1,dp(36)));
        LinearLayout face=column();face.setGravity(Gravity.CENTER_VERTICAL);face.setPadding(dp(22),dp(20),dp(22),dp(20));face.setBackground(shape(SAGE,24,0));
        face.addView(text(g[0],24,INK,true));
        for(int i=1;i<g.length;i++){gap(face,14);face.addView(text(g[i],17,INK,false));}
        if(page==0){gap(face,18);LinearLayout ex=row();spread(ex,glyphTile(Kana.byId("h:あ"),"히라가나"),glyphTile(Kana.byId("k:あ"),"가타카나"));face.addView(ex,new LinearLayout.LayoutParams(-1,-2));}
        c.addView(scroll(face),new LinearLayout.LayoutParams(-1,0,1));gap(c,10);
        Runnable done=()->{prefs.edit().putBoolean("guideSeen",true).apply();showTab(tab);};
        Runnable next=last?done:()->showGuide(page+1);
        LinearLayout r=row();spread(r,button("건너뛰기",false,done),button(last?"시작하기":"다음",true,next));
        c.addView(r,new LinearLayout.LayoutParams(-1,dp(52)));
        show(c,next,page>0?()->showGuide(page-1):null,null);
    }
    private void showRecord(){
        int total=Kana.all(Kana.HIRAGANA).size()+Kana.all(Kana.KATAKANA).size();
        StringBuilder s=new StringBuilder("일본어 학습 기록\nLv 0: 레슨 ").append(countDone()).append("/").append(lessonTotal()).append(", 배운 글자 ").append(progress.learned()).append(", 기억 확인 ").append(progress.confirmed()).append(" / ").append(total);
        s.append("\n복습 대기 ").append(progress.due(Progress.today(),999).size()).append("개");
        List<String> weak=progress.weak(8);
        if(!weak.isEmpty()){s.append("\n약한 글자: ");for(int i=0;i<weak.size();i++){Kana k=Kana.byId(weak.get(i));if(k!=null)s.append(i>0?", ":"").append(k.glyph()).append("(").append(k.ko).append(")");}}
        final String summary=s.toString();
        new android.app.AlertDialog.Builder(this).setTitle("내 기록").setMessage(summary).setPositiveButton("복사",(d,w)->{
            ((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("일본어 학습 기록",summary));
        }).setNegativeButton("닫기",null).show();
    }
    private int countDone(){int n=0;for(int i=0;i<lessonTotal();i++)if(progress.isDone(lessonKey(i)))n++;return n;}
    private void showInfo(){
        new android.app.AlertDialog.Builder(this).setTitle("앱 정보").setMessage("버전 0.3.3\n음성: VOICEVOX:玄野武宏 (사전 생성 음성)\n자세한 크레딧은 여행 문장의 앱 정보에서 볼 수 있어요.").setPositiveButton("확인",null).show();
    }

    // ---- lesson: look at each sound, then a short quiz ----
    private void startLesson(int index){
        Curriculum.Step step=Curriculum.get(index);
        if(step.isRule())showRule(index);
        else if(Intros.forLesson(step.key())!=null)showIntro(index);
        else showSound(index,step.kana(),0);
    }
    /** Two-sentence rule explanation before the lesson; the learner can skip straight to the letters. */
    private void showIntro(int index){
        Curriculum.Step step=Curriculum.get(index);Intros.Intro in=Intros.forLesson(step.key());
        bar.setVisibility(View.GONE);content.removeAllViews();
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        c.addView(header(lessonName(index)+" · 설명"),new LinearLayout.LayoutParams(-1,dp(36)));
        LinearLayout face=column();face.setGravity(Gravity.CENTER_VERTICAL);face.setPadding(dp(22),dp(20),dp(22),dp(20));face.setBackground(shape(SAGE,24,0));
        face.addView(text(in.title,24,INK,true));
        for(String line:in.lines){gap(face,12);face.addView(text(line,17,INK,false));}
        for(String chain:in.chains){
            gap(face,14);LinearLayout r=row();
            String[] parts=chain.split(">");View[] tiles=new View[parts.length];
            for(int i=0;i<parts.length;i++){final Kana k=Kana.byId((step.script==Kana.KATAKANA?"k:":"h:")+parts[i]);View t=glyphTile(k,"");click(t,BG,16,LINE,()->say(k.audio()));tiles[i]=t;}
            spread(r,tiles);face.addView(r,new LinearLayout.LayoutParams(-1,-2));
        }
        gap(face,10);face.addView(text("글자를 누르면 소리를 들을 수 있어요.",13,MUTED,false));
        c.addView(scroll(face),new LinearLayout.LayoutParams(-1,0,1));gap(c,10);
        Runnable go=()->showSound(index,step.kana(),0);
        LinearLayout r=row();spread(r,button("건너뛰기",false,go),button("글자 배우기",true,go));
        c.addView(r,new LinearLayout.LayoutParams(-1,dp(52)));
        show(c,go,null,null);
    }
    private void showSound(int index,List<Kana> sounds,int k){
        bar.setVisibility(View.GONE);content.removeAllViews();
        Kana kana=sounds.get(k);
        LinearLayout c=column();c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(0,dp(8),0,dp(12));
        c.addView(header(lessonName(index)+"  "+(k+1)+" / "+sounds.size()),new LinearLayout.LayoutParams(-1,dp(36)));
        LinearLayout face=column();face.setGravity(Gravity.CENTER);face.setBackground(shape(SAGE,24,0));
        TextView glyph=text(kana.glyph(),96,GREEN,true);glyph.setGravity(Gravity.CENTER);glyph.setTextLocale(java.util.Locale.JAPAN);face.addView(glyph);gap(face,6);
        TextView other=text(kana.other(),24,MUTED,false);other.setGravity(Gravity.CENTER);other.setTextLocale(java.util.Locale.JAPAN);face.addView(other);gap(face,14);
        TextView sound=text(kana.ko,34,INK,true);sound.setGravity(Gravity.CENTER);face.addView(sound);
        addWordBlock(face,kana);
        c.addView(scroll(face),new LinearLayout.LayoutParams(-1,0,1));
        gap(c,10);
        LinearLayout tools=row();
        spread(tools,button("다시 듣기",false,()->say(kana.audio())),button("써 보기",false,()->writeSound(index,sounds,k)));
        c.addView(tools,new LinearLayout.LayoutParams(-1,dp(52)));gap(c,8);
        boolean last=k==sounds.size()-1;
        Runnable goNext=()->{if(last)startLessonQuiz(index,sounds);else showSound(index,sounds,k+1);};
        c.addView(button(last?"퀴즈 시작":"다음",true,goNext),new LinearLayout.LayoutParams(-1,dp(52)));
        show(c,goNext,k>0?()->showSound(index,sounds,k-1):null,null);
        say(kana.audio());
    }
    /** Bottom-right chip: the kanji this letter comes from, with its Korean name, so the origin hints at the letter's shape. */
    private View originBadge(Kana kana){
        Origin o=Origin.of(kana);
        LinearLayout box=column();box.setGravity(Gravity.CENTER);box.setPadding(dp(8),dp(10),dp(8),dp(10));box.setBackground(shape(BG,18,LINE));
        TextView label=text("유래 한자",11,MUTED,true);label.setGravity(Gravity.CENTER);box.addView(label);gap(box,2);
        TextView kanji=text(o.kanji,o.kanji.length()>1?26:34,INK,true);kanji.setGravity(Gravity.CENTER);kanji.setTextLocale(java.util.Locale.JAPAN);box.addView(kanji);gap(box,2);
        TextView gloss=text(o.gloss,13,GREEN,true);gloss.setGravity(Gravity.CENTER);box.addView(gloss);gap(box,3);
        TextView note=text(o.note,11,MUTED,false);note.setGravity(Gravity.CENTER);box.addView(note);
        return box;
    }
    /** Example word with reading and meaning (tap to hear), plus a note for letters that are easy to misread. */
    private void addWordBlock(LinearLayout face,Kana kana){
        final Words.Word w=Words.of(kana);String note=Words.note(kana);
        // Word box on the left, origin chip on the right, side by side so they never overlap.
        gap(face,20);
        LinearLayout pair=new LinearLayout(this);pair.setOrientation(LinearLayout.HORIZONTAL);
        if(w!=null){
            LinearLayout box=column();box.setGravity(Gravity.CENTER);box.setPadding(dp(10),dp(12),dp(10),dp(12));
            TextView label=text(kana.script==Kana.KATAKANA?"예시 단어 · 외래어":"예시 단어",12,MUTED,true);label.setGravity(Gravity.CENTER);box.addView(label);gap(box,4);
            TextView ja=text(w.ja,30,INK,true);ja.setGravity(Gravity.CENTER);ja.setTextLocale(java.util.Locale.JAPAN);box.addView(ja);gap(box,4);
            TextView reading=text(w.reading,15,MUTED,false);reading.setGravity(Gravity.CENTER);box.addView(reading);gap(box,4);
            TextView meaning=text(w.meaning,19,GREEN,true);meaning.setGravity(Gravity.CENTER);box.addView(meaning);gap(box,6);
            TextView hint=text("눌러서 듣기",12,MUTED,false);hint.setGravity(Gravity.CENTER);box.addView(hint);
            click(box,BG,18,LINE,()->say(w.ja));
            pair.addView(box,new LinearLayout.LayoutParams(0,-1,1));
        }
        LinearLayout.LayoutParams olp=new LinearLayout.LayoutParams(dp(128),-1);if(w!=null)olp.leftMargin=dp(10);pair.addView(originBadge(kana),olp);
        LinearLayout.LayoutParams plp=new LinearLayout.LayoutParams(w!=null?-1:-2,-2);plp.leftMargin=dp(16);plp.rightMargin=dp(16);face.addView(pair,plp);
        if(note!=null){gap(face,10);TextView n=text(note,13,MUTED,false);n.setGravity(Gravity.CENTER);n.setPadding(dp(28),0,dp(28),0);face.addView(n);}
    }
    private void startLessonQuiz(int index,List<Kana> sounds){
        int script=Curriculum.get(index).script;
        List<Kana> pool=new ArrayList<>();for(String id:Curriculum.kanaUpTo(index)){Kana k=Kana.byId(id);if(k!=null&&k.script==script)pool.add(k);}
        beginQuiz(lessonName(index)+" 퀴즈",Quiz.build(sounds,pool,Math.max(LESSON_QUESTIONS,sounds.size()),random),(right,total)->{
            int percent=percent(right,total);boolean pass=percent>=PASS_LESSON;
            if(pass){progress.markDone(lessonKey(index));save();}
            List<Reading.Entry> words=Reading.forStep(index,3);
            boolean read=pass&&!words.isEmpty();
            showResult(pass?"레슨 완료":"한 번 더 해 볼까요?",percent,pass?(read?"이제 배운 글자로 단어를 읽어 봐요.":"다음 레슨을 시작해요."):PASS_LESSON+"% 이상 맞히면 완료예요.",pass,
                ()->{if(read)showReading(index,words,0);else if(pass)continueAfter();else showTab(tab);},()->startLesson(index));
        });
    }

    // ---- read it yourself: words made only of letters and rules taught so far ----
    private void showReading(int index,List<Reading.Entry> words,int k){
        bar.setVisibility(View.GONE);content.removeAllViews();
        Reading.Entry e=words.get(k);
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        c.addView(header("배운 글자로 읽어 보기  "+(k+1)+" / "+words.size()),new LinearLayout.LayoutParams(-1,dp(36)));
        LinearLayout face=column();face.setGravity(Gravity.CENTER);face.setBackground(shape(SAGE,24,0));
        TextView ask=text("먼저 소리 내어 읽어 보세요",15,MUTED,true);ask.setGravity(Gravity.CENTER);face.addView(ask);gap(face,16);
        TextView ja=text(e.ja,56,GREEN,true);ja.setGravity(Gravity.CENTER);ja.setTextLocale(java.util.Locale.JAPAN);face.addView(ja);gap(face,18);
        final TextView reading=text(e.reading,26,INK,true);reading.setGravity(Gravity.CENTER);reading.setVisibility(View.INVISIBLE);face.addView(reading);gap(face,6);
        final TextView meaning=text(e.meaning,20,GREEN,true);meaning.setGravity(Gravity.CENTER);meaning.setVisibility(View.INVISIBLE);face.addView(meaning);
        // Rules this word uses: tap to see the short explanation again.
        for(String need:Reading.needs(e.ja)){
            if(!need.startsWith("r-"))continue;final Rules.Rule rule=Rules.byKey(need);
            TextView tag=text((progress.isDone(need)?"읽기 규칙 · ":"먼저 확인 · ")+rule.title,13,GREEN,true);tag.setGravity(Gravity.CENTER);tag.setPadding(dp(12),dp(6),dp(12),dp(6));
            click(tag,BG,14,LINE,()->new android.app.AlertDialog.Builder(this).setTitle(rule.title).setMessage(String.join("\n\n",rule.lines)).setPositiveButton("확인",null).show());
            gap(face,10);face.addView(tag,new LinearLayout.LayoutParams(-2,-2));
        }
        // Lessons are open in any order: say so when the word uses letters from a lesson not finished yet.
        StringBuilder earlier=new StringBuilder();
        for(String need:Reading.needs(e.ja)){
            if(need.startsWith("r-"))continue;int at=Curriculum.stepOf(need);
            if(at>=0&&at!=index&&!progress.isDone(lessonKey(at))){Kana kn=Kana.byId(need);if(earlier.indexOf(kn.glyph())<0)earlier.append(earlier.length()>0?" · ":"").append(kn.glyph());}
        }
        if(earlier.length()>0){
            gap(face,10);TextView n=text("앞 레슨의 글자도 있어요 · 눌러 확인: "+earlier,13,GREEN,true);n.setGravity(Gravity.CENTER);n.setPadding(dp(16),dp(8),dp(16),dp(8));
            click(n,BG,14,LINE,()->showReadingHelp(e,index));face.addView(n);
        }
        c.addView(scroll(face),new LinearLayout.LayoutParams(-1,0,1));gap(c,10);
        LinearLayout tools=row();
        TextView help=button("발음·뜻 보기",false,()->{});
        help.setOnClickListener(v->{
            boolean reveal=reading.getVisibility()!=View.VISIBLE;
            reading.setVisibility(reveal?View.VISIBLE:View.INVISIBLE);meaning.setVisibility(reveal?View.VISIBLE:View.INVISIBLE);
            help.setText(reveal?"발음·뜻 숨기기":"발음·뜻 보기");
        });
        spread(tools,button("소리 듣기",false,()->say(e.ja)),help);
        c.addView(tools,new LinearLayout.LayoutParams(-1,dp(52)));gap(c,8);
        boolean last=k==words.size()-1;
        Runnable goNext=()->{if(last)continueAfter();else showReading(index,words,k+1);};
        c.addView(button(last?"마치기":"다음",true,goNext),new LinearLayout.LayoutParams(-1,dp(52)));
        show(c,goNext,k>0?()->showReading(index,words,k-1):null,null);
    }
    private void showReadingHelp(Reading.Entry word,int index){
        LinearLayout body=column();body.setPadding(dp(20),dp(12),dp(20),dp(12));
        for(String need:Reading.needs(word.ja)){
            int at=Curriculum.stepOf(need);
            if(at<0||at==index||progress.isDone(lessonKey(at)))continue;
            Kana k=Kana.byId(need);
            put(body,button(k.glyph()+" · "+k.ko+"  듣기",false,()->say(k.audio())),8);
        }
        new android.app.AlertDialog.Builder(this).setTitle("앞에서 배우는 글자").setView(scroll(body)).setPositiveButton("읽기 계속",null).show();
    }

    // ---- reading rules: explanation, minimal pairs, then a two-choice listening drill ----
    private View wordTile(Rules.Item it){
        LinearLayout t=column();t.setGravity(Gravity.CENTER);t.setPadding(dp(6),dp(10),dp(6),dp(10));
        TextView ja=text(it.ja,24,INK,true);ja.setGravity(Gravity.CENTER);ja.setTextLocale(java.util.Locale.JAPAN);t.addView(ja);gap(t,4);
        TextView r=text(it.reading,13,MUTED,false);r.setGravity(Gravity.CENTER);t.addView(r);gap(t,2);
        TextView m=text(it.meaning,14,GREEN,true);m.setGravity(Gravity.CENTER);t.addView(m);
        click(t,BG,16,LINE,()->say(it.ja));return t;
    }
    private void showRule(int index){
        Rules.Rule r=Curriculum.get(index).rule;
        bar.setVisibility(View.GONE);content.removeAllViews();if(speech!=null)speech.stop();
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        c.addView(header(lessonName(index)),new LinearLayout.LayoutParams(-1,dp(36)));
        LinearLayout body=column();
        LinearLayout explain=column();explain.setPadding(dp(18),dp(16),dp(18),dp(16));explain.setBackground(shape(SAGE,18,0));
        for(int i=0;i<r.lines.size();i++){if(i>0)gap(explain,8);explain.addView(text(r.lines.get(i),16,INK,i==0));}
        put(body,explain,0);
        TextView pl=text("소리 비교 · 눌러서 듣기",13,MUTED,true);put(body,pl,16);
        for(Rules.Pair pr:r.pairs){LinearLayout row=row();spread(row,wordTile(pr.a),wordTile(pr.b));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);body.addView(row,lp);}
        TextView el=text("더 들어 보기",13,MUTED,true);put(body,el,16);
        LinearLayout ex=row();View[] tiles=new View[r.examples.size()];for(int i=0;i<tiles.length;i++)tiles[i]=wordTile(r.examples.get(i));spread(ex,tiles);
        LinearLayout.LayoutParams elp=new LinearLayout.LayoutParams(-1,-2);elp.topMargin=dp(8);body.addView(ex,elp);
        c.addView(scroll(body),new LinearLayout.LayoutParams(-1,0,1));gap(c,10);
        c.addView(button("구별해 보기",true,()->startRuleQuiz(index)),new LinearLayout.LayoutParams(-1,dp(52)));
        show(c,()->startRuleQuiz(index),null,null);
    }
    private void startRuleQuiz(int index){
        Rules.Rule r=Curriculum.get(index).rule;
        beginPairQuiz(r.title+" 구별",Rules.questions(r,6,random),(right,total)->{
            int percent=percent(right,total);boolean pass=percent>=PASS_LESSON;
            if(pass){progress.markDone(lessonKey(index));save();}
            showResult(pass?"규칙 익힘":"한 번 더 들어 볼까요?",percent,pass?"다음 레슨으로 가요.":"설명과 소리 비교를 다시 보고 해 봐요.",pass,()->{if(pass)continueAfter();else showRule(index);},()->showRule(index));
        });
    }

    // two-choice listening quiz for rule pairs (also the last part of the Lv 0 check)
    private List<Rules.Question> pairQs;
    private int pairPos,pairCorrect,pairBase;
    private String pairTitle;
    private QuizDone pairDone;
    private void beginPairQuiz(String title,List<Rules.Question> qs,QuizDone done){
        pairQs=new ArrayList<>(qs);pairPos=0;pairCorrect=0;pairBase=qs.size();pairTitle=title;pairDone=done;bar.setVisibility(View.GONE);showPair();
    }
    private void showPair(){
        content.removeAllViews();answered=false;quizNext=null;
        Rules.Question q=pairQs.get(pairPos);
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        c.addView(header(pairTitle+(q.retry?" · 다시 확인  ":"  ")+(pairPos+1)+" / "+pairQs.size()),new LinearLayout.LayoutParams(-1,dp(36)));
        LinearLayout body=column();
        LinearLayout prompt=column();prompt.setGravity(Gravity.CENTER);prompt.setBackground(shape(SAGE,24,0));
        TextView ask=text("소리를 듣고 단어를 고르세요",18,INK,true);ask.setGravity(Gravity.CENTER);prompt.addView(ask);gap(prompt,16);
        prompt.addView(button("다시 듣기",false,()->say(q.heard().ja)),new LinearLayout.LayoutParams(dp(180),dp(52)));
        prompt.setMinimumHeight(dp(180));body.addView(prompt,new LinearLayout.LayoutParams(-1,-2));gap(body,12);
        final TextView[] tiles=new TextView[2];
        LinearLayout r=row();
        for(int i=0;i<2;i++){
            final int choice=i;TextView o=text(q.pair.side(i).ja,30,INK,true);o.setGravity(Gravity.CENTER);o.setTextLocale(java.util.Locale.JAPAN);o.setPadding(dp(6),dp(10),dp(6),dp(10));
            click(o,BG,18,LINE,()->pairAnswer(q,choice,tiles,c));tiles[i]=o;
        }
        spread(r,tiles[0],tiles[1]);body.addView(r,new LinearLayout.LayoutParams(-1,dp(110)));
        c.addView(scroll(body),new LinearLayout.LayoutParams(-1,0,1));
        show(c,()->{if(quizNext!=null)quizNext.run();},null,null);
        say(q.heard().ja);
    }
    private void pairAnswer(Rules.Question q,int choice,TextView[] tiles,LinearLayout panel){
        if(answered)return;answered=true;
        boolean right=choice==q.answer;
        if(!q.retry){if(right)pairCorrect++;else pairQs.add(q.again());}
        for(int i=0;i<2;i++){
            Rules.Item it=q.pair.side(i);tiles[i].setTextSize(20);tiles[i].setText((i==q.answer?"○ ":i==choice?"× ":"")+it.ja+"\n"+it.reading+" · "+it.meaning);
            if(i==q.answer)click(tiles[i],RIGHT,18,GREEN,()->{});else if(i==choice)click(tiles[i],WRONG,18,LINE,()->{});
        }
        if(!right)say(q.heard().ja);
        boolean last=pairPos==pairQs.size()-1;
        Runnable go=()->{
            if(quizNext==null)return;quizNext=null;
            if(last){QuizDone d=pairDone;pairQs=null;d.finish(pairCorrect,pairBase);}else{pairPos++;showPair();}
        };
        quizNext=go;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.topMargin=dp(8);panel.addView(button(last?"결과 보기":"다음",true,go),lp);
    }

    /** Plays a clip at the common speed setting: normal or 0.8x (same voice, same pitch). */
    private boolean slowMode;
    private void say(String text){speech.speak(text,slowMode);}
    /** Screen title with the small shared speed control on the right. */
    private View header(String title){
        FrameLayout f=new FrameLayout(this);
        TextView t=text(title,14,MUTED,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(86),0,dp(86),0);t.setSingleLine(true);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        f.addView(t,new FrameLayout.LayoutParams(-1,-1));
        final TextView chip=text("",12,GREEN,true);chip.setGravity(Gravity.CENTER);chip.setPadding(dp(10),0,dp(10),0);
        final Runnable[] paint=new Runnable[1];
        paint[0]=()->{chip.setText(slowMode?"속도 천천히":"속도 보통");chip.setTextColor(slowMode?Color.WHITE:GREEN);
            click(chip,slowMode?GREEN:BG,14,LINE,()->{slowMode=!slowMode;prefs.edit().putBoolean("slow",slowMode).apply();paint[0].run();});};
        paint[0].run();
        f.addView(chip,new FrameLayout.LayoutParams(-2,dp(30),Gravity.END|Gravity.CENTER_VERTICAL));
        return f;
    }

    // ---- writing practice: finger drawing, self-assessed ----
    private static final int WRITE_ROUND=10;
    private TextView small(String label,Runnable action){
        TextView b=text(label,14,GREEN,true);b.setGravity(Gravity.CENTER);b.setPadding(dp(6),dp(6),dp(6),dp(6));click(b,BG,22,LINE,action);return b;
    }
    private TextView toggle(String name,boolean initial,Flag change){
        final boolean[] on={initial};
        final TextView t=small(name+(initial?" 끄기":" 켜기"),()->{});
        click(t,BG,22,LINE,()->{on[0]=!on[0];t.setText(name+(on[0]?" 끄기":" 켜기"));change.set(on[0]);});
        return t;
    }
    private void spread(LinearLayout r,View... items){
        for(int i=0;i<items.length;i++){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(i>0)lp.leftMargin=dp(8);r.addView(items[i],lp);}
    }
    private List<Kana> learnedKana(int script){
        List<Kana> out=new ArrayList<>();
        for(Curriculum.Step st:Curriculum.steps())if(!st.isRule()&&st.script==script&&progress.isDone(st.key()))out.addAll(st.kana());
        return out;
    }
    private void startWriting(int script){
        List<Kana> pool=learnedKana(script);
        if(pool.isEmpty())pool=new ArrayList<>(Kana.all(script));
        java.util.Collections.shuffle(pool,random);
        writeStep(new WritingSession(pool.subList(0,Math.min(WRITE_ROUND,pool.size()))),0);
    }
    /** Free practice inside a lesson: swipe or button moves to the next sound of the same lesson. */
    private void writeSound(int index,List<Kana> sounds,int k){
        showWrite("써 보기  "+(k+1)+" / "+sounds.size(),sounds.get(k),true,null,()->showSound(index,sounds,k),
            k<sounds.size()-1?()->writeSound(index,sounds,k+1):null,k>0?()->writeSound(index,sounds,k-1):null);
    }
    private void writeStep(WritingSession session,int i){
        if(i>=session.targets.size()){
            backAction=null;
            String score=session.assessed()==0?"평가 없음":percent(session.correct(),session.assessed())+"%";
            String note="평가 "+session.assessed()+"개 · 건너뜀 "+session.skipped()+"개\n쓰기 평가는 읽기·듣기 복습과 별도로 저장해요.";
            showResult("쓰기 연습 끝",score,note,true,()->showTab(1),null);
            return;
        }
        Kana k=session.targets.get(i);
        showWrite("글자 쓰기  "+(i+1)+" / "+session.targets.size()+(session.recorded(i)?" · 기록 완료":""),k,false,res->{
            if(res==2){writeStep(session,i);return;}
            if(session.record(i,res)){progress.answerWrite(k.id(),res==0,Progress.today());save();}
            writeStep(session,i+1);
        },()->showTab(1),
            ()->writeStep(session,i+1),i>0?()->writeStep(session,i-1):null);
    }
    /** rate==null: free practice with a back button. Otherwise the learner rates the result. */
    private void showWrite(String title,Kana kana,boolean guide,Rate rate,Runnable back,Runnable next,Runnable prev){
        bar.setVisibility(View.GONE);content.removeAllViews();backAction=back;if(speech!=null)speech.stop();
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        c.addView(header(title),new LinearLayout.LayoutParams(-1,dp(36)));
        TextView sound=text(kana.ko,34,INK,true);sound.setGravity(Gravity.CENTER);c.addView(sound,new LinearLayout.LayoutParams(-1,-2));
        TextView sub=text((kana.script==Kana.KATAKANA?"가타카나":"히라가나")+" · "+kana.group,14,MUTED,false);sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2);slp.topMargin=dp(4);slp.bottomMargin=dp(10);c.addView(sub,slp);
        final WritingPad pad=new WritingPad(this);pad.setGlyph(kana.glyph());pad.setShowGuide(guide);
        pad.setMinimumHeight(dp(200));
        c.addView(pad,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout r1=row();spread(r1,small("되돌리기",pad::undo),small("전체 지우기",pad::clear),small("소리 듣기",()->say(kana.audio())));
        LinearLayout.LayoutParams l1=new LinearLayout.LayoutParams(-1,dp(44));l1.topMargin=dp(10);c.addView(r1,l1);
        LinearLayout r2=row();spread(r2,toggle("안내 글자",guide,pad::setShowGuide),toggle("정답 겹쳐 보기",false,pad::setShowAnswer));
        LinearLayout.LayoutParams l2=new LinearLayout.LayoutParams(-1,dp(44));l2.topMargin=dp(8);c.addView(r2,l2);
        if(rate==null){
            LinearLayout r3=row();
            spread(r3,navButton("이전",prev,true,false),button("돌아가기",false,()->{backAction=null;back.run();}),navButton("다음",next,true,true));
            LinearLayout.LayoutParams l3=new LinearLayout.LayoutParams(-1,dp(52));l3.topMargin=dp(10);c.addView(r3,l3);
        }else{
            LinearLayout rn=row();spread(rn,navButton("이전 글자",prev,false,false),navButton("다음 글자 (건너뛰기)",next,false,false));
            LinearLayout.LayoutParams ln=new LinearLayout.LayoutParams(-1,dp(44));ln.topMargin=dp(8);c.addView(rn,ln);
            TextView hint=text("맞음·애매함은 글자마다 한 번만 기록해요. 다시 쓰기는 기록 없이 연습해요.",13,MUTED,false);hint.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams hlp=new LinearLayout.LayoutParams(-1,-2);hlp.topMargin=dp(10);c.addView(hint,hlp);
            LinearLayout r3=row();spread(r3,button("맞음",true,()->rate.done(0)),button("애매함",false,()->rate.done(1)),button("다시 쓰기",false,()->rate.done(2)));
            LinearLayout.LayoutParams l3=new LinearLayout.LayoutParams(-1,dp(52));l3.topMargin=dp(6);c.addView(r3,l3);
        }
        // No swipe here: one finger belongs to the pen, so moving between letters uses the buttons.
        show(scroll(c),null,null,null);
    }
    /** Previous/next button; without an action (first or last letter) it is shown dimmed and does nothing. */
    private TextView navButton(String label,Runnable action,boolean big,boolean primary){
        if(action!=null)return big?button(label,primary,action):small(label,action);
        TextView t=text(label,big?17:14,LINE,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(6),dp(6),dp(6),dp(6));t.setBackground(shape(BG,big?26:22,LINE));return t;
    }

    // ---- review and Lv 0 check ----
    private void startReview(){
        List<Kana> targets=new ArrayList<>(),pool=new ArrayList<>();
        for(String id:progress.due(Progress.today(),REVIEW_ROUND)){Kana k=Kana.byId(id);if(k!=null)targets.add(k);}
        if(targets.isEmpty()){showTab(tab);return;}
        for(Kana k:targets)pool.addAll(Kana.upTo(k.script,Kana.lessonCount()-1));
        beginQuiz("복습",Quiz.build(targets,pool,targets.size(),random),(right,total)->showResult("복습 끝",percent(right,total),"틀린 글자는 내일 다시 나와요. 하루에 여러 번 맞혀도 복습 간격은 하루에 한 번만 늘어요.",true,()->showTab(0),null));
    }
    private void startCheck(){
        // Balanced: weak letters first, then basic / voiced / contracted 2:1:1, plus one question per reading rule.
        List<Kana> all=new ArrayList<>(Kana.all(Kana.HIRAGANA));all.addAll(Kana.all(Kana.KATAKANA));
        List<Kana> targets=Quiz.checkTargets(progress.weak(8),CHECK_QUESTIONS,4,random);
        beginQuiz("Lv 0 점검",Quiz.build(targets,all,CHECK_QUESTIONS,random),(r1,t1)->
            beginPairQuiz("Lv 0 점검 · 읽기 규칙",Rules.checkQuestions(random),(r2,t2)->{
                int percent=percent(r1+r2,t1+t2);boolean pass=percent>=PASS_CHECK;if(pass){progress.markDone(GATE);save();}
                showResult(pass?"Lv 0 통과":"조금 더 연습해요",percent,pass?"Lv 1은 다음 업데이트에서 열려요.":"복습을 하고 다시 도전해 보세요.",pass,()->showTab(0),pass?null:this::startCheck);
            }));
    }

    // ---- quiz engine ----
    private void beginQuiz(String title,List<Quiz.Question> list,QuizDone done){
        questions=list;position=0;correct=0;quizBase=list.size();quizTitle=title;onDone=done;bar.setVisibility(View.GONE);showQuestion();
    }
    private void showQuestion(){
        content.removeAllViews();answered=false;quizNext=null;
        Quiz.Question q=questions.get(position);
        LinearLayout c=column();c.setPadding(0,dp(8),0,dp(12));
        c.addView(header(quizTitle+(q.retry?" · 다시 확인  ":"  ")+(position+1)+" / "+questions.size()),new LinearLayout.LayoutParams(-1,dp(36)));
        LinearLayout body=column();quizPanel=body;
        LinearLayout prompt=column();prompt.setGravity(Gravity.CENTER);prompt.setBackground(shape(SAGE,24,0));
        if(q.type==Quiz.LISTEN){
            TextView ask=text("소리를 듣고 글자를 고르세요",18,INK,true);ask.setGravity(Gravity.CENTER);prompt.addView(ask);gap(prompt,16);
            prompt.addView(button("다시 듣기",false,()->say(q.kana.audio())),new LinearLayout.LayoutParams(dp(180),dp(52)));
        }else{
            TextView ask=text("이 글자의 소리는?",16,MUTED,true);ask.setGravity(Gravity.CENTER);prompt.addView(ask);gap(prompt,8);
            TextView glyph=text(q.kana.glyph(),84,GREEN,true);glyph.setGravity(Gravity.CENTER);glyph.setTextLocale(java.util.Locale.JAPAN);prompt.addView(glyph);
        }
        prompt.setMinimumHeight(dp(180));body.addView(prompt,new LinearLayout.LayoutParams(-1,-2));gap(body,12);
        final List<TextView> choices=new ArrayList<>();
        LinearLayout[] rows={row(),row()};
        for(int i=0;i<q.options.size();i++){
            final int choice=i;TextView o=text(q.options.get(i),q.type==Quiz.LISTEN?34:26,INK,true);o.setGravity(Gravity.CENTER);
            if(q.type==Quiz.LISTEN)o.setTextLocale(java.util.Locale.JAPAN);
            click(o,BG,18,LINE,()->answer(q,choice,choices));choices.add(o);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(72),1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));rows[i/2].addView(o,lp);
        }
        body.addView(rows[0],new LinearLayout.LayoutParams(-1,-2));body.addView(rows[1],new LinearLayout.LayoutParams(-1,-2));
        c.addView(scroll(body),new LinearLayout.LayoutParams(-1,0,1));
        quizFooter=column();c.addView(quizFooter,new LinearLayout.LayoutParams(-1,-2));
        show(c,()->{if(quizNext!=null)quizNext.run();},null,null);
        if(q.type==Quiz.LISTEN)say(q.kana.audio());
    }
    private void answer(Quiz.Question q,int choice,List<TextView> choices){
        if(answered)return;answered=true;
        boolean right=choice==q.answer;
        if(!q.retry){
            if(right)correct++;
            progress.answer(q.kana.id(),right,Progress.today());save();
            if(!right)questions.add(q.again());
        }
        for(int i=0;i<choices.size();i++){
            // Marks as well as colours, so right and wrong never rely on colour alone.
            if(i==q.answer){click(choices.get(i),RIGHT,18,GREEN,()->{});choices.get(i).setText("○ "+q.options.get(i));}
            else if(i==choice){click(choices.get(i),WRONG,18,LINE,()->{});choices.get(i).setText("× "+q.options.get(i));}
        }
        if(!right)say(q.kana.audio());
        LinearLayout parent=quizPanel;
        boolean last=position==questions.size()-1;
        Runnable go=()->{
            if(quizNext==null)return;quizNext=null;
            if(last){List<Quiz.Question> done=questions;questions=null;onDone.finish(correct,quizBase);}else{position++;showQuestion();}
        };
        quizNext=go;
        TextView next=button(last?"결과 보기":"다음",true,go);
        if(!right){
            // Compare only when the learner actually picked the other letter of a look-alike pair.
            String picked=q.options.get(choice);Kana chosen=null;
            for(Kana k:Kana.all(q.kana.script))if((q.type==Quiz.LISTEN?k.glyph():k.ko).equals(picked)&&Confusables.hint(q.kana,k)!=null){chosen=k;break;}
            if(chosen!=null){
                LinearLayout cmp=row();spread(cmp,glyphTile(q.kana,"정답"),glyphTile(chosen,"고른 글자"));
                LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,-2);clp.topMargin=dp(8);parent.addView(cmp,clp);
                TextView h=text("여기를 보세요: "+Confusables.hint(q.kana,chosen),14,INK,false);h.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams hlp=new LinearLayout.LayoutParams(-1,-2);hlp.topMargin=dp(6);parent.addView(h,hlp);
            }
        }
        Words.Word example=Words.of(q.kana);
        if(example!=null){
            TextView ex=text("예: "+example.ja+" ("+example.reading+") · "+example.meaning,14,MUTED,false);ex.setGravity(Gravity.CENTER);ex.setTextLocale(java.util.Locale.JAPAN);
            LinearLayout.LayoutParams elp=new LinearLayout.LayoutParams(-1,-2);elp.topMargin=dp(8);parent.addView(ex,elp);
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.topMargin=dp(8);quizFooter.addView(next,lp);
    }
    private View glyphTile(Kana k,String label){
        LinearLayout t=column();t.setGravity(Gravity.CENTER);t.setPadding(dp(6),dp(6),dp(6),dp(6));t.setBackground(shape(BG,16,LINE));
        TextView g=text(k.glyph(),40,GREEN,true);g.setGravity(Gravity.CENTER);g.setTextLocale(java.util.Locale.JAPAN);t.addView(g);
        TextView l=text(label.isEmpty()?k.ko:label+" · "+k.ko,13,MUTED,true);l.setGravity(Gravity.CENTER);t.addView(l);return t;
    }
    private void showResult(String title,int percent,String note,boolean good,Runnable next,Runnable again){
        showResult(title,percent+"%",note,good,next,again);
    }
    private void showResult(String title,String score,String note,boolean good,Runnable next,Runnable again){
        if(speech!=null)speech.stop();
        content.removeAllViews();
        LinearLayout c=column();c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(0,dp(8),0,dp(12));
        LinearLayout face=column();face.setGravity(Gravity.CENTER);face.setPadding(dp(16),dp(16),dp(16),dp(16));face.setBackground(shape(good?RIGHT:SAGE,24,0));
        TextView t=text(title,26,INK,true);t.setGravity(Gravity.CENTER);face.addView(t);gap(face,10);
        TextView p=text(score,56,GREEN,true);p.setGravity(Gravity.CENTER);face.addView(p);gap(face,10);
        TextView n=text(note,15,MUTED,false);n.setGravity(Gravity.CENTER);face.addView(n);
        c.addView(scroll(face),new LinearLayout.LayoutParams(-1,0,1));gap(c,12);
        if(again!=null){c.addView(button("다시 하기",false,again),new LinearLayout.LayoutParams(-1,dp(52)));gap(c,8);}
        c.addView(button(good?"계속":"돌아가기",true,next),new LinearLayout.LayoutParams(-1,dp(52)));
        content.addView(c,new LinearLayout.LayoutParams(-1,-1));
    }
}
