package kr.travel.hitokoto;

import java.util.*;

/**
 * Lv 0 order: hiragana basics and voiced sounds, then the reading rules for small っ, long vowels and small
 * ゃゅょ, hiragana contracted sounds, katakana basics, the ー rule, katakana voiced and contracted sounds.
 * Kana lesson keys (h1..h16, k1..k16) are unchanged from 0.2.x so saved progress still matches.
 */
public final class Curriculum {
    public static final class Step {
        public final int script,number;
        public final Rules.Rule rule;
        private Step(int script,int number,Rules.Rule rule){this.script=script;this.number=number;this.rule=rule;}
        public boolean isRule(){return rule!=null;}
        public String key(){return isRule()?rule.key:(script==Kana.KATAKANA?"k":"h")+(number+1);}
        public String title(){return isRule()?"읽기 규칙 · "+rule.title:(script==Kana.KATAKANA?"가타카나 ":"히라가나 ")+Kana.lessonTitle(number);}
        public List<Kana> kana(){return isRule()?Collections.<Kana>emptyList():Kana.lesson(script,number);}
    }

    private static final List<Step> STEPS;
    static{
        List<Step> s=new ArrayList<>();
        for(int n=0;n<12;n++)s.add(new Step(Kana.HIRAGANA,n,null));
        s.add(new Step(-1,-1,Rules.SOKUON_RULE));s.add(new Step(-1,-1,Rules.LONG_RULE));s.add(new Step(-1,-1,Rules.YOON_RULE));
        for(int n=12;n<Kana.lessonCount();n++)s.add(new Step(Kana.HIRAGANA,n,null));
        for(int n=0;n<9;n++)s.add(new Step(Kana.KATAKANA,n,null));
        s.add(new Step(-1,-1,Rules.BAR_RULE));
        for(int n=9;n<Kana.lessonCount();n++)s.add(new Step(Kana.KATAKANA,n,null));
        STEPS=Collections.unmodifiableList(s);
    }
    private Curriculum(){}

    public static List<Step> steps(){return STEPS;}
    public static int size(){return STEPS.size();}
    public static Step get(int i){return STEPS.get(i);}
    public static int indexOf(String key){for(int i=0;i<STEPS.size();i++)if(STEPS.get(i).key().equals(key))return i;return -1;}

    /** Index of the step that teaches this kana id, or -1. */
    public static int stepOf(String kanaId){for(int i=0;i<STEPS.size();i++)for(Kana k:STEPS.get(i).kana())if(k.id().equals(kanaId))return i;return -1;}
    /** Kana ids taught in steps 0..index. */
    public static Set<String> kanaUpTo(int index){Set<String> out=new HashSet<>();for(int i=0;i<=index;i++)for(Kana k:STEPS.get(i).kana())out.add(k.id());return out;}
    /** Rule keys taught in steps 0..index. */
    public static Set<String> rulesUpTo(int index){Set<String> out=new HashSet<>();for(int i=0;i<=index;i++)if(STEPS.get(i).isRule())out.add(STEPS.get(i).rule.key);return out;}
}
