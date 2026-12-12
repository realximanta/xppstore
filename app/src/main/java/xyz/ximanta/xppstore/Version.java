package xyz.ximanta.xppstore;
import java.math.BigInteger;
public final class Version {
    private Version() {}
    // Null means versions cannot be compared safely from tags alone.
    public static Integer compare(String a, String b) {
        String x=normalize(a), y=normalize(b);
        if(x==null||y==null) return null;
        String[] aa=x.split("\\."), bb=y.split("\\.");
        for(int i=0;i<Math.max(aa.length,bb.length);i++){
            int c=new BigInteger(i<aa.length?aa[i]:"0").compareTo(new BigInteger(i<bb.length?bb[i]:"0"));
            if(c!=0)return c;
        }
        return 0;
    }
    private static String normalize(String s){
        if(s==null)return null;
        s=s.trim().replaceFirst("^[vV]","");
        return s.matches("[0-9]{1,12}(\\.[0-9]{1,12}){0,3}")?s:null;
    }
    public static boolean allowedAsset(String name,String filter){
        String n=name.toLowerCase(java.util.Locale.ROOT);
        return n.endsWith(".apk")&&!n.contains("unsigned")&&!n.contains("split_")&&!n.contains("split-")&&
            (filter.isEmpty()||n.contains(filter.toLowerCase(java.util.Locale.ROOT)));
    }
}
