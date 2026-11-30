package kr.travel.hitokoto;

import android.content.Context;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import java.io.File;

/**
 * Shadowing: record one short take of the learner's voice and play it back. A single file in the app's
 * cache, overwritten by each take and deleted on release. Nothing is uploaded anywhere.
 */
final class Shadow {
    static final int MAX_MS=6000;
    private final File file;
    private MediaRecorder recorder;
    private MediaPlayer player;
    /** Called on the main thread when recording stops by itself at MAX_MS. */
    Runnable onAutoStop;

    Shadow(Context context){file=new File(context.getCacheDir(),"shadow.m4a");}

    boolean recording(){return recorder!=null;}
    boolean hasTake(){return recorder==null&&file.exists()&&file.length()>0;}

    @SuppressWarnings("deprecation")
    boolean start(){
        stopPlaying();stop();
        if(file.exists())file.delete();
        MediaRecorder r=new MediaRecorder();
        try{
            r.setAudioSource(MediaRecorder.AudioSource.MIC);
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            r.setAudioSamplingRate(44100);r.setAudioEncodingBitRate(96000);
            r.setMaxDuration(MAX_MS);
            r.setOutputFile(file.getPath());
            r.setOnInfoListener((mr,what,extra)->{if(what==MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED){stop();if(onAutoStop!=null)onAutoStop.run();}});
            r.prepare();r.start();recorder=r;return true;
        }catch(Exception e){r.release();file.delete();return false;}
    }
    void stop(){
        MediaRecorder r=recorder;recorder=null;
        if(r==null)return;
        try{r.stop();}catch(RuntimeException e){file.delete();}
        r.release();
    }
    /** Plays the last take; done runs when it finishes (not when stopped). */
    boolean play(Runnable done){
        stopPlaying();
        if(!hasTake())return false;
        MediaPlayer p=new MediaPlayer();
        try{
            p.setDataSource(file.getPath());
            p.setOnCompletionListener(mp->{stopPlaying();if(done!=null)done.run();});
            p.prepare();p.start();player=p;return true;
        }catch(Exception e){p.release();return false;}
    }
    void stopPlaying(){
        MediaPlayer p=player;player=null;
        if(p==null)return;
        try{p.stop();}catch(RuntimeException ignored){}
        p.release();
    }
    void release(){stop();stopPlaying();if(file.exists())file.delete();}
}
