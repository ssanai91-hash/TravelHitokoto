package kr.travel.hitokoto;

import java.util.*;

/** Four-choice questions about kana: hear a sound and pick the letter, or see a letter and pick the sound. */
public final class Quiz {
    public static final int LISTEN=0,SEE=1;

    public static final class Question {
        public final int type;
        public final Kana kana;
        /** Letters for LISTEN, Korean sounds for SEE. */
        public final List<String> options;
        public final int answer;
        /** A wrong answer is asked again at the end of the round; the retry is practice only (no score, no review record). */
        public final boolean retry;
        Question(int type,Kana kana,List<String> options,int answer,boolean retry){this.type=type;this.kana=kana;this.options=options;this.answer=answer;this.retry=retry;}
        public Question again(){return new Question(type,kana,options,answer,true);}
    }

    private Quiz(){}

    /**
     * One question per round for each target, cycling when count is larger. Wrong options never share a
     * Korean sound with the right one (じ/ぢ, を/お), so there is always exactly one correct choice.
     */
    public static List<Question> build(List<Kana> targets,List<Kana> pool,int count,Random random){
        List<Kana> order=new ArrayList<>(targets);Collections.shuffle(order,random);
        List<Question> out=new ArrayList<>();
        int type=random.nextInt(2);
        for(int i=0;i<count&&!order.isEmpty();i++){
            Kana target=order.get(i%order.size());
            out.add(make(type,target,pool,random));type=1-type;
        }
        return out;
    }

    /**
     * Lv 0 check targets: up to `weakMax` weak letters first, then basic / voiced / contracted in a 2:1:1 mix,
     * alternating hiragana and katakana, no letter twice.
     */
    public static List<Kana> checkTargets(List<String> weakIds,int count,int weakMax,Random random){
        List<Kana> out=new ArrayList<>();Set<String> used=new HashSet<>();
        for(String id:weakIds){if(out.size()>=Math.min(weakMax,count))break;Kana k=Kana.byId(id);if(k!=null&&used.add(id))out.add(k);}
        List<List<Kana>> byKind=new ArrayList<>();
        for(int kind=0;kind<3;kind++){List<Kana> l=new ArrayList<>();for(int s=0;s<2;s++)for(Kana k:Kana.all(s))if(k.kind()==kind)l.add(k);Collections.shuffle(l,random);byKind.add(l);}
        int left=count-out.size();int[] quota={left-2*(left/4),left/4,left/4};
        for(int kind=0;kind<3;kind++){
            int taken=0,script=random.nextInt(2);
            for(int pass=0;pass<2&&taken<quota[kind];pass++)
                for(Kana k:byKind.get(kind)){
                    if(taken>=quota[kind])break;
                    if(pass==0&&k.script!=script)continue;
                    if(used.add(k.id())){out.add(k);taken++;script=1-script;}
                }
        }
        Collections.shuffle(out,random);return out;
    }

    private static Question make(int type,Kana target,List<Kana> pool,Random random){
        List<Kana> candidates=new ArrayList<>(pool);Collections.shuffle(candidates,random);
        List<Kana> picks=new ArrayList<>();Set<String> sounds=new HashSet<>();sounds.add(target.ko);
        for(int pass=0;pass<2&&picks.size()<3;pass++)
            for(Kana k:pass==0?candidates:Kana.all(target.script)){
                if(picks.size()==3)break;
                if(k.script==target.script&&sounds.add(k.ko))picks.add(k);
            }
        picks.add(target);Collections.shuffle(picks,random);
        List<String> options=new ArrayList<>();
        for(Kana k:picks)options.add(type==LISTEN?k.glyph():k.ko);
        return new Question(type,target,options,picks.indexOf(target),false);
    }
}
