package kr.travel.hitokoto;

import java.util.*;

/**
 * "Read it yourself" words after a kana lesson: only letters and reading rules taught so far.
 * Small っ needs the っ rule, ー needs the ー rule, and a vowel lengthened by the next letter
 * (ああ, おう, えい …) needs the long-vowel rule. Long vowels are flagged conservatively: a word
 * that only looks long is held back until the rule is taught, never shown too early. Pure Java.
 */
public final class Reading {
    public static final class Entry {
        public final String ja,reading,meaning;
        Entry(String ja,String reading,String meaning){this.ja=ja;this.reading=reading;this.meaning=meaning;}
    }

    /** Extra easy words so the first lessons have something to read. ja|reading|meaning */
    private static final String[] EXTRA={
        "あい|아이|사랑","いえ|이에|집","うえ|우에|위","あお|아오|파랑",
        "かお|카오|얼굴","あき|아키|가을","いけ|이케|연못","こい|코이|잉어","あかい|아카이|빨갛다","きく|키쿠|듣다",
        "あし|아시|다리, 발","いす|이스|의자","すいか|스이카|수박","そこ|소코|거기",
        "たこ|타코|문어","くち|쿠치|입","そと|소토|밖","あつい|아츠이|덥다","たかい|타카이|비싸다, 높다","ちかい|치카이|가깝다",
        "なか|나카|안, 속","あに|아니|(내) 형, 오빠","きのこ|키노코|버섯","なに|나니|무엇",
        "はし|하시|젓가락","ふく|후쿠|옷","ほね|호네|뼈","ひとつ|히토츠|하나",
        "あたま|아타마|머리","みみ|미미|귀","いま|이마|지금","なまえ|나마에|이름","くま|쿠마|곰",
        "さくら|사쿠라|벚꽃","ゆめ|유메|꿈","ふゆ|후유|겨울","はる|하루|봄","よむ|요무|읽다",
        "みかん|미캉|귤","てんき|텡키|날씨","かわ|카와|강",
        "かぎ|카기|열쇠","ちず|치즈|지도","かぜ|카제|바람","みぎ|미기|오른쪽",
        "ともだち|토모다치|친구","からだ|카라다|몸","かばん|카방|가방","でぐち|데구치|출구",
        "てんぷら|템푸라|튀김","がっこう|각코-|학교","おかあさん|오카-상|어머니",
        "ココア|코코아|코코아","カカオ|카카오|카카오","キス|키스|키스","スイス|스이스|스위스","タイ|타이|태국",
        "テキスト|테키스토|교재, 텍스트","テニス|테니스|테니스","ナイス|나이스|좋아! (나이스)","ソフト|소후토|소프트, 부드러운","トマト|토마토|토마토","メモ|메모|메모","ネット|넷토|인터넷"};

    private static final List<Entry> POOL=new ArrayList<>();
    static{
        Set<String> seen=new HashSet<>();
        for(String row:EXTRA){String[] f=row.split("\\|");if(seen.add(f[0]))POOL.add(new Entry(f[0],f[1],f[2]));}
        for(Words.Word w:Words.all())if(seen.add(w.ja))POOL.add(new Entry(w.ja,w.reading,w.meaning));
        for(Rules.Rule r:Rules.all()){
            for(Rules.Pair p:r.pairs)for(Rules.Item i:new Rules.Item[]{p.a,p.b})if(seen.add(i.ja))POOL.add(new Entry(i.ja,i.reading,i.meaning));
            for(Rules.Item i:r.examples)if(seen.add(i.ja))POOL.add(new Entry(i.ja,i.reading,i.meaning));
        }
    }
    private Reading(){}

    public static List<Entry> pool(){return Collections.unmodifiableList(POOL);}
    /** Texts that need a voice clip (the rest already exist as example or rule words). */
    public static List<String> extraTexts(){List<String> out=new ArrayList<>();for(String row:EXTRA)out.add(row.split("\\|")[0]);return out;}

    static boolean small(char c){return "ゃゅょャュョ".indexOf(c)>=0;}
    static boolean katakanaChar(char c){return (c>=0x30A1&&c<=0x30FA)||c==0x30FC;}
    public static int script(String word){return katakanaChar(word.charAt(0))?Kana.KATAKANA:Kana.HIRAGANA;}

    /** Vowel class a/i/u/e/o of a kana from its Korean sound, or 0 for ん. */
    static char vowel(Kana k){
        if(k.hira.equals("ん"))return 0;
        char last=k.ko.charAt(k.ko.length()-1);
        int jung=((last-0xAC00)%(21*28))/28;
        switch(jung){
            case 0:case 2:case 9:return 'a';
            case 20:return 'i';
            case 13:case 17:case 18:return 'u';
            case 1:case 5:case 7:return 'e';
            case 8:case 12:return 'o';
            default:return 0;
        }
    }

    /** What a word needs: kana ids plus rule keys. Null if it uses something Lv 0 never teaches (small ァ, ヴ …). */
    public static Set<String> needs(String word){
        Set<String> out=new LinkedHashSet<>();
        int script=script(word);String prefix=script==Kana.KATAKANA?"k:":"h:";
        Kana prev=null;
        for(int i=0;i<word.length();i++){
            char c=word.charAt(i);
            if(c=='っ'||c=='ッ'){out.add(Rules.SOKUON);prev=null;continue;}
            if(c=='ー'){out.add(Rules.BAR);prev=null;continue;}
            String unit=String.valueOf(c);
            if(i+1<word.length()&&small(word.charAt(i+1))){unit+=word.charAt(i+1);i++;out.add(Rules.YOON);}
            StringBuilder hira=new StringBuilder();for(char u:unit.toCharArray())hira.append(katakanaChar(u)&&u!='ー'?(char)(u-0x60):u);
            Kana k=Kana.byId(prefix+hira);
            if(k==null)return null;
            out.add(k.id());
            if(prev!=null&&k.hira.length()==1&&"あいうえお".contains(k.hira)){
                char pv=vowel(prev),cv=vowel(k);
                if(pv!=0&&(pv==cv||(pv=='o'&&k.hira.equals("う"))||(pv=='e'&&k.hira.equals("い"))))out.add(Rules.LONG);
            }
            prev=k;
        }
        return out;
    }

    public static boolean readable(String word,Set<String> kana,Set<String> rules){
        Set<String> need=needs(word);if(need==null)return false;
        for(String n:need)if(n.startsWith("r-")?!rules.contains(n):!kana.contains(n))return false;
        return true;
    }

    /** Up to max words for a kana step, words using a letter from this very lesson first. Empty for rule steps. */
    public static List<Entry> forStep(int index,int max){
        Curriculum.Step step=Curriculum.get(index);
        List<Entry> fresh=new ArrayList<>(),older=new ArrayList<>();
        if(step.isRule())return fresh;
        Set<String> kana=Curriculum.kanaUpTo(index),rules=Curriculum.rulesUpTo(index),now=new HashSet<>();
        for(Kana k:step.kana())now.add(k.id());
        for(Entry e:POOL){
            if(script(e.ja)!=step.script||!readable(e.ja,kana,rules))continue;
            boolean isFresh=false;for(String n:needs(e.ja))if(now.contains(n))isFresh=true;
            (isFresh?fresh:older).add(e);
        }
        fresh.addAll(older);
        return new ArrayList<>(fresh.subList(0,Math.min(max,fresh.size())));
    }
}
