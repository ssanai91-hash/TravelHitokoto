package kr.travel.hitokoto;

import java.util.*;

/**
 * Letter pairs that beginners mix up, with one line on where to look. Shown only when the learner
 * actually chose the other letter of a pair. Keys are hiragana sounds of the same script. Pure Java.
 */
public final class Confusables {
    // script|hira1|hira2|hint
    private static final String[] PAIRS={
        "h|ぬ|め|ぬ는 끝에 작은 고리가 있어요. め는 고리 없이 끝나요.",
        "h|る|ろ|る는 끝에 작은 고리가 있어요. ろ는 고리 없이 열려 있어요.",
        "h|わ|ね|わ는 끝이 둥글게 바깥으로 끝나요. ね는 끝에 작은 고리가 있어요.",
        "h|ね|れ|ね는 끝에 작은 고리가 있어요. れ는 끝을 바깥쪽으로 쭉 뻗어요.",
        "h|わ|れ|わ는 끝이 둥글게 감겨요. れ는 끝을 바깥쪽으로 쭉 뻗어요.",
        "h|さ|ち|아래 곡선의 방향이 좌우 반대예요. ち는 숫자 5처럼 오른쪽이 불룩해요.",
        "h|は|ほ|ほ는 오른쪽 위에 가로획이 하나 더 있어요(ほ는 가로 두 줄, は는 한 줄).",
        "h|い|り|り는 오른쪽 획이 길게 아래로 내려와요. い는 두 획 길이가 비슷해요.",
        "h|あ|お|あ는 가운데 세로획이 가로획을 뚫고 내려가요. お는 오른쪽 위에 점이 있어요.",
        "h|き|さ|き는 가로획이 두 줄이에요. さ는 한 줄이에요.",
        "h|こ|い|こ는 위아래로 놓인 두 획, い는 좌우로 놓인 두 획이에요.",
        "h|ま|も|ま는 세로획 끝에 고리가 있어요. も는 세로획이 아래에서 오른쪽으로 휘어 올라가요.",
        "k|し|つ|シ는 점이 왼쪽에 세로로 놓이고, 마지막 획을 아래에서 위로 올려 써요. ツ는 점이 위에 가로로 놓이고, 마지막 획을 위에서 아래로 내려 써요.",
        "k|そ|ん|ソ는 두 획 모두 위에서 아래로 내려 써요. ン은 마지막 획을 아래에서 위로 올려 써요.",
        "k|く|け|ク는 오른쪽 위에서 꺾여 내려와요. ケ는 가로획이 오른쪽으로 뻗고 그 가운데에서 아래로 내려오는 획이 있어요.",
        "k|こ|ゆ|コ는 오른쪽이 닫혀 있고, ユ는 왼쪽 아래가 열린 채 아래 가로획이 길게 뻗어요.",
        "k|ち|て|チ는 맨 위가 비스듬한 짧은 획이고, テ는 맨 위가 반듯한 가로획이에요.",
        "k|う|わ|ウ는 맨 위에 짧은 점이 있어요. ワ는 점이 없어요.",
        "k|ふ|ぬ|ヌ는 가운데를 가로지르는 짧은 획이 있어요. フ는 한 획이에요.",
        "k|ま|む|マ는 위가 가로로 넓고 아래로 짧게 내려와요. ム는 아래쪽이 넓은 삼각형 모양이에요.",
        "k|の|そ|ノ는 한 획이에요. ソ는 위에 짧은 점이 하나 더 있어요.",
        "k|め|ぬ|メ는 두 획이 엇갈려요. ヌ는 위가 가로로 꺾인 뒤 짧은 획이 지나가요."};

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
