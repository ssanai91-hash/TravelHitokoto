package kr.travel.hitokoto;

import java.util.*;

/**
 * Lv 1 part 1: first words and greetings, 10 units of 12. Words are written in kana (the way a learner
 * reads them now); kanji is shown only as a reference. Korean readings mark long vowels with '-'.
 * Ids are stable ("u1-01") because review records are keyed by them. Pure Java.
 */
public final class Vocab {
    public static final class Word {
        public final String id,kana,kanji,reading,meaning;
        public final int unit;
        Word(int unit,String id,String kana,String kanji,String reading,String meaning){this.unit=unit;this.id=id;this.kana=kana;this.kanji=kanji;this.reading=reading;this.meaning=meaning;}
        /** Review record id. */
        public String key(){return Progress.VOCAB+id;}
        /** Text to synthesize and look up the clip by. A word starting with は can be read as the particle わ, so a few use katakana. */
        public String audio(){String a=AUDIO.get(kana);return a==null?kana:a;}
    }
    public static final class Unit {
        public final int number;public final String title;public final List<Word> words;
        Unit(int number,String title,List<Word> words){this.number=number;this.title=title;this.words=Collections.unmodifiableList(words);}
        /** Completion key, separate from Lv 0 lesson keys. */
        public String key(){return "v1-"+number;}
    }

    // title, then kana|kanji|reading|meaning per word
    private static final String[][] DATA={
        {"인사","おはよう||오하요-|안녕 (아침, 친한 사이)","おはようございます||오하요-고자이마스|안녕하세요 (아침, 정중하게)","こんにちは|今日は|콘니치와|안녕하세요 (낮 인사)","こんばんは|今晩は|콤방와|안녕하세요 (저녁 인사)",
            "ありがとう||아리가토-|고마워","ありがとうございます||아리가토-고자이마스|감사합니다","すみません||스미마셍|죄송합니다, 실례합니다","ごめんなさい||고멘나사이|미안해요",
            "さようなら||사요-나라|안녕히 가세요 (헤어질 때)","おやすみなさい|お休みなさい|오야스미나사이|안녕히 주무세요","はい||하이|네","いいえ||이-에|아니요"},
        {"나와 사람","わたし|私|와타시|나, 저","あなた||아나타|당신","なまえ|名前|나마에|이름","にほん|日本|니혼|일본","かんこく|韓国|캉코쿠|한국","にほんご|日本語|니홍고|일본어",
            "かんこくご|韓国語|캉코쿠고|한국어","ひと|人|히토|사람","がくせい|学生|가쿠세-|학생","かいしゃいん|会社員|카이샤인|회사원","せんせい|先生|센세-|선생님","ともだち|友達|토모다치|친구"},
        {"숫자","いち|一|이치|1 (일)","に|二|니|2 (이)","さん|三|상|3 (삼)","よん|四|욘|4 (사)","ご|五|고|5 (오)","ろく|六|로쿠|6 (육)",
            "なな|七|나나|7 (칠)","はち|八|하치|8 (팔)","きゅう|九|큐-|9 (구)","じゅう|十|주-|10 (십)","ひゃく|百|햐쿠|100 (백)","せん|千|센|1000 (천)"},
        {"가족","ちち|父|치치|(내) 아버지","はは|母|하하|(내) 어머니","あに|兄|아니|(내) 형, 오빠","あね|姉|아네|(내) 누나, 언니","おとうと|弟|오토-토|남동생","いもうと|妹|이모-토|여동생",
            "おとうさん|お父さん|오토-상|아버지 (부르거나 남의)","おかあさん|お母さん|오카-상|어머니 (부르거나 남의)","かぞく|家族|카조쿠|가족","こども|子供|코도모|아이","おっと|夫|옷토|남편","つま|妻|츠마|아내"},
        {"먹고 마시기","ごはん|ご飯|고항|밥, 식사","パン||팡|빵","みず|水|미즈|물","おちゃ|お茶|오차|차 (마시는 차)","コーヒー||코-히-|커피","ビール||비-루|맥주",
            "さかな|魚|사카나|생선","にく|肉|니쿠|고기","やさい|野菜|야사이|채소","くだもの|果物|쿠다모노|과일","たまご|卵|타마고|달걀","ラーメン||라-멘|라멘"},
        {"때","きょう|今日|쿄-|오늘","あした|明日|아시타|내일","きのう|昨日|키노-|어제","いま|今|이마|지금","あさ|朝|아사|아침","ひる|昼|히루|낮, 점심",
            "よる|夜|요루|밤","まいにち|毎日|마이니치|매일","しゅうまつ|週末|슈-마츠|주말","じかん|時間|지캉|시간","ことし|今年|코토시|올해","なんじ|何時|난지|몇 시"},
        {"장소","えき|駅|에키|역","いえ|家|이에|집","がっこう|学校|각코-|학교","かいしゃ|会社|카이샤|회사","みせ|店|미세|가게","トイレ||토이레|화장실",
            "ホテル||호테루|호텔","びょういん|病院|뵤-인|병원","ぎんこう|銀行|깅코-|은행","こうえん|公園|코-엔|공원","みち|道|미치|길","へや|部屋|헤야|방"},
        {"하는 일 (동사)","たべる|食べる|타베루|먹다","のむ|飲む|노무|마시다","いく|行く|이쿠|가다","くる|来る|쿠루|오다","みる|見る|미루|보다","きく|聞く|키쿠|듣다, 묻다",
            "はなす|話す|하나스|이야기하다","よむ|読む|요무|읽다","かく|書く|카쿠|쓰다","かう|買う|카우|사다","ねる|寝る|네루|자다","おきる|起きる|오키루|일어나다"},
        {"모양과 느낌 (형용사)","おおきい|大きい|오-키-|크다","ちいさい|小さい|치-사이|작다","あつい|暑い|아츠이|덥다","さむい|寒い|사무이|춥다","たかい|高い|타카이|비싸다, 높다","やすい|安い|야스이|싸다",
            "おいしい|美味しい|오이시-|맛있다","いい||이-|좋다","わるい|悪い|와루이|나쁘다","あたらしい|新しい|아타라시-|새롭다","ふるい|古い|후루이|오래되다, 낡다","たのしい|楽しい|타노시-|즐겁다"},
        {"묻는 말","なに|何|나니|무엇","だれ|誰|다레|누구","どこ||도코|어디","いつ||이츠|언제","いくら||이쿠라|얼마","どれ||도레|어느 것",
            "どう||도-|어떻게","どうして||도-시테|왜","これ||코레|이것","それ||소레|그것","あれ||아레|저것","ここ||코코|여기"}};

    /** Words VOICEVOX misreads in hiragana (checked with audio_query morae): はち → ワチ, はは → ワワ. */
    private static final Map<String,String> AUDIO=new HashMap<>();
    static{AUDIO.put("はち","ハチ");AUDIO.put("はは","ハハ");}
    private static final List<Unit> UNITS=new ArrayList<>();
    private static final Map<String,Word> BY_ID=new HashMap<>();
    static{
        for(int u=0;u<DATA.length;u++){
            List<Word> words=new ArrayList<>();
            for(int i=1;i<DATA[u].length;i++){
                String[] f=DATA[u][i].split("\\|",-1);
                Word w=new Word(u+1,String.format("u%d-%02d",u+1,i),f[0],f[1],f[2],f[3]);
                words.add(w);BY_ID.put(w.id,w);
            }
            UNITS.add(new Unit(u+1,DATA[u][0],words));
        }
    }
    private Vocab(){}

    public static List<Unit> units(){return Collections.unmodifiableList(UNITS);}
    public static Unit unit(int number){return UNITS.get(number-1);}
    public static Word byId(String id){return BY_ID.get(id);}
    /** Word from a review record id ("v:u1-01"), or null. */
    public static Word byKey(String key){return key.startsWith(Progress.VOCAB)?BY_ID.get(key.substring(Progress.VOCAB.length())):null;}
    public static List<Word> all(){List<Word> out=new ArrayList<>();for(Unit u:UNITS)out.addAll(u.words);return out;}
    public static List<String> texts(){List<String> out=new ArrayList<>();for(Word w:all())out.add(w.audio());return out;}

    /** Morae of a written kana word: small ゃゅょ (and small vowels) join the letter before; っ, ん, ー count alone. */
    public static List<String> morae(String kana){
        List<String> out=new ArrayList<>();
        for(int i=0;i<kana.length();i++){
            char c=kana.charAt(i);
            if(!out.isEmpty()&&"ゃゅょャュョぁぃぅぇぉァィゥェォ".indexOf(c)>=0){out.set(out.size()-1,out.get(out.size()-1)+c);continue;}
            out.add(String.valueOf(c));
        }
        return out;
    }
}
