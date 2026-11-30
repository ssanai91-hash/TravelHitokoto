package kr.travel.hitokoto;

import java.util.*;

/**
 * Reading rules taught between kana lessons: small っ, long vowels, small ゃゅょ, and the katakana bar ー.
 * Each rule has a short explanation, minimal pairs to hear the difference, and a two-choice listening drill.
 * Pure Java for testing.
 */
public final class Rules {
    /** ja|Korean reading|meaning */
    public static final class Item {
        public final String ja,reading,meaning;
        Item(String row){String[] f=row.split("\\|");ja=f[0];reading=f[1];meaning=f[2];}
    }
    public static final class Pair {
        public final Item a,b;
        Pair(String a,String b){this.a=new Item(a);this.b=new Item(b);}
        public Item side(int i){return i==0?a:b;}
    }
    public static final class Rule {
        public final String key,title;
        public final List<String> lines;
        public final List<Pair> pairs;
        public final List<Item> examples;
        Rule(String key,String title,String[] lines,String[][] pairs,String[] examples){
            this.key=key;this.title=title;this.lines=Collections.unmodifiableList(Arrays.asList(lines));
            List<Pair> p=new ArrayList<>();for(String[] x:pairs)p.add(new Pair(x[0],x[1]));this.pairs=Collections.unmodifiableList(p);
            List<Item> e=new ArrayList<>();for(String x:examples)e.add(new Item(x));this.examples=Collections.unmodifiableList(e);
        }
    }
    /** Hear pair.side(answer), choose between the two words of the pair. */
    public static final class Question {
        public final Pair pair;public final int answer;
        public final boolean retry;
        Question(Pair pair,int answer){this(pair,answer,false);}
        private Question(Pair pair,int answer,boolean retry){this.pair=pair;this.answer=answer;this.retry=retry;}
        public Item heard(){return pair.side(answer);}
        public Question again(){return new Question(pair,answer,true);}
    }

    public static final String SOKUON="r-sokuon",LONG="r-long",YOON="r-yoon",BAR="r-bar";

    public static final Rule SOKUON_RULE=new Rule(SOKUON,"작은 っ (촉음)",
        new String[]{"작은 っ는 '츠'로 읽지 않아요.","다음 소리 앞에서 한 박자 동안 멈췄다가 이어 읽어요. 우리말 받침(ㅅ·ㄱ·ㅂ)처럼 들려요.","가타카나도 똑같이 작은 ッ를 써요."},
        new String[][]{{"きて|키테|와 줘","きって|킷테|우표"},{"さか|사카|언덕","さっか|삭카|작가"},{"おと|오토|소리","おっと|옷토|남편"}},
        new String[]{"きっぷ|킵푸|표 (승차권)","ざっし|잣시|잡지"});
    public static final Rule LONG_RULE=new Rule(LONG,"장음 (길게 읽기)",
        new String[]{"모음을 한 박자 더 길게 읽으면 다른 단어가 돼요.","같은 모음 글자가 이어지면 길게 읽어요 (おばあさん).","えい·おう는 보통 '에-'·'오-'처럼 길게 읽어요. 다만 예외도 있으니 단어마다 소리로 확인하세요."},
        new String[][]{{"おばさん|오바상|아주머니","おばあさん|오바-상|할머니"},{"おじさん|오지상|아저씨","おじいさん|오지-상|할아버지"},{"ゆき|유키|눈 (snow)","ゆうき|유-키|용기"}},
        new String[]{"せんせい|센세-|선생님","おとうさん|오토-상|아버지"});
    public static final Rule YOON_RULE=new Rule(YOON,"きや와 きゃ (작은 ゃ·ゅ·ょ)",
        new String[]{"작은 ゃ·ゅ·ょ는 앞 글자와 합쳐 한 박자로 읽어요. きゃ = '캬'.","큰 や·ゆ·よ는 따로 한 박자예요. きや = '키야'.","글자 크기를 잘 보세요. 작게 쓰면 붙여 읽어요."},
        new String[][]{{"びよういん|비요-인|미용실","びょういん|뵤-인|병원"},{"じゆう|지유-|자유","じゅう|주-|열 (10)"},{"りよう|리요-|이용","りょう|료-|기숙사"}},
        new String[]{"きゃく|캬쿠|손님","しゃしん|샤신|사진"});
    public static final Rule BAR_RULE=new Rule(BAR,"가타카나 장음 ー",
        new String[]{"가타카나는 ー로 앞 소리를 한 박자 길게 늘여요.","ー가 있고 없고에 따라 다른 단어가 돼요.","히라가나에서는 보통 ー 대신 모음 글자로 길이를 나타내요."},
        new String[][]{{"ビル|비루|빌딩","ビール|비-루|맥주"},{"セル|세루|(표의) 칸, 셀","セール|세-루|세일"}},
        new String[]{"コーヒー|코-히-|커피","ケーキ|케-키|케이크"});

    private static final List<Rule> ALL=Collections.unmodifiableList(Arrays.asList(SOKUON_RULE,LONG_RULE,YOON_RULE,BAR_RULE));
    private Rules(){}

    public static List<Rule> all(){return ALL;}
    public static Rule byKey(String key){for(Rule r:ALL)if(r.key.equals(key))return r;return null;}

    /** Every pair asked from both sides once, shuffled, capped at max. */
    public static List<Question> questions(Rule r,int max,Random random){
        List<Question> out=new ArrayList<>();
        for(Pair p:r.pairs){out.add(new Question(p,0));out.add(new Question(p,1));}
        Collections.shuffle(out,random);
        return new ArrayList<>(out.subList(0,Math.min(max,out.size())));
    }
    /** One question per rule, for the Lv 0 check. */
    public static List<Question> checkQuestions(Random random){
        List<Question> out=new ArrayList<>();
        for(Rule r:ALL){Pair p=r.pairs.get(random.nextInt(r.pairs.size()));out.add(new Question(p,random.nextInt(2)));}
        Collections.shuffle(out,random);return out;
    }

    public static List<String> texts(){
        Set<String> out=new LinkedHashSet<>();
        for(Rule r:ALL){for(Pair p:r.pairs){out.add(p.a.ja);out.add(p.b.ja);}for(Item i:r.examples)out.add(i.ja);}
        return new ArrayList<>(out);
    }
}
