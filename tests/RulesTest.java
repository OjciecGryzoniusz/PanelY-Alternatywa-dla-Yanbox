package pl.calisil.panel;

final class RulesTest {
    private static int count=0;
    private static void check(boolean ok) {
        count++;
        if(!ok) throw new AssertionError("case "+count);
    }
    public static void main(String[] args) {
        for(int mask=0;mask<4;mask++) {
            boolean cable=(mask&1)!=0, radio=(mask&2)!=0;
            check(DriveRules.matches(0,cable,radio)==cable);
            check(DriveRules.matches(1,cable,radio)==radio);
            check(DriveRules.matches(2,cable,radio)==(mask==3));
            check(!DriveRules.matches(-1,cable,radio));
        }
        for(int mask=0;mask<8;mask++)
            check(DriveRules.autoEnd((mask&1)!=0,(mask&2)!=0,(mask&4)!=0)==(mask==3));
        for(int t=0;t<1440;t++) {
            check(DriveRules.day(t,420,1200)==(t>=420 && t<1200));
            check(DriveRules.day(t,1200,420)==(t>=1200 || t<420));
        }
        check(DriveRules.level(-1)==13);
        check(DriveRules.level(20)==51);
        check(DriveRules.level(75)==191);
        check(DriveRules.level(125)==255);
        check(DriveRules.limit(-1,0,120)==0);
        check(DriveRules.limit(200,0,120)==120);
        String[] sequence={"v2.0","v2.0-r2","v2.1-beta1","2.1","v2.2-beta1","v2.2-beta2",
                "v2.2-beta10","v2.2-rc1","v2.2.0","v2.2.1","v2.10-beta1","v3.0"};
        for(String a:sequence) {
            for(String b:sequence) check(Integer.signum(Versions.parse(a).compareTo(Versions.parse(b)))==
                Integer.signum(java.util.Arrays.asList(sequence).indexOf(a)-java.util.Arrays.asList(sequence).indexOf(b)));
        }
        check(Versions.parse("2.2").compareTo(Versions.parse("v2.2.0"))==0);
        check(Versions.pick(null,"v3.0-beta1",false,false,false)==null);
        check(Versions.pick(null,"v3.0",false,true,false)==null);
        check(Versions.pick(null,"v3.0",true,false,true)==null);
        check(Versions.pick(null,"v3.0",false,false,true)!=null);
        check(Versions.pick(null,"v3.0-beta1",false,true,true)!=null);
        check(Versions.pick(Versions.parse("v2.2"),"v2.1",false,false,true).tag.equals("v2.2"));
        for(String bad:new String[]{"","1","1.2/xx","2.1-beta1\n","stable","v2.0-http:","2.0?","9999999999.9",null})
            check(Versions.parse(bad)==null);
        System.out.println("OK · "+count+" checks");
    }
}
