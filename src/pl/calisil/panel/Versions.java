package pl.calisil.panel;

import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only known version tags are accepted, including the early v2.0-r2 revision. */
final class Versions implements Comparable<Versions> {
    private static final Pattern TAG=Pattern.compile("v?(\\d{1,5})\\.(\\d{1,5})(?:\\.(\\d{1,5}))?(?:[-.]?(alpha|beta|rc|r)[.-]?(\\d{1,5}))?");
    final String tag;
    private final int[] components;
    static Versions parse(String tag) {
        if(tag==null || tag.length()>36) return null;
        Matcher m=TAG.matcher(tag);
        return m.matches()?new Versions(tag,m):null;
    }
    private static int number(String s) { return s==null?0:Integer.parseInt(s); }
    private Versions(String tag,MatchResult m) {
        this.tag=tag;
        String t=m.group(4);
        int stage="alpha".equals(t)?0:"beta".equals(t)?1:"rc".equals(t)?2:3;
        components=new int[]{number(m.group(1)),number(m.group(2)),number(m.group(3)),stage,number(m.group(5))};
    }
    @Override public int compareTo(Versions v) {
        for(int i=0;i<components.length;i++) {
            int diff=Integer.compare(components[i],v.components[i]);
            if (diff!=0) return diff;
        }
        return 0;
    }
    static Versions pick(Versions best,String tag,boolean draft,boolean prerelease,boolean beta) {
        Versions next=parse(tag);
        if(next==null || draft || (!beta && (prerelease || next.components[3]<3))) return best;
        return best==null || next.compareTo(best)>0?next:best;
    }
}
