package kr.travel.hitokoto;

import java.util.*;

/**
 * Japanese lines the learner saved from the in-app camera, with the machine translation. Newest first,
 * no duplicates, capped. Stored as text in the "learn" preferences. Pure Java.
 */
public final class SavedSentences {
    public static final int MAX=100;
    public static final class Item {
        public final String ja,ko;
        Item(String ja,String ko){this.ja=ja;this.ko=ko;}
    }
    private final List<Item> items=new ArrayList<>();

    public List<Item> items(){return Collections.unmodifiableList(items);}
    public int size(){return items.size();}

    /** Adds to the front; an existing identical line moves to the front with the new translation. */
    public boolean add(String ja,String ko){
        ja=clean(ja);ko=clean(ko);
        if(ja.isEmpty())return false;
        for(Iterator<Item> it=items.iterator();it.hasNext();)if(it.next().ja.equals(ja))it.remove();
        items.add(0,new Item(ja,ko));
        while(items.size()>MAX)items.remove(items.size()-1);
        return true;
    }
    public void remove(String ja){for(Iterator<Item> it=items.iterator();it.hasNext();)if(it.next().ja.equals(ja))it.remove();}

    private static String clean(String s){return s==null?"":s.replace('\t',' ').replace('\n',' ').replace('\r',' ').trim();}

    public String serialize(){StringBuilder b=new StringBuilder();for(Item i:items)b.append(i.ja).append('\t').append(i.ko).append('\n');return b.toString();}
    public static SavedSentences parse(String text){
        SavedSentences s=new SavedSentences();
        if(text==null)return s;
        for(String line:text.split("\n")){
            if(line.isEmpty())continue;
            String[] f=line.split("\t",-1);
            if(f.length==2&&!f[0].isEmpty())s.items.add(new Item(f[0],f[1]));
        }
        while(s.items.size()>MAX)s.items.remove(s.items.size()-1);
        return s;
    }

    /** True if the text has kana or kanji, i.e. something worth translating from Japanese. */
    public static boolean hasJapanese(String s){
        if(s==null)return false;
        for(int i=0;i<s.length();i++){char c=s.charAt(i);if((c>=0x3041&&c<=0x30FF)||(c>=0x4E00&&c<=0x9FFF)||(c>=0x3400&&c<=0x4DBF))return true;}
        return false;
    }
}
