package kr.travel.hitokoto;

import java.util.*;

/** One writing round. Going back or practising again never scores the same target twice. */
public final class WritingSession {
    public final List<Kana> targets;
    private final int[] ratings;

    public WritingSession(List<Kana> targets){
        this.targets=Collections.unmodifiableList(new ArrayList<>(targets));
        ratings=new int[targets.size()];Arrays.fill(ratings,-1);
    }
    public boolean recorded(int index){return ratings[index]>=0;}
    /** First assessment only: 0 = right, 1 = unsure; retry/skip never records. */
    public boolean record(int index,int result){
        if(result<0||result>1||recorded(index))return false;
        ratings[index]=result;return true;
    }
    public int assessed(){int n=0;for(int r:ratings)if(r>=0)n++;return n;}
    public int correct(){int n=0;for(int r:ratings)if(r==0)n++;return n;}
    public int skipped(){return targets.size()-assessed();}
}
