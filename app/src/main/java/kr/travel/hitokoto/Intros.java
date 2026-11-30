package kr.travel.hitokoto;

import java.util.*;

/**
 * Short explanations shown before a lesson (voiced, semi-voiced and katakana contracted sounds) and the
 * first-run guide. Two or three Korean sentences each; the learner can skip. Pure Java.
 */
public final class Intros {
    public static final class Intro {
        public final String title;
        public final List<String> lines;
        /** Letter chains in hiragana, e.g. "は>ば>ぱ"; shown in the lesson's script, tap to hear. */
        public final List<String> chains;
        Intro(String title,String[] lines,String[] chains){this.title=title;this.lines=Collections.unmodifiableList(Arrays.asList(lines));this.chains=Collections.unmodifiableList(Arrays.asList(chains));}
    }

    /** First-run guide: page title + sentences. */
    public static final String[][] GUIDE={
        {"이번에 배울 글자는 두 가지예요","히라가나는 일본어 단어와 조사를 쓰는 기본 글자예요.","가타카나는 커피·호텔 같은 외래어를 쓸 때 주로 써요.","두 글자는 같은 소리를 나타내요. 히라가나를 먼저 배우면 가타카나는 모양만 새로 익히면 돼요."},
        {"이렇게 배워요","あ행·か행처럼 오십음표의 한 줄을 '행'이라고 해요. 한 레슨에서 몇 글자씩 나누어 배워요.","글자 카드에서 모양과 소리를 익히고, 퀴즈와 '배운 글자로 읽기'로 확인해요.","쓰기 연습은 선택이에요. 카드 아래 작은 다른 글자는 지금 외우지 않아도 돼요."}};

    private static final Map<String,Intro> BY_KEY=new HashMap<>();
    static{
        Intro dakuten=new Intro("점 두 개(゛)가 붙으면",new String[]{"글자 오른쪽 위에 점 두 개(゛, 탁점)를 붙이면 소리가 탁해져요.","か→が(카→가), さ→ざ(사→자)처럼 모양은 같고 점만 붙어요."},new String[]{"か>が","さ>ざ"});
        Intro dakuten2=new Intro("た행·は행에도 ゛",new String[]{"た→だ(타→다), は→ば(하→바)도 같은 규칙이에요.","ぢ·づ는 じ·ず와 소리가 같고 거의 쓰이지 않아요."},new String[]{"た>だ","は>ば"});
        Intro handakuten=new Intro("작은 동그라미(゜)",new String[]{"は행에만 작은 동그라미(゜, 반탁점)를 붙일 수 있어요. 소리는 'ㅍ'이 돼요.","は→ば→ぱ(하→바→파) 순서로 비교해 보세요."},new String[]{"は>ば>ぱ","ひ>び>ぴ"});
        Intro yoon=new Intro("작은 ャ·ュ·ョ",new String[]{"가타카나도 작은 ャ·ュ·ョ를 앞 글자에 붙여 한 소리로 읽어요.","キヤ(키야)는 두 박자, キャ(캬)는 한 박자예요. 글자 크기를 잘 보세요."},new String[]{"き>きゃ","し>しゃ"});
        BY_KEY.put("h10",dakuten);BY_KEY.put("k10",dakuten);
        BY_KEY.put("h11",dakuten2);BY_KEY.put("k11",dakuten2);
        BY_KEY.put("h12",handakuten);BY_KEY.put("k12",handakuten);
        BY_KEY.put("k13",yoon);
    }
    private Intros(){}

    /** Intro for a lesson key, or null. */
    public static Intro forLesson(String key){return BY_KEY.get(key);}
    public static Set<String> keys(){return Collections.unmodifiableSet(BY_KEY.keySet());}
}
