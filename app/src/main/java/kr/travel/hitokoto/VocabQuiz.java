package kr.travel.hitokoto;

import java.util.*;

/**
 * Four-choice word questions, sound first: hear a word and pick its meaning, read a word and pick its
 * meaning, or see a meaning and pick the word. Options never repeat a meaning or a spelling, so exactly
 * one choice is right. Pure Java.
 */
public final class VocabQuiz {
    public static final int HEAR=0,READ=1,RECALL=2;

    public static final class Question {
        public final int type;
        public final Vocab.Word word;
        /** Meanings for HEAR/READ, kana words for RECALL. */
        public final List<String> options;
        public final int answer;
        /** Wrong answers come back once at the end; the retry is practice only (no score, no record). */
        public final boolean retry;
        Question(int type,Vocab.Word word,List<String> options,int answer,boolean retry){this.type=type;this.word=word;this.options=options;this.answer=answer;this.retry=retry;}
        public Question again(){return new Question(type,word,options,answer,true);}
    }
    private VocabQuiz(){}

    private static String shown(int type,Vocab.Word w){return type==RECALL?w.kana:w.meaning;}

    /** count questions over targets (cycling), types rotating HEAR → READ → RECALL. Distractors prefer the same unit. */
    public static List<Question> build(List<Vocab.Word> targets,List<Vocab.Word> pool,int count,Random random){
        List<Vocab.Word> order=new ArrayList<>(targets);Collections.shuffle(order,random);
        List<Question> out=new ArrayList<>();
        for(int i=0;i<count&&!order.isEmpty();i++){
            Vocab.Word w=order.get(i%order.size());int type=i%3;
            List<Vocab.Word> same=new ArrayList<>(),other=new ArrayList<>();
            for(Vocab.Word p:pool)if(p!=w)(p.unit==w.unit?same:other).add(p);
            Collections.shuffle(same,random);Collections.shuffle(other,random);same.addAll(other);
            List<String> opts=new ArrayList<>();opts.add(shown(type,w));
            Set<String> meanings=new HashSet<>(),kana=new HashSet<>();meanings.add(w.meaning);kana.add(w.kana);
            for(Vocab.Word p:same){
                if(opts.size()==4)break;
                if(meanings.contains(p.meaning)||kana.contains(p.kana))continue;
                meanings.add(p.meaning);kana.add(p.kana);opts.add(shown(type,p));
            }
            Collections.shuffle(opts,random);
            out.add(new Question(type,w,opts,opts.indexOf(shown(type,w)),false));
        }
        return out;
    }
}
