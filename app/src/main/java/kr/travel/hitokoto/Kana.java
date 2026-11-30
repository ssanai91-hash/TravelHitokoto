package kr.travel.hitokoto;

import java.util.*;

/**
 * Lv 0 kana table: 46 basic + 25 voiced + 33 contracted sounds, in hiragana and katakana.
 * Katakana is derived from hiragana (code point + 0x60). Both scripts play the same
 * clip, so audio() is the text to synthesize and to look up.
 */
public final class Kana {
    public static final int HIRAGANA=0,KATAKANA=1;
    public final int script;
    public final String group,hira,ko;

    private Kana(int script,String group,String hira,String ko){this.script=script;this.group=group;this.hira=hira;this.ko=ko;}

    public String glyph(){return script==KATAKANA?katakana(hira):hira;}
    public String other(){return script==KATAKANA?hira:katakana(hira);}
    public static final int BASIC=0,VOICED=1,CONTRACTED=2;
    /** Basic sound, voiced/semi-voiced (゛゜), or contracted (small ゃゅょ). */
    public int kind(){return hira.length()==2?CONTRACTED:"がぎぐげござじずぜぞだぢづでどばびぶべぼぱぴぷぺぽ".contains(hira)?VOICED:BASIC;}
    public String id(){return (script==KATAKANA?"k:":"h:")+hira;}
    /** Text to synthesize. は and へ alone are read as the particles わ/え, so they use katakana. */
    public String audio(){return hira.equals("は")?"ハ":hira.equals("へ")?"ヘ":hira;}

    static String katakana(String hira){
        StringBuilder out=new StringBuilder();
        for(char c:hira.toCharArray())out.append(c>=0x3041&&c<=0x3096?(char)(c+0x60):c);
        return out.toString();
    }

    private static final String[] TABLE={
        "あ행|あ아 い이 う우 え에 お오","か행|か카 き키 く쿠 け케 こ코","さ행|さ사 し시 す스 せ세 そ소","た행|た타 ち치 つ츠 て테 と토",
        "な행|な나 に니 ぬ누 ね네 の노","は행|は하 ひ히 ふ후 へ헤 ほ호","ま행|ま마 み미 む무 め메 も모","や행|や야 ゆ유 よ요",
        "ら행|ら라 り리 る루 れ레 ろ로","わ·ん|わ와 を오 ん응",
        "が행|が가 ぎ기 ぐ구 げ게 ご고","ざ행|ざ자 じ지 ず즈 ぜ제 ぞ조","だ행|だ다 ぢ지 づ즈 で데 ど도","ば행|ば바 び비 ぶ부 べ베 ぼ보","ぱ행|ぱ파 ぴ피 ぷ푸 ぺ페 ぽ포",
        "きゃ행|きゃ캬 きゅ큐 きょ쿄","しゃ행|しゃ샤 しゅ슈 しょ쇼","ちゃ행|ちゃ차 ちゅ추 ちょ초","にゃ행|にゃ냐 にゅ뉴 にょ뇨","ひゃ행|ひゃ햐 ひゅ휴 ひょ효",
        "みゃ행|みゃ먀 みゅ뮤 みょ묘","りゃ행|りゃ랴 りゅ류 りょ료","ぎゃ행|ぎゃ갸 ぎゅ규 ぎょ교","じゃ행|じゃ자 じゅ주 じょ조","びゃ행|びゃ뱌 びゅ뷰 びょ뵤","ぴゃ행|ぴゃ퍄 ぴゅ퓨 ぴょ표"};
    /** One lesson = one to three groups, 3 to 10 sounds. */
    private static final String[][] LESSONS={
        {"あ행"},{"か행"},{"さ행"},{"た행"},{"な행"},{"は행"},{"ま행"},{"や행","ら행"},{"わ·ん"},
        {"が행","ざ행"},{"だ행","ば행"},{"ぱ행"},{"きゃ행","しゃ행","ちゃ행"},{"にゃ행","ひゃ행","みゃ행"},{"りゃ행","ぎゃ행"},{"じゃ행","びゃ행","ぴゃ행"}};

    private static final List<List<Kana>> BY_SCRIPT=new ArrayList<>();
    private static final Map<String,Kana> BY_ID=new HashMap<>();
    static{
        for(int script=0;script<2;script++){
            List<Kana> all=new ArrayList<>();
            for(String line:TABLE){
                String[] parts=line.split("\\|");
                for(String token:parts[1].split(" ")){
                    int cut=0;while(cut<token.length()&&token.charAt(cut)<0xAC00)cut++;
                    Kana kana=new Kana(script,parts[0],token.substring(0,cut),token.substring(cut));
                    all.add(kana);BY_ID.put(kana.id(),kana);
                }
            }
            BY_SCRIPT.add(Collections.unmodifiableList(all));
        }
    }

    public static List<Kana> all(int script){return BY_SCRIPT.get(script);}
    public static Kana byId(String id){return BY_ID.get(id);}
    public static int lessonCount(){return LESSONS.length;}

    /** Sounds taught in lesson n (0-based) of one script. */
    public static List<Kana> lesson(int script,int n){
        List<Kana> out=new ArrayList<>();
        for(String group:LESSONS[n])for(Kana k:all(script))if(k.group.equals(group))out.add(k);
        return out;
    }
    public static String lessonTitle(int n){return String.join("·",LESSONS[n]);}
    /** Every sound taught up to and including lesson n of this script. */
    public static List<Kana> upTo(int script,int n){
        List<Kana> out=new ArrayList<>();for(int i=0;i<=n;i++)out.addAll(lesson(script,i));return out;
    }
}
