package kr.travel.hitokoto;

/** Five-box review: a right answer moves up one box, a wrong one drops back to box 1. */
public final class Srs {
    public static final int MAX_BOX=5;
    private static final int[] DAYS={0,1,2,4,8,16};

    private Srs(){}

    public static int nextBox(int box,boolean right){return right?Math.min(MAX_BOX,box+1):1;}
    /** Days until the next review once the item sits in this box. */
    public static int interval(int box){return DAYS[Math.max(0,Math.min(MAX_BOX,box))];}
}
