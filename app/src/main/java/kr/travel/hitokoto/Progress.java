package kr.travel.hitokoto;

import java.util.*;

/** What the learner has studied: per-item review state plus completed lessons. Plain text so it can be exported. */
public final class Progress {
    public static final class Entry {
        /** last = day of the latest scored answer; a second answer on the same day never moves the box up. */
        public int box,due,right,wrong,last;
    }

    private final Map<String,Entry> items=new LinkedHashMap<>();
    private final Set<String> done=new LinkedHashSet<>();

    /** Days since 1970-01-01 in the device's time zone. */
    public static int today(){
        long now=System.currentTimeMillis();return (int)Math.floorDiv(now+TimeZone.getDefault().getOffset(now),86400000L);
    }

    public Entry entry(String id){return items.get(id);}
    /** Writing practice is tracked apart from reading/listening: same id with this prefix. */
    public static final String WRITE="w:";
    /** Lv 1 words: "v:" + Vocab id. Kept apart from letters so the letter review and counts stay as they were. */
    public static final String VOCAB="v:";
    private static boolean reading(String id){return !id.startsWith(WRITE)&&!id.startsWith(VOCAB);}
    private static boolean vocab(String id){return id.startsWith(VOCAB);}
    /** Letters seen in a quiz at least once (right or wrong). */
    public int learned(){int n=0;for(Map.Entry<String,Entry> e:items.entrySet())if(reading(e.getKey())&&e.getValue().box>=1)n++;return n;}
    /** Letters whose memory was confirmed on a later day (reviewed right at least once after the day first seen). */
    public int confirmed(){int n=0;for(Map.Entry<String,Entry> e:items.entrySet())if(reading(e.getKey())&&e.getValue().box>=2)n++;return n;}

    public void answer(String id,boolean right,int today){
        Entry e=items.get(id);if(e==null){e=new Entry();items.put(id,e);}
        boolean again=e.box>=1&&e.last==today;
        if(right){
            e.right++;
            if(!again){e.box=Srs.nextBox(e.box,true);e.due=today+Srs.interval(e.box);}
        }else{e.wrong++;e.box=Srs.nextBox(e.box,false);e.due=today+Srs.interval(e.box);}
        e.last=today;
    }
    /** Self-assessed writing; its own box so it never changes the reading review. */
    public void answerWrite(String id,boolean right,int today){answer(WRITE+id,right,today);}

    /** Words seen in a quiz at least once / confirmed on a later day. */
    public int vocabLearned(){int n=0;for(Map.Entry<String,Entry> e:items.entrySet())if(vocab(e.getKey())&&e.getValue().box>=1)n++;return n;}
    public int vocabConfirmed(){int n=0;for(Map.Entry<String,Entry> e:items.entrySet())if(vocab(e.getKey())&&e.getValue().box>=2)n++;return n;}
    /** Words due today or earlier, most overdue first. */
    public List<String> vocabDue(int today,int limit){return dueWhere(today,limit,true);}
    /** Words answered wrong more often than right, worst first. */
    public List<String> vocabWeak(int limit){return weakWhere(limit,true);}

    /** Letters due today or earlier, most overdue first. */
    public List<String> due(int today,int limit){return dueWhere(today,limit,false);}
    private List<String> dueWhere(int today,int limit,boolean words){
        List<Map.Entry<String,Entry>> list=new ArrayList<>();
        for(Map.Entry<String,Entry> e:items.entrySet())if((words?vocab(e.getKey()):reading(e.getKey()))&&e.getValue().box>=1&&e.getValue().due<=today)list.add(e);
        list.sort(Comparator.comparingInt(e->e.getValue().due));
        List<String> out=new ArrayList<>();for(Map.Entry<String,Entry> e:list){if(out.size()>=limit)break;out.add(e.getKey());}
        return out;
    }

    /** Letters answered wrong more often than right, worst first. */
    public List<String> weak(int limit){return weakWhere(limit,false);}
    private List<String> weakWhere(int limit,boolean words){
        List<Map.Entry<String,Entry>> list=new ArrayList<>();
        for(Map.Entry<String,Entry> e:items.entrySet())if((words?vocab(e.getKey()):reading(e.getKey()))&&e.getValue().wrong>e.getValue().right)list.add(e);
        list.sort((a,b)->(b.getValue().wrong-b.getValue().right)-(a.getValue().wrong-a.getValue().right));
        List<String> out=new ArrayList<>();for(Map.Entry<String,Entry> e:list){if(out.size()>=limit)break;out.add(e.getKey());}
        return out;
    }

    public boolean isDone(String key){return done.contains(key);}
    public void markDone(String key){done.add(key);}

    public String serialize(){
        StringBuilder out=new StringBuilder();
        for(Map.Entry<String,Entry> e:items.entrySet()){Entry v=e.getValue();out.append("e|").append(e.getKey()).append('|').append(v.box).append('|').append(v.due).append('|').append(v.right).append('|').append(v.wrong).append('|').append(v.last).append('\n');}
        for(String key:done)out.append("d|").append(key).append('\n');
        return out.toString();
    }

    public static Progress parse(String text){
        Progress p=new Progress();
        if(text==null)return p;
        for(String line:text.split("\n")){
            String[] f=line.split("\\|");
            try{
                if((f.length==6||f.length==7)&&f[0].equals("e")){Entry e=new Entry();e.box=Integer.parseInt(f[2]);e.due=Integer.parseInt(f[3]);e.right=Integer.parseInt(f[4]);e.wrong=Integer.parseInt(f[5]);e.last=f.length==7?Integer.parseInt(f[6]):0;p.items.put(f[1],e);}
                else if(f.length==2&&f[0].equals("d"))p.done.add(f[1]);
            }catch(NumberFormatException ignored){}
        }
        return p;
    }
}
