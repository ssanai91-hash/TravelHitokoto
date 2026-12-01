import kr.travel.hitokoto.*;
import java.util.*;
public class TravelTests {
    static void eq(Object got,Object expected){if(!Objects.equals(got,expected))throw new AssertionError(got+" != "+expected);}
    /** Lv 0 learning mode: kana table, review boxes, progress round trip, quiz fairness. */
    static void learningTests(){
        eq(Kana.all(Kana.HIRAGANA).size(),104);eq(Kana.all(Kana.KATAKANA).size(),104);
        eq(Kana.byId("h:あ").ko,"아");eq(Kana.byId("k:あ").glyph(),"ア");eq(Kana.byId("h:きゃ").other(),"キャ");eq(Kana.byId("k:ん").ko,"응");
        eq(Kana.byId("h:は").audio(),"ハ");eq(Kana.byId("k:は").audio(),"ハ");eq(Kana.byId("h:あ").audio(),"あ");
        Set<String> ids=new HashSet<>();
        for(Kana k:Kana.all(Kana.HIRAGANA)){if(!ids.add(k.id()))throw new AssertionError("duplicate kana "+k.id());if(k.ko.isEmpty())throw new AssertionError("no sound "+k.id());}
        for(int script=0;script<2;script++){
            Set<String> covered=new HashSet<>();
            for(int n=0;n<Kana.lessonCount();n++){List<Kana> lesson=Kana.lesson(script,n);if(lesson.size()<3||lesson.size()>10)throw new AssertionError("lesson size "+n);for(Kana k:lesson)if(!covered.add(k.id()))throw new AssertionError("taught twice "+k.id());}
            eq(covered.size(),104);
        }
        eq(Kana.upTo(Kana.HIRAGANA,0).size(),5);eq(Kana.upTo(Kana.KATAKANA,Kana.lessonCount()-1).size(),104);
        eq(Srs.nextBox(0,true),1);eq(Srs.nextBox(3,true),4);eq(Srs.nextBox(5,true),5);eq(Srs.nextBox(4,false),1);eq(Srs.interval(1),1);eq(Srs.interval(5),16);
        Progress p=new Progress();
        p.answer("h:あ",true,100);p.answer("h:あ",true,101);p.answer("h:い",false,100);p.answer("h:い",false,100);p.answer("k:ア",true,100);p.markDone("h1");
        eq(p.entry("h:あ").box,2);eq(p.entry("h:あ").due,103);eq(p.entry("h:い").box,1);eq(p.learned(),3);
        eq(p.due(101,10),Arrays.asList("h:い","k:ア"));eq(p.due(101,1).size(),1);eq(p.weak(5),Arrays.asList("h:い"));
        Progress back=Progress.parse(p.serialize());
        eq(back.serialize(),p.serialize());eq(back.isDone("h1"),true);eq(back.isDone("h2"),false);eq(back.entry("h:い").wrong,2);
        eq(Progress.parse("garbage|x\ne|h:あ|x|1|1|1\n").learned(),0);
        // Example words: right script, contain their own letter, only four letters without one.
        Set<String> noWord=new HashSet<>(Arrays.asList("k:ぢ","k:づ","k:びゃ","k:ぴゃ"));
        for(int script=0;script<2;script++)for(Kana k:Kana.all(script)){
            Words.Word w=Words.of(k);
            if(w==null){if(!noWord.contains(k.id()))throw new AssertionError("no word for "+k.id());continue;}
            if(noWord.contains(k.id()))throw new AssertionError("unexpected word for "+k.id());
            if(!w.ja.contains(k.glyph()))throw new AssertionError("word lacks letter "+k.id()+" "+w.ja);
            if(w.reading.isEmpty()||w.meaning.isEmpty())throw new AssertionError("incomplete word "+k.id());
            for(char c:w.ja.toCharArray()){
                boolean hira=c>=0x3041&&c<=0x3096,kata=(c>=0x30A1&&c<=0x30FA)||c==0x30FC;
                if(script==Kana.HIRAGANA?!hira:!kata)throw new AssertionError("wrong script in "+w.ja);
            }
        }
        for(String t:Words.texts())if(t.isEmpty())throw new AssertionError("empty word text");
        eq(Words.texts().size(),new HashSet<>(Words.texts()).size());
        eq(Words.note(Kana.byId("h:は")).startsWith("조사"),true);eq(Words.note(Kana.byId("k:は")),null);eq(Words.note(Kana.byId("h:あ")),null);
        // Origin kanji exist for every letter and are real kanji.
        for(int script=0;script<2;script++)for(Kana k:Kana.all(script)){
            Origin o=Origin.of(k);
            if(o.kanji.isEmpty()||o.gloss.isEmpty()||o.note.isEmpty())throw new AssertionError("origin "+k.id());
            for(char c:o.kanji.toCharArray())if(c!='·'&&!(c>=0x4E00&&c<=0x9FFF))throw new AssertionError("not kanji "+k.id()+" "+o.kanji);
        }
        eq(Origin.of(Kana.byId("h:あ")).kanji,"安");eq(Origin.of(Kana.byId("k:あ")).kanji,"阿");eq(Origin.of(Kana.byId("h:が")).kanji,"加");
        eq(Origin.of(Kana.byId("h:ぱ")).kanji,"波");eq(Origin.of(Kana.byId("h:ぎゃ")).kanji,"幾·也");eq(Origin.of(Kana.byId("k:ぴょ")).kanji,"比·与");
        eq(Origin.of(Kana.byId("k:が")).note.startsWith("カ"),true);
        // 0.3.0: curriculum, reading rules, read-it-yourself words, look-alike hints, balanced check.
        eq(Curriculum.size(),36);
        Set<String> keys=new HashSet<>();for(Curriculum.Step st:Curriculum.steps())if(!keys.add(st.key()))throw new AssertionError("dup step "+st.key());
        for(int n=1;n<=16;n++){if(!keys.contains("h"+n)||!keys.contains("k"+n))throw new AssertionError("missing lesson "+n);}
        int sok=Curriculum.indexOf(Rules.SOKUON),lng=Curriculum.indexOf(Rules.LONG),bar=Curriculum.indexOf(Rules.BAR);
        eq(Curriculum.indexOf("h12")<sok,true);eq(sok<Curriculum.indexOf("h13"),true);eq(Curriculum.indexOf("k9")<bar,true);eq(bar<Curriculum.indexOf("k10"),true);
        for(int i=0;i<Curriculum.size();i++){
            Curriculum.Step st=Curriculum.get(i);List<Reading.Entry> words=Reading.forStep(i,3);
            if(st.isRule()){eq(words.size(),0);continue;}
            if(st.script==Kana.HIRAGANA&&words.size()<2)throw new AssertionError("too few words for "+st.key());
            for(Reading.Entry e:words){
                if(!Reading.readable(e.ja,Curriculum.kanaUpTo(i),Curriculum.rulesUpTo(i)))throw new AssertionError("not readable "+e.ja+" at "+st.key());
                if(Reading.script(e.ja)!=st.script)throw new AssertionError("wrong script "+e.ja);
                if(e.ja.contains("っ")||e.ja.contains("ッ"))if(i<sok)throw new AssertionError("small tsu too early "+e.ja);
                if(e.ja.contains("ー")&&i<bar)throw new AssertionError("bar too early "+e.ja);
                if(e.reading.isEmpty()||e.meaning.isEmpty())throw new AssertionError("incomplete "+e.ja);
            }
        }
        eq(Reading.needs("おばあさん").contains(Rules.LONG),true);eq(Reading.needs("おとうさん").contains(Rules.LONG),true);eq(Reading.needs("せんせい").contains(Rules.LONG),true);
        eq(Reading.needs("かお").contains(Rules.LONG),false);eq(Reading.needs("あおい").contains(Rules.LONG),false);
        eq(Reading.needs("きって").contains(Rules.SOKUON),true);eq(Reading.needs("ビール").contains(Rules.BAR),true);eq(Reading.needs("ソファ"),null);
        eq(Reading.needs("きゃく").contains("h:きゃ"),true);eq(Reading.needs("キャベツ").contains("k:きゃ"),true);
        // 0.3.2: knowing the combined glyph alone does not mean its reading rule was learned.
        Set<String> yoonLetters=new HashSet<>(Arrays.asList("h:きゃ","h:く"));
        eq(Reading.readable("きゃく",yoonLetters,Collections.<String>emptySet()),false);
        eq(Reading.readable("きゃく",yoonLetters,new HashSet<>(Arrays.asList(Rules.YOON))),true);
        eq(Reading.forStep(0,3).get(0).ja,"あい");
        for(Rules.Rule r:Rules.all()){
            if(r.pairs.size()<2||r.lines.isEmpty())throw new AssertionError("thin rule "+r.key);
            for(Rules.Pair pr:r.pairs)if(pr.a.ja.equals(pr.b.ja))throw new AssertionError("same pair "+pr.a.ja);
            List<Rules.Question> rq=Rules.questions(r,6,new Random(4));eq(rq.size(),Math.min(6,r.pairs.size()*2));
            if(Curriculum.indexOf(r.key)<0)throw new AssertionError("rule not in curriculum "+r.key);
        }
        eq(Rules.checkQuestions(new Random(1)).size(),4);eq(Rules.texts().size(),new HashSet<>(Rules.texts()).size());
        eq(Confusables.hint(Kana.byId("h:ぬ"),Kana.byId("h:め"))!=null,true);eq(Confusables.hint(Kana.byId("h:め"),Kana.byId("h:ぬ"))!=null,true);
        eq(Confusables.hint(Kana.byId("k:し"),Kana.byId("k:つ"))!=null,true);eq(Confusables.hint(Kana.byId("h:し"),Kana.byId("h:つ")),null);eq(Confusables.hint(Kana.byId("h:あ"),Kana.byId("h:か")),null);
        for(String[] row:Confusables.rows()){String pre=row[0].equals("k")?"k:":"h:";if(Kana.byId(pre+row[1])==null||Kana.byId(pre+row[2])==null)throw new AssertionError("bad confusable "+row[1]+row[2]);}
        for(int seed=0;seed<50;seed++){
            List<Kana> ct=Quiz.checkTargets(Arrays.asList("h:ぬ","k:し"),20,4,new Random(seed));
            eq(ct.size(),20);Set<String> ids2=new HashSet<>();int[] kinds=new int[3];
            for(Kana k:ct){if(!ids2.add(k.id()))throw new AssertionError("check repeats "+k.id());kinds[k.kind()]++;}
            eq(ids2.contains("h:ぬ")&&ids2.contains("k:し"),true);
            if(kinds[1]<4||kinds[2]<4||kinds[0]<8)throw new AssertionError("unbalanced check "+Arrays.toString(kinds));
        }
        eq(Kana.byId("h:が").kind(),Kana.VOICED);eq(Kana.byId("k:きゃ").kind(),Kana.CONTRACTED);eq(Kana.byId("h:あ").kind(),Kana.BASIC);
        // 0.3.1: lesson intros point at real letters, only the specified look-alike pairs, stepOf.
        for(String key:Intros.keys()){
            int at=Curriculum.indexOf(key);if(at<0)throw new AssertionError("intro for unknown lesson "+key);
            Intros.Intro in=Intros.forLesson(key);if(in.lines.size()<2||in.lines.size()>3)throw new AssertionError("intro length "+key);
            String pre=Curriculum.get(at).script==Kana.KATAKANA?"k:":"h:";
            for(String chain:in.chains)for(String h:chain.split(">"))if(Kana.byId(pre+h)==null)throw new AssertionError("intro letter "+key+" "+h);
        }
        for(String[] g:Intros.GUIDE)if(g.length<3||g.length>4)throw new AssertionError("guide page length");
        eq(Confusables.size(),8);eq(Confusables.hint(Kana.byId("k:く"),Kana.byId("k:け")),null);eq(Confusables.hint(Kana.byId("k:そ"),Kana.byId("k:ん"))!=null,true);
        eq(Curriculum.stepOf("h:あ"),0);eq(Curriculum.stepOf("k:が"),Curriculum.indexOf("k10"));
        // Long vowels are taught as meaningful, so every Korean reading of a long word marks the length with '-'.
        for(Reading.Entry e:Reading.pool()){Set<String> nd=Reading.needs(e.ja);
            if((nd!=null&&(nd.contains(Rules.LONG)||nd.contains(Rules.BAR))||e.ja.contains("ー"))&&!e.reading.contains("-"))throw new AssertionError("length not marked: "+e.ja+" "+e.reading);}
        // 0.4.0 Lv 1 part 1: words, pitch, word quiz, word records kept apart from letters.
        eq(Vocab.units().size(),10);Set<String> vids=new HashSet<>(),vtexts=new HashSet<>();
        for(Vocab.Unit u:Vocab.units()){
            eq(u.words.size(),12);eq(u.key(),"v1-"+u.number);
            for(Vocab.Word w:u.words){
                if(!vids.add(w.id)||!w.id.matches("u\\d+-\\d{2}"))throw new AssertionError("vocab id "+w.id);
                if(!vtexts.add(w.audio()))throw new AssertionError("vocab twice "+w.kana);
                if(w.kana.isEmpty()||w.reading.isEmpty()||w.meaning.isEmpty())throw new AssertionError("vocab incomplete "+w.id);
                Set<String> nd=Reading.needs(w.kana);
                if(nd==null)throw new AssertionError("vocab uses letters Lv 0 never teaches "+w.kana);
                if((nd.contains(Rules.LONG)||nd.contains(Rules.BAR))&&!w.reading.contains("-"))throw new AssertionError("vocab length not marked "+w.kana+" "+w.reading);
                String pitch=Pitch.of(w.audio());
                if(pitch==null||pitch.length()!=Vocab.morae(w.kana).size()||!pitch.matches("[HL]+"))throw new AssertionError("pitch "+w.kana+" "+pitch);
                eq(Vocab.byKey(w.key()),w);
            }
        }
        eq(Vocab.morae("きょう"),Arrays.asList("きょ","う"));eq(Vocab.morae("がっこう").size(),4);eq(Vocab.morae("コーヒー").size(),4);
        eq(Vocab.byId("u3-08").audio(),"ハチ");eq(Vocab.byId("u1-01").audio(),"おはよう");
        eq(Pitch.of("たべる"),"LHL");eq(Pitch.of("おおきい"),"LHHL");
        for(int seed=0;seed<200;seed++){
            Vocab.Unit u=Vocab.unit(seed%10+1);
            List<VocabQuiz.Question> vq=VocabQuiz.build(u.words,Vocab.all(),12,new Random(seed));
            eq(vq.size(),12);
            for(VocabQuiz.Question q:vq){
                eq(q.options.size(),4);eq(new HashSet<>(q.options).size(),4);
                eq(q.options.get(q.answer),q.type==VocabQuiz.RECALL?q.word.kana:q.word.meaning);
                eq(q.again().retry,true);eq(q.again().options,q.options);
            }
        }
        Progress vp=new Progress();
        vp.answer("v:u1-01",true,300);vp.answer("h:あ",true,300);vp.answer("v:u1-02",false,300);
        eq(vp.learned(),1);eq(vp.vocabLearned(),2);eq(vp.due(301,10),Arrays.asList("h:あ"));
        eq(vp.vocabDue(301,10),Arrays.asList("v:u1-01","v:u1-02"));eq(vp.vocabWeak(5),Arrays.asList("v:u1-02"));eq(vp.weak(5).isEmpty(),true);
        vp.answer("v:u1-01",true,301);eq(vp.vocabConfirmed(),1);eq(vp.confirmed(),0);
        eq(Progress.parse(vp.serialize()).serialize(),vp.serialize());
        // 0.5.0 camera sentences: newest first, no duplicates, capped, tabs and newlines cannot break the format.
        SavedSentences ss=new SavedSentences();
        eq(ss.add("駅はどこですか","역은 어디입니까"),true);eq(ss.add("  ","x"),false);ss.add("ラーメン\t600円","라멘\n600엔");ss.add("駅はどこですか","역은 어디예요");
        eq(ss.size(),2);eq(ss.items().get(0).ja,"駅はどこですか");eq(ss.items().get(0).ko,"역은 어디예요");eq(ss.items().get(1).ja,"ラーメン 600円");eq(ss.items().get(1).ko,"라멘 600엔");
        eq(SavedSentences.parse(ss.serialize()).serialize(),ss.serialize());eq(SavedSentences.parse("broken\n").size(),0);
        for(int i=0;i<150;i++)ss.add("あ"+i,"");eq(ss.size(),SavedSentences.MAX);eq(ss.items().get(0).ja,"あ149");
        eq(SavedSentences.hasJapanese("SALE 50%"),false);eq(SavedSentences.hasJapanese("営業中"),true);eq(SavedSentences.hasJapanese("ラーメン"),true);
        // Same-day repeats never promote; the next day's review does. Writing never touches reading.
        Progress sd=new Progress();
        sd.answer("h:あ",true,200);sd.answer("h:あ",true,200);sd.answer("h:あ",true,200);
        eq(sd.entry("h:あ").box,1);eq(sd.entry("h:あ").due,201);eq(sd.entry("h:あ").right,3);eq(sd.learned(),1);eq(sd.confirmed(),0);
        sd.answer("h:あ",false,200);eq(sd.entry("h:あ").box,1);eq(sd.entry("h:あ").wrong,1);
        sd.answer("h:あ",true,201);eq(sd.entry("h:あ").box,2);eq(sd.entry("h:あ").due,203);eq(sd.confirmed(),1);
        sd.answer("h:あ",true,201);eq(sd.entry("h:あ").box,2);
        sd.answerWrite("h:あ",false,201);sd.answerWrite("h:い",true,201);
        eq(sd.entry("h:あ").box,2);eq(sd.learned(),1);eq(sd.entry("w:h:い").box,1);
        eq(sd.due(500,10).contains("w:h:い"),false);eq(sd.weak(5).contains("w:h:あ"),false);
        eq(Progress.parse(sd.serialize()).serialize(),sd.serialize());eq(Progress.parse("e|h:あ|2|203|3|1\n").entry("h:あ").last,0);
        Quiz.Question first=Quiz.build(Kana.lesson(0,0),Kana.upTo(0,0),1,new Random(1)).get(0),again=first.again();
        eq(first.retry,false);eq(again.retry,true);eq(again.options,first.options);eq(again.answer,first.answer);
        // Writing: back/forward, skip and retry never double-score a target.
        WritingSession writing=new WritingSession(Kana.lesson(Kana.HIRAGANA,0));
        eq(writing.assessed(),0);eq(writing.skipped(),5);
        eq(writing.record(0,2),false);eq(writing.recorded(0),false);
        eq(writing.record(0,0),true);eq(writing.record(1,1),true);
        eq(writing.record(0,0),false);eq(writing.record(1,0),false);
        eq(writing.assessed(),2);eq(writing.correct(),1);eq(writing.skipped(),3);
        for(int i=2;i<5;i++)eq(writing.record(i,0),true);
        eq(writing.assessed(),5);eq(writing.correct(),4);eq(writing.skipped(),0);
        Rules.Question ruleFirst=Rules.questions(Rules.SOKUON_RULE,1,new Random(1)).get(0),ruleRetry=ruleFirst.again();
        eq(ruleFirst.retry,false);eq(ruleRetry.retry,true);eq(ruleRetry.pair,ruleFirst.pair);eq(ruleRetry.answer,ruleFirst.answer);
        for(int seed=0;seed<200;seed++)for(int script=0;script<2;script++){
            List<Kana> targets=Kana.lesson(script,seed%Kana.lessonCount());
            List<Quiz.Question> qs=Quiz.build(targets,Kana.upTo(script,seed%Kana.lessonCount()),10,new Random(seed));
            eq(qs.size(),10);
            for(Quiz.Question q:qs){
                eq(q.options.size(),4);eq(new HashSet<>(q.options).size(),4);
                String right=q.type==Quiz.LISTEN?q.kana.glyph():q.kana.ko;eq(q.options.get(q.answer),right);
                for(int i=0;i<4;i++){
                    if(i==q.answer)continue;
                    Kana wrong=q.type==Quiz.LISTEN?kanaOfGlyph(script,q.options.get(i)):null;
                    if(wrong!=null&&wrong.ko.equals(q.kana.ko))throw new AssertionError("ambiguous options for "+q.kana.id());
                    if(q.type==Quiz.SEE&&q.options.get(i).equals(q.kana.ko))throw new AssertionError("duplicate sound for "+q.kana.id());
                }
            }
        }
    }
    private static Kana kanaOfGlyph(int script,String glyph){for(Kana k:Kana.all(script))if(k.glyph().equals(glyph))return k;return null;}

    public static void main(String[] args){
        Phrase beer=Catalog.find("beer");
        eq(beer.korean(3),"생맥주 3잔 주세요");
        eq(beer.japanese(3),"生ビールを3杯ください。");
        eq(beer.spoken(3),"なまビールをさんばいください。");
        eq(beer.spoken(1),"なまビールをいっぱいください。");
        eq(beer.spoken(6),"なまビールをろっぱいください。");
        eq(beer.spoken(8),"なまビールをはっぱいください。");
        eq(beer.japanese(0),"生ビールを1杯ください。");
        eq(beer.japanese(99),"生ビールを10杯ください。");
        Phrase food=Catalog.find("gyoza");
        eq(food.spoken(2),"ぎょうざをににんまえください。");
        eq(food.spoken(10),"ぎょうざをじゅうにんまえください。");
        eq(food.korean(2),"교자 2인분 주세요");
        eq(Catalog.find("rice").korean(2),"공깃밥 2공기 주세요");
        eq(Catalog.find("this").spoken(2),"これをふたつください。");
        if(beer.key(2).equals(beer.key(3)))throw new AssertionError("Saved orders must retain quantity");
        Set<String> ids=new HashSet<>();
        for(Phrase p:Catalog.ALL){
            if(!ids.add(p.id))throw new AssertionError("duplicate id: "+p.id);
            if(p.ko.isEmpty()||p.ja.isEmpty()||p.reading.isEmpty())throw new AssertionError("incomplete "+p.id);
            if(!p.order)eq(p.japanese(3),p.japanese(1));
        }
        Phrase bottle=Catalog.find("osaka-item-089"),tasting=Catalog.find("osaka-item-093");
        eq(bottle.counter,"bottle");eq(bottle.retail,true);eq(tasting.counter,"cup");eq(tasting.scene,"위스키");eq(tasting.spoken(3),"やまざきをさんばいください。");
        eq(Catalog.find("takoyaki").spoken(3),"たこやきをみっつください。");
        Set<String> placed=new HashSet<>();
        for(String[][] scenes:new String[][][]{OsakaContent.ORDER_SCENES,OsakaContent.QUESTION_SCENES})for(String[] scene:scenes){
            if(scene.length-1>14)throw new AssertionError("scene too long: "+scene[0]);
            for(int i=1;i<scene.length;i++){Phrase p=Catalog.find(scene[i]);if(p==null)throw new AssertionError("missing "+scene[i]);if(!placed.add(scene[i]))throw new AssertionError("placed twice: "+scene[i]);if(p.order!=(scenes==OsakaContent.ORDER_SCENES))throw new AssertionError("wrong tab: "+scene[i]);eq(p.scene,scene[0]);}
        }
        for(String[] search:new String[][]{{"돈까스","돈카츠"},{"돈가스","돈카츠"},{"타코야끼","타코야키"},{"오꼬노미야끼","오코노미야키"},{"라면","라멘"},{"메뉴판","메뉴"},{"교통카드","이코카"},{"코인 락커","코인로커"},{"담배","흡연"},{"생 맥주","생맥주"}}){
            boolean found=false;for(Phrase p:Catalog.ALL)if(p.matches(search[0])&&(p.ko+p.groups).replace(" ","").contains(search[1])){found=true;break;}
            if(!found)throw new AssertionError("search: "+search[0]);
        }
        learningTests();
        System.out.println("Passed: counter pronunciation, limits, quantity-specific favorites, catalog integrity ("+Catalog.ALL.size()+" entries)");
    }
}
