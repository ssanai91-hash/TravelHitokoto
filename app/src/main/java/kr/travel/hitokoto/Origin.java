package kr.travel.hitokoto;

import java.util.*;

/**
 * Kanji each kana comes from. Hiragana are cursive forms of a whole kanji, katakana are pieces of one.
 * The kana keep only the sound of the kanji, not its meaning. Voiced and contracted sounds are built from
 * the basic letters, so only the 46 basic sounds are tabled. Pure Java for testing.
 */
public final class Origin {
    public final String kanji,gloss,note;
    private Origin(String kanji,String gloss,String note){this.kanji=kanji;this.gloss=gloss;this.note=note;}

    // key = hiragana, value = kanji|Korean name and sound
    private static final String[] HIRA={
        "あ=安|편안할 안","い=以|써 이","う=宇|집 우","え=衣|옷 의","お=於|어조사 어",
        "か=加|더할 가","き=幾|몇 기","く=久|오랠 구","け=計|셀 계","こ=己|몸 기",
        "さ=左|왼 좌","し=之|갈 지","す=寸|마디 촌","せ=世|인간 세","そ=曾|일찍 증",
        "た=太|클 태","ち=知|알 지","つ=川|내 천","て=天|하늘 천","と=止|그칠 지",
        "な=奈|어찌 나","に=仁|어질 인","ぬ=奴|종 노","ね=祢|아비 사당 녜","の=乃|이에 내",
        "は=波|물결 파","ひ=比|견줄 비","ふ=不|아닐 불","へ=部|떼 부","ほ=保|지킬 보",
        "ま=末|끝 말","み=美|아름다울 미","む=武|호반 무","め=女|여자 녀","も=毛|터럭 모",
        "や=也|어조사 야","ゆ=由|말미암을 유","よ=与|줄 여",
        "ら=良|어질 량","り=利|이로울 리","る=留|머무를 류","れ=礼|예도 례","ろ=呂|법칙 려",
        "わ=和|화할 화","を=遠|멀 원","ん=无|없을 무"};
    // third field: which part of the kanji the katakana keeps
    private static final String[] KATA={
        "あ=阿|언덕 아|왼쪽 부분","い=伊|저 이|왼쪽 부분","う=宇|집 우|윗부분","え=江|강 강|오른쪽 부분","お=於|어조사 어|왼쪽 부분",
        "か=加|더할 가|왼쪽 부분","き=幾|몇 기|일부","く=久|오랠 구|일부","け=介|낄 개|일부","こ=己|몸 기|윗부분",
        "さ=散|흩을 산|일부","し=之|갈 지|전체를 간단히","す=須|모름지기 수|일부","せ=世|인간 세|일부","そ=曾|일찍 증|윗부분",
        "た=多|많을 다|일부","ち=千|일천 천|전체를 간단히","つ=川|내 천|전체를 간단히","て=天|하늘 천|윗부분","と=止|그칠 지|일부",
        "な=奈|어찌 나|윗부분","に=二|두 이|전체","ぬ=奴|종 노|일부","ね=祢|아비 사당 녜|일부","の=乃|이에 내|일부",
        "は=八|여덟 팔|전체","ひ=比|견줄 비|일부","ふ=不|아닐 불|윗부분","へ=部|떼 부|오른쪽 부분","ほ=保|지킬 보|일부",
        "ま=万|일만 만|일부","み=三|석 삼|전체","む=牟|소 우는 소리 모|일부","め=女|여자 녀|일부","も=毛|터럭 모|일부",
        "や=也|어조사 야|일부","ゆ=由|말미암을 유|일부","よ=与|줄 여|일부",
        "ら=良|어질 량|일부","り=利|이로울 리|오른쪽 부분","る=流|흐를 류|일부","れ=礼|예도 례|오른쪽 부분","ろ=呂|법칙 려|일부",
        "わ=和|화할 화|일부","を=乎|어조사 호|일부","ん=尓|너 이|일부"};
    // voiced / semi-voiced sound -> basic sound
    private static final String VOICED="が=か,ぎ=き,ぐ=く,げ=け,ご=こ,ざ=さ,じ=し,ず=す,ぜ=せ,ぞ=そ,だ=た,ぢ=ち,づ=つ,で=て,ど=と,ば=は,び=ひ,ぶ=ふ,べ=へ,ぼ=ほ,ぱ=は,ぴ=ひ,ぷ=ふ,ぺ=へ,ぽ=ほ";
    private static final String SEMI="ぱぴぷぺぽ";

    private static final Map<String,String[]> H=new HashMap<>(),K=new HashMap<>(),BASE=new HashMap<>();
    static{
        for(String r:HIRA){String[] kv=r.split("=",2);H.put(kv[0],kv[1].split("\\|"));}
        for(String r:KATA){String[] kv=r.split("=",2);K.put(kv[0],kv[1].split("\\|"));}
        for(String r:VOICED.split(",")){String[] kv=r.split("=");BASE.put(kv[0],new String[]{kv[1]});}
    }

    private static String glyph(int script,String hira){return script==Kana.KATAKANA?Kana.katakana(hira):hira;}

    /** Origin of a basic sound, or null if the letter is not a basic one. */
    private static Origin basic(int script,String hira){
        String[] f=(script==Kana.KATAKANA?K:H).get(hira);
        if(f==null)return null;
        if(script!=Kana.KATAKANA)return new Origin(f[0],f[1],"흘려 쓴 모양에서 나왔어요");
        String part=f[2],how=part.endsWith("부분")?part+"을 따서 만들었어요":part.equals("일부")?"일부를 따서 만들었어요":part.equals("전체")?"전체를 그대로 따서 만들었어요":part+" 만들었어요";
        return new Origin(f[0],f[1],how);
    }

    public static Origin of(Kana k){
        String h=k.hira;
        Origin direct=basic(k.script,h);
        if(direct!=null)return direct;
        if(h.length()==1){
            String base=BASE.get(h)[0];Origin b=basic(k.script,base);
            String mark=SEMI.contains(h)?"반탁점(゜)":"탁점(゛)";
            return new Origin(b.kanji,b.gloss,glyph(k.script,base)+"에 "+mark+"을 붙인 글자");
        }
        // contracted: first letter (possibly voiced) + small ゃ ゅ ょ
        String first=h.substring(0,1),small=h.substring(1);
        String[] baseOfFirst=BASE.get(first);
        String firstBase=baseOfFirst==null?first:baseOfFirst[0];
        String smallBase=small.equals("ゃ")?"や":small.equals("ゅ")?"ゆ":"よ";
        Origin a=basic(k.script,firstBase),c=basic(k.script,smallBase);
        return new Origin(a.kanji+"·"+c.kanji,a.gloss+" · "+c.gloss,glyph(k.script,first)+" + 작은 "+glyph(k.script,small));
    }
}
