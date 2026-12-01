package kr.travel.hitokoto;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.media.Image;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.Size;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.content.Intent;
import android.net.Uri;
import android.widget.EditText;

/**
 * In-app camera translation. Default: aim, press "찍어서 번역", and that one frame is read once (ML Kit
 * Japanese text recognition on the phone), translated to Korean offline (ML Kit, ~30 MB model downloaded
 * once) and held still with the Korean drawn over the text, so a shaking hand no longer re-translates.
 * The frame lives only in memory until "다시 찍기"; nothing is stored or uploaded. Optional "실시간" mode
 * re-reads the live camera every 0.6 s. A line can be saved to "카메라로 저장한 문장" for study.
 */
public final class CameraTranslateActivity extends ComponentActivity {
    private static final int CAMERA_REQUEST=11,BG=Color.rgb(246,243,236),INK=Color.rgb(30,43,35),GREEN=Color.rgb(29,85,69),LINE=Color.rgb(213,213,197);
    private static final long FRAME_GAP_MS=600;
    static final String SAVED_KEY="camera_saved";

    private PreviewView preview;
    private Overlay overlay;
    private ImageView still;
    private TextView status,freezeButton,liveButton;
    private LinearLayout listPanel,listBody;
    private ExecutorService analysisThread;
    private TextRecognizer recognizer;
    private Translator translator;
    private volatile boolean busy,frozen;
    private long lastFrame;
    private boolean modelReady,modelFailed,liveMode;
    /** Bumped on every capture and on "다시 찍기", so a late result from an old capture is ignored. */
    private int captureId;
    /** Claude-smoothed Korean for the current capture (ja → ko) and its one-line note; cleared on "다시 찍기". */
    private final Map<String,String> polished=new java.util.HashMap<>();
    private String polishNote="";
    private ExecutorService network;
    private TextView modeChip,claudeButton;
    private final Map<String,String> translations=new LinkedHashMap<String,String>(64,0.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>300;}
    };
    private final Set<String> pending=new HashSet<>();
    private List<Line> lines=new ArrayList<>();
    private int imageWidth,imageHeight;

    static final class Line {
        final String ja;final Rect box;
        Line(String ja,Rect box){this.ja=ja;this.box=box;}
    }

    private int dp(float v){return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,v,getResources().getDisplayMetrics()));}
    private GradientDrawable shape(int fill,float radius,int stroke){
        GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));if(stroke!=0)g.setStroke(dp(1),stroke);return g;
    }
    private TextView button(String label,boolean primary,Runnable action){
        TextView b=new TextView(this);b.setText(label);b.setTextSize(16);b.setGravity(Gravity.CENTER);b.setTypeface(b.getTypeface(),android.graphics.Typeface.BOLD);
        b.setTextColor(primary?Color.WHITE:GREEN);b.setBackground(shape(primary?GREEN:BG,26,primary?0:LINE));b.setPadding(dp(12),0,dp(12),0);
        b.setOnClickListener(v->action.run());return b;
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);
        preview=new PreviewView(this);preview.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        // TextureView mode: getBitmap() of exactly what is on screen, used for "찍어서 번역".
        preview.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        root.addView(preview,new FrameLayout.LayoutParams(-1,-1));
        still=new ImageView(this);still.setScaleType(ImageView.ScaleType.FIT_XY);still.setVisibility(View.GONE);
        root.addView(still,new FrameLayout.LayoutParams(-1,-1));
        overlay=new Overlay(this);root.addView(overlay,new FrameLayout.LayoutParams(-1,-1));

        // Controls sit inside the system-bar insets; the camera image stays full screen behind them.
        final FrameLayout chrome=new FrameLayout(this);root.addView(chrome,new FrameLayout.LayoutParams(-1,-1));
        status=new TextView(this);status.setTextSize(14);status.setTextColor(INK);status.setGravity(Gravity.CENTER);status.setPadding(dp(14),dp(8),dp(14),dp(8));
        status.setBackground(shape(Color.argb(235,246,243,236),18,0));
        FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);sp.topMargin=dp(12);sp.leftMargin=dp(16);sp.rightMargin=dp(16);
        chrome.addView(status,sp);
        modeChip=new TextView(this);modeChip.setTextSize(12);modeChip.setGravity(Gravity.CENTER);modeChip.setPadding(dp(10),dp(6),dp(10),dp(6));
        modeChip.setTypeface(modeChip.getTypeface(),android.graphics.Typeface.BOLD);modeChip.setOnClickListener(v->showKeyDialog());
        FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);mp.topMargin=dp(56);mp.rightMargin=dp(16);
        chrome.addView(modeChip,mp);paintMode();

        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(LinearLayout.VERTICAL);
        listPanel=new LinearLayout(this);listPanel.setOrientation(LinearLayout.VERTICAL);listPanel.setBackground(shape(BG,18,0));listPanel.setPadding(dp(12),dp(10),dp(12),dp(10));listPanel.setVisibility(View.GONE);
        LinearLayout head=new LinearLayout(this);head.setOrientation(LinearLayout.HORIZONTAL);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView listTitle=new TextView(this);listTitle.setText("문장을 누르면 저장·복사할 수 있어요");listTitle.setTextSize(13);listTitle.setTextColor(Color.rgb(110,110,100));
        head.addView(listTitle,new LinearLayout.LayoutParams(0,-2,1));
        claudeButton=button("Claude로 다듬기",false,this::sendToClaudeApp);claudeButton.setTextSize(13);
        head.addView(claudeButton,new LinearLayout.LayoutParams(-2,dp(36)));
        listPanel.addView(head);
        paintMode();
        ScrollView scroll=new ScrollView(this);listBody=new LinearLayout(this);listBody.setOrientation(LinearLayout.VERTICAL);scroll.addView(listBody);
        listPanel.addView(scroll,new LinearLayout.LayoutParams(-1,dp(220)));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);bottom.addView(listPanel,lp);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        // Inside 여행 한마디 the first button closes the screen; the stand-alone app has no other screen, so it shows the saved list.
        TextView close=standalone()?button("저장 목록",false,this::showSaved):button("닫기",false,this::finish);
        liveMode=getSharedPreferences("learn",MODE_PRIVATE).getBoolean("camera_live",false);
        liveButton=button("",false,this::toggleLive);paintLive();
        freezeButton=button("찍어서 번역",true,this::toggleFreeze);
        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(52),1);a.rightMargin=dp(8);row.addView(close,a);
        LinearLayout.LayoutParams b2=new LinearLayout.LayoutParams(0,dp(52),1);b2.rightMargin=dp(8);row.addView(liveButton,b2);
        row.addView(freezeButton,new LinearLayout.LayoutParams(0,dp(52),2));
        bottom.addView(row);
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);bp.leftMargin=dp(16);bp.rightMargin=dp(16);bp.bottomMargin=dp(16);
        chrome.addView(bottom,bp);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            int l,t,r,b;
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());l=bars.left;t=bars.top;r=bars.right;b=bars.bottom;}
            else{l=insets.getSystemWindowInsetLeft();t=insets.getSystemWindowInsetTop();r=insets.getSystemWindowInsetRight();b=insets.getSystemWindowInsetBottom();}
            chrome.setPadding(l,t,r,b);return insets;
        });
        setContentView(root);

        recognizer=TextRecognition.getClient(new JapaneseTextRecognizerOptions.Builder().build());
        translator=Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.JAPANESE).setTargetLanguage(TranslateLanguage.KOREAN).build());
        analysisThread=Executors.newSingleThreadExecutor();network=Executors.newSingleThreadExecutor();
        setStatus("번역 준비 중… (처음 한 번 약 30MB를 받아요)");
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
            .addOnSuccessListener(v->{modelReady=true;if(!frozen)setStatus(idleHint());for(Line l:lines)translate(l.ja);overlay.invalidate();})
            .addOnFailureListener(e->{modelFailed=true;setStatus("번역 자료를 받지 못했어요. 인터넷에 연결한 뒤 다시 열어 주세요. (글자 인식만 됩니다)");});

        if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)startCamera();
        else requestPermissions(new String[]{Manifest.permission.CAMERA},CAMERA_REQUEST);
    }

    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code!=CAMERA_REQUEST)return;
        if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startCamera();
        else setStatus("카메라 권한이 있어야 쓸 수 있어요. 설정 > 애플리케이션 > 여행 한마디 > 권한에서 허용할 수 있어요.");
    }

    private void setStatus(String text){status.setText(text);}
    private boolean standalone(){return !getPackageName().equals("kr.travel.hitokoto");}
    private void showSaved(){
        final SharedPreferences prefs=getSharedPreferences("learn",MODE_PRIVATE);
        SavedSentences saved=SavedSentences.parse(prefs.getString(SAVED_KEY,""));
        if(saved.size()==0){Toast.makeText(this,"아직 저장한 문장이 없어요. 찍은 뒤 문장을 눌러 저장해요.",Toast.LENGTH_LONG).show();return;}
        StringBuilder b=new StringBuilder();
        for(SavedSentences.Item i:saved.items())b.append(i.ja).append("\n").append(i.ko.isEmpty()?"(번역 없음)":i.ko).append("\n\n");
        final String all=b.toString().trim();
        new AlertDialog.Builder(this).setTitle("저장한 문장 ("+saved.size()+")").setMessage(all)
            .setPositiveButton("복사",(d,w)->{((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("저장한 문장",all));Toast.makeText(this,"복사했어요",Toast.LENGTH_SHORT).show();})
            .setNeutralButton("모두 지우기",(d,w)->new AlertDialog.Builder(this).setMessage("저장한 문장을 모두 지울까요?")
                .setPositiveButton("지우기",(d2,w2)->prefs.edit().remove(SAVED_KEY).apply()).setNegativeButton("취소",null).show())
            .setNegativeButton("닫기",null).show();
    }
    private String idleHint(){return liveMode?"실시간 번역 중 · 고정하려면 '찍어서 번역'":"글자를 화면에 맞추고 '찍어서 번역'을 누르세요";}
    private void paintLive(){liveButton.setText(liveMode?"실시간 켬":"실시간 끔");}
    private void toggleLive(){
        liveMode=!liveMode;getSharedPreferences("learn",MODE_PRIVATE).edit().putBoolean("camera_live",liveMode).apply();paintLive();
        if(!frozen){lines=new ArrayList<>();overlay.invalidate();setStatus(idleHint());}
    }

    private void startCamera(){
        ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
        future.addListener(()->{
            try{
                ProcessCameraProvider provider=future.get();
                // Same 16:9 aspect for preview and analysis so the boxes line up with what is on screen.
                ResolutionSelector selector=new ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(new ResolutionStrategy(new Size(1280,720),ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                    .build();
                Preview p=new Preview.Builder().setResolutionSelector(selector).build();
                p.setSurfaceProvider(preview.getSurfaceProvider());
                ImageAnalysis analysis=new ImageAnalysis.Builder().setResolutionSelector(selector).setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
                analysis.setAnalyzer(analysisThread,this::analyze);
                provider.unbindAll();
                provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,p,analysis);
            }catch(Exception e){setStatus("카메라를 열지 못했어요.");}
        },ContextCompat.getMainExecutor(this));
    }

    @ExperimentalGetImage
    private void analyze(ImageProxy proxy){
        long now=SystemClock.uptimeMillis();
        Image media=proxy.getImage();
        if(!liveMode||frozen||busy||media==null||now-lastFrame<FRAME_GAP_MS){proxy.close();return;}
        busy=true;lastFrame=now;
        int rotation=proxy.getImageInfo().getRotationDegrees();
        final int w=rotation%180==0?proxy.getWidth():proxy.getHeight(),h=rotation%180==0?proxy.getHeight():proxy.getWidth();
        recognizer.process(InputImage.fromMediaImage(media,rotation))
            .addOnSuccessListener(text->{if(liveMode&&!frozen)onText(text,w,h);})
            .addOnCompleteListener(task->{proxy.close();busy=false;});
    }

    private void onText(Text text,int w,int h){
        List<Line> found=new ArrayList<>();
        for(Text.TextBlock block:text.getTextBlocks()){
            Rect box=block.getBoundingBox();
            String ja=block.getText().replace("\n","").trim();
            if(box==null||!SavedSentences.hasJapanese(ja))continue;
            found.add(new Line(ja,box));
            translate(ja);
        }
        lines=found;imageWidth=w;imageHeight=h;
        if(!frozen&&(modelReady||modelFailed))setStatus(found.isEmpty()?idleHint():"고정해서 보려면 '찍어서 번역'");
        overlay.invalidate();
    }

    private void translate(String ja){
        if(!modelReady||translations.containsKey(ja)||pending.contains(ja))return;
        pending.add(ja);
        translator.translate(ja)
            .addOnSuccessListener(ko->{translations.put(ja,ko);overlay.invalidate();if(frozen)fillList();})
            .addOnCompleteListener(task->pending.remove(ja));
    }

    private void toggleFreeze(){
        if(!frozen){
            // Take exactly what is on screen now, read it once, and hold it still.
            Bitmap frame=preview.getBitmap();
            if(frame==null){setStatus("화면을 가져오지 못했어요. 잠시 뒤 다시 눌러 주세요.");return;}
            frozen=true;final int id=++captureId;
            still.setImageBitmap(frame);still.setVisibility(View.VISIBLE);
            lines=new ArrayList<>();imageWidth=frame.getWidth();imageHeight=frame.getHeight();overlay.invalidate();
            freezeButton.setText("다시 찍기");listBody.removeAllViews();listPanel.setVisibility(View.VISIBLE);
            setStatus("글자를 읽는 중…");
            recognizer.process(InputImage.fromBitmap(frame,0))
                .addOnSuccessListener(text->{
                    if(id!=captureId||!frozen)return;
                    onText(text,frame.getWidth(),frame.getHeight());fillList();
                    if(!lines.isEmpty()&&!apiKey().isEmpty()){polish(id);return;}
                    setStatus(lines.isEmpty()?"일본어를 찾지 못했어요. 글자를 더 크게 비추고 '다시 찍기'를 눌러 주세요."
                        :modelReady?"글자나 문장을 누르면 저장·복사할 수 있어요":modelFailed?"번역 자료가 없어 일본어만 보여요":"번역 준비 중…");
                })
                .addOnFailureListener(e->{if(id==captureId)setStatus("글자를 읽지 못했어요. '다시 찍기'를 눌러 주세요.");});
        }else{
            frozen=false;captureId++;still.setVisibility(View.GONE);still.setImageBitmap(null);polished.clear();polishNote="";
            lines=new ArrayList<>();freezeButton.setText("찍어서 번역");listPanel.setVisibility(View.GONE);
            setStatus(idleHint());
        }
        overlay.invalidate();
    }

    /** Claude-smoothed Korean when there is one, otherwise the on-device translation. */
    private String shown(String ja){String p=polished.get(ja);return p!=null&&!p.isEmpty()?p:translations.get(ja);}

    /** ①…⑳, then (21)… — the same mark on the picture and in the list. */
    static String mark(int i){return i<20?String.valueOf((char)(0x2460+i)):"("+(i+1)+")";}
    private String workspace(){return getSharedPreferences("learn",MODE_PRIVATE).getString(Polisher.WORKSPACE_PREF,"").trim();}
    private String apiKey(){return getSharedPreferences("learn",MODE_PRIVATE).getString(Polisher.KEY_PREF,"").trim();}
    private void paintMode(){
        boolean claude=!apiKey().isEmpty();
        modeChip.setText(claude?"번역: Claude 다듬기":"번역: 기본 (설정)");
        modeChip.setTextColor(claude?Color.WHITE:GREEN);modeChip.setBackground(shape(claude?GREEN:BG,16,claude?0:LINE));
        if(claudeButton!=null)claudeButton.setText(claude?"Claude 앱에서 더 묻기":"Claude로 다듬기");
    }
    private static String cleanKey(String raw){return raw==null?"":raw.replaceAll("\\s+","");}
    private void saveKey(String key,String ws){
        getSharedPreferences("learn",MODE_PRIVATE).edit().putString(Polisher.KEY_PREF,key).putString(Polisher.WORKSPACE_PREF,ws).apply();paintMode();
    }
    private String keyWarning(String key){
        if(key.isEmpty())return "키가 비어 있어요.";
        if(key.startsWith("sk-ant-admin"))return "관리자 키(sk-ant-admin)는 번역에 쓸 수 없어요. API Keys에서 일반 키를 만들어 주세요.";
        if(!key.startsWith("sk-ant-api")&&!key.startsWith("sk-ant-usr"))return "API 키는 보통 sk-ant-api(또는 sk-ant-usr)로 시작해요. 끝까지 복사됐는지 확인해 주세요.";
        return null;
    }
    private void showKeyDialog(){
        final EditText input=new EditText(this);input.setSingleLine(true);input.setHint("sk-ant-api…");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setText(apiKey());
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),dp(4),dp(20),0);
        box.addView(input,new LinearLayout.LayoutParams(-1,-2));
        final EditText wsInput=new EditText(this);wsInput.setSingleLine(true);wsInput.setHint("워크스페이스 ID (sk-ant-usr 키일 때만, wrkspc_…)");wsInput.setText(workspace());wsInput.setTextSize(14);
        box.addView(wsInput,new LinearLayout.LayoutParams(-1,-2));
        TextView create=new TextView(this);create.setText("키 만들기 (console.anthropic.com → API Keys) ›");create.setTextColor(GREEN);create.setTextSize(14);create.setPadding(0,dp(10),0,dp(4));
        create.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://console.anthropic.com/settings/keys")));}catch(RuntimeException e){Toast.makeText(this,"브라우저를 열지 못했어요",Toast.LENGTH_SHORT).show();}});
        box.addView(create);
        final AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Claude로 번역 다듬기")
            .setMessage("Anthropic API 키를 넣으면, 찍을 때마다 인식한 일본어 글자(사진은 보내지 않음)를 Claude("+Polisher.MODEL+")에 보내 자연스러운 한국어로 다듬어 보여 줘요. "
                +"사용량만큼 요금이 나와요. 키는 이 폰에만 저장돼요.\n\n'연결 시험'은 키를 저장하고 아주 짧은 요청을 보내 결과를 그대로 보여 줘요.")
            .setView(box)
            .setPositiveButton("저장",null).setNeutralButton("연결 시험",null)
            .setNegativeButton("키 지우기",(d,w)->{getSharedPreferences("learn",MODE_PRIVATE).edit().remove(Polisher.KEY_PREF).remove(Polisher.WORKSPACE_PREF).apply();paintMode();})
            .create();
        dialog.setOnShowListener(d->{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String key=cleanKey(input.getText().toString());saveKey(key,cleanKey(wsInput.getText().toString()));
                String warn=keyWarning(key);
                Toast.makeText(this,warn!=null?warn:"저장했어요. 다음에 찍을 때부터 다듬어요.",Toast.LENGTH_LONG).show();
                dialog.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
                final String key=cleanKey(input.getText().toString());final String ws=cleanKey(wsInput.getText().toString());saveKey(key,ws);
                String warn=keyWarning(key);
                if(key.isEmpty()){Toast.makeText(this,"키를 먼저 붙여 넣어 주세요.",Toast.LENGTH_SHORT).show();return;}
                final AlertDialog wait=new AlertDialog.Builder(this).setMessage("Anthropic 서버에 연결해 보는 중…").setCancelable(false).show();
                final String prefix=warn==null?"":"주의: "+warn+"\n\n";
                network.execute(()->{
                    final String result=Polisher.check(key,ws);
                    runOnUiThread(()->{
                        wait.dismiss();
                        if(isFinishing())return;
                        new AlertDialog.Builder(this).setTitle("연결 시험 결과").setMessage(prefix+result+"\n\n키 앞부분: "+key.substring(0,Math.min(12,key.length()))+"… (길이 "+key.length()+"자)")
                            .setPositiveButton("확인",null).show();
                    });
                });
            });
        });
        dialog.show();
    }
    /** Option 2: smooth the whole capture in one Claude API call; on failure keep the on-device translation. */
    private void polish(final int id){
        final String key=apiKey();
        final List<String> ja=new ArrayList<>();for(Line l:lines)ja.add(l.ja);
        setStatus("Claude가 번역을 다듬는 중…");
        network.execute(()->{
            String error=null;Polisher.Result result=null;
            try{result=Polisher.polish(key,workspace(),ja);}catch(Exception e){error=e.getMessage();}
            final Polisher.Result r=result;final String err=error;
            runOnUiThread(()->{
                if(id!=captureId||!frozen)return;
                if(r!=null){
                    for(int i=0;i<ja.size()&&i<r.lines.size();i++)polished.put(ja.get(i),r.lines.get(i));
                    polishNote=r.note;setStatus(polishNote.isEmpty()?"Claude가 다듬은 번역이에요":polishNote);
                }else setStatus("다듬지 못했어요 ("+(err==null?"인터넷 확인":err)+") · 기본 번역을 보여 줘요");
                fillList();overlay.invalidate();
            });
        });
    }
    /** Option 1: hand the recognised Japanese to the Claude app with a request for a natural translation. */
    private void sendToClaudeApp(){
        if(lines.isEmpty()){Toast.makeText(this,"먼저 '찍어서 번역'으로 글자를 읽어 주세요",Toast.LENGTH_SHORT).show();return;}
        StringBuilder t=new StringBuilder("카메라로 찍은 일본어야. 직역하지 말고 자연스러운 한국어로 번역해 줘. 메뉴나 상품이면 무엇인지 짧게 설명하고, 읽는 법(히라가나)도 붙여 줘. 주문하거나 물어볼 때 쓸 일본어 한 문장도 알려 줘.\n\n");
        for(Line l:lines)t.append(l.ja).append("\n");
        Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,t.toString().trim());
        try{startActivity(new Intent(send).setPackage("com.anthropic.claude"));}
        catch(RuntimeException e){startActivity(Intent.createChooser(send,"Claude 앱에 보내기"));}
    }

    private void fillList(){
        listBody.removeAllViews();
        for(int n=0;n<lines.size();n++){
            final Line line=lines.get(n);
            String ko=shown(line.ja);
            TextView t=new TextView(this);t.setTextSize(15);t.setTextColor(INK);t.setPadding(dp(8),dp(8),dp(8),dp(8));
            t.setText(mark(n)+" "+line.ja+"\n"+(ko!=null?ko:(modelReady?"번역 중…":"(번역 자료 없음)")));
            t.setTextLocale(java.util.Locale.JAPAN);
            t.setOnClickListener(v->showLine(line));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(4);
            t.setBackground(shape(Color.WHITE,12,LINE));listBody.addView(t,lp);
        }
    }

    private void showLine(Line line){
        final String ko=shown(line.ja);
        new AlertDialog.Builder(this).setTitle(line.ja)
            .setMessage((ko!=null?ko:"아직 번역이 없어요.")+"\n\n기계 번역이라 어색할 수 있어요. "+(standalone()?"저장해 두면 '저장 목록'에서 다시 볼 수 있어요.":"저장해 두면 더보기 > 카메라로 저장한 문장에서 다시 보고, Claude 수업 요청문에도 들어가요."))
            .setPositiveButton("내 문장에 저장",(d,w)->save(line.ja,ko==null?"":ko))
            .setNeutralButton("복사",(d,w)->{
                ((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("일본어",line.ja+(ko!=null?"\n"+ko:"")));
                Toast.makeText(this,"복사했어요",Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("닫기",null).show();
    }

    private void save(String ja,String ko){
        SharedPreferences prefs=getSharedPreferences("learn",MODE_PRIVATE);
        SavedSentences saved=SavedSentences.parse(prefs.getString(SAVED_KEY,""));
        saved.add(ja,ko);prefs.edit().putString(SAVED_KEY,saved.serialize()).apply();
        Toast.makeText(this,"저장했어요 ("+saved.size()+"개)",Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy(){
        if(analysisThread!=null)analysisThread.shutdown();
        if(network!=null)network.shutdownNow();
        if(recognizer!=null)recognizer.close();
        if(translator!=null)translator.close();
        super.onDestroy();
    }

    /** Draws each recognised block's Korean translation over it; when frozen, a tap opens the line. */
    private final class Overlay extends View {
        private final Paint box=new Paint(Paint.ANTI_ALIAS_FLAG),edge=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint label=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final List<RectF> drawn=new ArrayList<>();
        Overlay(Context c){
            super(c);
            box.setColor(Color.argb(228,255,255,255));
            edge.setStyle(Paint.Style.STROKE);edge.setStrokeWidth(dp(1.5f));edge.setColor(GREEN);
            label.setColor(INK);label.setFakeBoldText(true);
        }
        private RectF map(Rect r){
            float vw=getWidth(),vh=getHeight();
            if(imageWidth==0||imageHeight==0)return new RectF(r);
            float scale=Math.max(vw/imageWidth,vh/imageHeight);
            float dx=(vw-imageWidth*scale)/2,dy=(vh-imageHeight*scale)/2;
            return new RectF(r.left*scale+dx,r.top*scale+dy,r.right*scale+dx,r.bottom*scale+dy);
        }
        @Override protected void onDraw(Canvas canvas){
            drawn.clear();
            float minSize=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,12,getResources().getDisplayMetrics());
            float maxSize=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,20,getResources().getDisplayMetrics());
            List<RectF> taken=new ArrayList<>();
            for(int n=0;n<lines.size();n++){
                Line line=lines.get(n);
                RectF r=map(line.box);drawn.add(r);
                String ko=shown(line.ja);
                String text=mark(n)+" "+(ko!=null?ko:line.ja);
                label.setColor(ko!=null?INK:Color.GRAY);
                // Vertical writing (tall, narrow block) cannot carry a Korean label over it.
                boolean vertical=r.height()>r.width()*1.3f;
                StaticLayout layout=null;float left=0,top=0;RectF bg=null;
                if(!vertical){
                    label.setTextSize(Math.max(minSize,Math.min(maxSize,r.height()*0.45f)));
                    int width=(int)Math.max(r.width(),dp(120));
                    width=(int)Math.min(width,getWidth()-Math.max(0,r.left)-dp(4));
                    if(width>=dp(40)){
                        layout=StaticLayout.Builder.obtain(text,0,text.length(),label,width).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(4).build();
                        left=Math.max(0,r.left);top=Math.max(0,Math.min(r.top,getHeight()-layout.getHeight()));
                        bg=new RectF(left-dp(4),top-dp(2),left+layout.getWidth()+dp(4),top+layout.getHeight()+dp(2));
                        for(RectF t:taken)if(RectF.intersects(t,bg)){layout=null;break;}
                    }
                }
                if(layout!=null){
                    canvas.drawRoundRect(bg,dp(6),dp(6),box);
                    if(frozen)canvas.drawRoundRect(bg,dp(6),dp(6),edge);
                    canvas.save();canvas.translate(left,top);layout.draw(canvas);canvas.restore();
                    taken.add(bg);
                }else{
                    // Outline the text and pin a numbered badge; the translation is in the list under the same number.
                    canvas.drawRoundRect(r,dp(4),dp(4),edge);
                    float radius=dp(13),cx=Math.max(radius,Math.min(getWidth()-radius,r.left)),cy=Math.max(radius,Math.min(getHeight()-radius,r.top));
                    Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);fill.setColor(GREEN);canvas.drawCircle(cx,cy,radius,fill);
                    Paint num=new Paint(Paint.ANTI_ALIAS_FLAG);num.setColor(Color.WHITE);num.setTextAlign(Paint.Align.CENTER);num.setFakeBoldText(true);
                    num.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,13,getResources().getDisplayMetrics()));
                    String nb=String.valueOf(n+1);canvas.drawText(nb,cx,cy-(num.ascent()+num.descent())/2,num);
                    taken.add(new RectF(cx-radius,cy-radius,cx+radius,cy+radius));
                }
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(!frozen||e.getActionMasked()!=MotionEvent.ACTION_UP)return frozen;
            for(int i=0;i<drawn.size()&&i<lines.size();i++)if(drawn.get(i).contains(e.getX(),e.getY())){showLine(lines.get(i));return true;}
            return true;
        }
    }
}
