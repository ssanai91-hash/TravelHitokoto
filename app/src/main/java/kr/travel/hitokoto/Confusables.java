package kr.travel.hitokoto;

import java.util.*;

/**
 * Letter pairs that beginners mix up, with one line on where to look. Shown only when the learner
 * actually chose the other letter of a pair. Keys are hiragana sounds of the same script. Pure Java.
 */
public final class Confusables {
    // script|hira1|hira2|hint
    private static final String[] PAIRS={
        "h|ぬ|め|ぬ는 끝에 작은 고리가 있고, め는 고리 없이 끝나요.",
        "h|る|ろ|る는 끝에 작은 고리가 있고, ろ는 고리 없이 열려 있어요.",
        "h|わ|ね|わ는 끝이 고리 없이 둥글게 끝나고, ね는 끝에 작은 고리가 있어요.",
        "h|ね|れ|ね는 끝에 작은 고리가 있고, れ는 끝을 고리 없이 바깥으로 뻗어요.",
        "h|わ|れ|わ는 끝이 안쪽으로 둥글게 감기고, れ는 끝을 바깥으로 뻗어요.",
        "h|さ|ち|두 글자는 아래 곡선의 방향이 반대예요. ち는 숫자 5처럼 오른쪽이 불룩해요.",
        "k|し|つ|シ는 점이 왼쪽에 세로로 놓이고 긴 획을 아래에서 위로 올려 쓰며, ツ는 점이 위에 가로로 놓이고 긴 획을 위에서 아래로 내려 써요.",
        "k|そ|ん|ソ는 두 획 모두 위에서 아래로 내려 쓰고, ン은 긴 획을 아래에서 위로 올려 써요."};

    private static final Map<String,String> HINTS=new HashMap<>();
    static{
        for(String row:PAIRS){String[] f=row.split("\\|",4);int script=f[0].equals("k")?Kana.KATAKANA:Kana.HIRAGANA;
            HINTS.put(key(script,f[1],f[2]),f[3]);HINTS.put(key(script,f[2],f[1]),f[3]);}
    }
    private static String key(int script,String a,String b){return script+":"+a+":"+b;}
    private Confusables(){}

    /** Hint for answer vs. the letter actually chosen, or null if they are not a known look-alike pair. */
    public static String hint(Kana answer,Kana chosen){
        if(answer==null||chosen==null||answer.script!=chosen.script)return null;
        return HINTS.get(key(answer.script,answer.hira,chosen.hira));
    }
    public static int size(){return PAIRS.length;}
    public static List<String[]> rows(){List<String[]> out=new ArrayList<>();for(String r:PAIRS)out.add(r.split("\\|",4));return out;}
}
